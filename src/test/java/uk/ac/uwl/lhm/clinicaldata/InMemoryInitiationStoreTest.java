package uk.ac.uwl.lhm.clinicaldata;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import uk.ac.uwl.lhm.common.ContractViolation;
import uk.ac.uwl.lhm.domain.AppointmentRequest;
import uk.ac.uwl.lhm.domain.CourseId;
import uk.ac.uwl.lhm.domain.InsurancePolicy;
import uk.ac.uwl.lhm.domain.Insurer;
import uk.ac.uwl.lhm.domain.InsurerId;
import uk.ac.uwl.lhm.domain.Patient;
import uk.ac.uwl.lhm.domain.PatientDetails;
import uk.ac.uwl.lhm.domain.PatientId;
import uk.ac.uwl.lhm.domain.PolicyId;
import uk.ac.uwl.lhm.domain.Practitioner;
import uk.ac.uwl.lhm.domain.PractitionerId;
import uk.ac.uwl.lhm.domain.RequestChannel;
import uk.ac.uwl.lhm.domain.RequestId;
import uk.ac.uwl.lhm.domain.TreatmentCourse;

/**
 * The in-memory Clinical Data store behind InitiationStore (A1 5.7 "what the contracts promise").
 */
class InMemoryInitiationStoreTest {

  private static final Instant T0 = Instant.parse("2026-11-20T09:00:00Z");
  private static final Practitioner SARAH = new Practitioner(new PractitionerId("PR-01"), "Dr S");

  private final InMemoryInitiationStore store = new InMemoryInitiationStore();

  private static Patient patient(String id, String family) {
    return new Patient(new PatientId(id),
        new PatientDetails(family, "Amira", LocalDate.of(1988, 4, 12), "a@x.com"));
  }

  private TreatmentCourse create(String patientId, String requestId, String courseId) {
    Patient p = patient(patientId, "Hassan" + patientId);
    AppointmentRequest r = new AppointmentRequest(new RequestId(requestId), T0,
        RequestChannel.ONLINE, p);
    TreatmentCourse c = new TreatmentCourse(new CourseId(courseId), T0, p, r);
    store.createInitiation(p, r, c);
    return c;
  }

  @Test
  @DisplayName("createInitiation links patient, request and course; the course loads at revision 0")
  void createAndLoad() {
    create("P-1", "R-1", "C-1");
    TreatmentCourse loaded = store.loadCourse(new CourseId("C-1")).orElseThrow();
    assertEquals(0, loaded.revision());
    assertEquals(new PatientId("P-1"), loaded.patient().id());
    assertTrue(store.loadCourse(new CourseId("C-9")).isEmpty());
  }

  @Test
  @DisplayName("loadCourse hands out copies, so a change is invisible until it is saved")
  void loadReturnsCopies() {
    create("P-1", "R-1", "C-1");
    TreatmentCourse first = store.loadCourse(new CourseId("C-1")).orElseThrow();
    first.allocateContact(SARAH);
    TreatmentCourse second = store.loadCourse(new CourseId("C-1")).orElseThrow();
    assertNotSame(first, second);
    assertTrue(second.contactPractitioner().isEmpty());
  }

  @Test
  @DisplayName("saveCourse accepts the loaded revision and moves it on by one "
      + "(post revisionAdvanced)")
  void saveAdvancesRevision() {
    create("P-1", "R-1", "C-1");
    TreatmentCourse loaded = store.loadCourse(new CourseId("C-1")).orElseThrow();
    loaded.allocateContact(SARAH);
    store.saveCourse(loaded, 0);
    TreatmentCourse saved = store.loadCourse(new CourseId("C-1")).orElseThrow();
    assertEquals(1, saved.revision());
    assertEquals(SARAH, saved.contactPractitioner().orElseThrow());
  }

  @Test
  @DisplayName("pre revisionMatches: a save against an older revision is refused (risk R02)")
  void staleSaveRefused() {
    create("P-1", "R-1", "C-1");
    TreatmentCourse sessionA = store.loadCourse(new CourseId("C-1")).orElseThrow();
    TreatmentCourse sessionB = store.loadCourse(new CourseId("C-1")).orElseThrow();
    sessionA.allocateContact(SARAH);
    store.saveCourse(sessionA, 0);
    sessionB.allocateContact(new Practitioner(new PractitionerId("PR-02"), "Dr J"));
    ConcurrentUpdateException e =
        assertThrows(ConcurrentUpdateException.class, () -> store.saveCourse(sessionB, 0));
    assertEquals("InitiationStore::saveCourse pre revisionMatches", e.getMessage());
    assertEquals(SARAH,
        store.loadCourse(new CourseId("C-1")).orElseThrow().contactPractitioner().orElseThrow());
  }

  @Test
  @DisplayName("Saving a course that was never created is refused")
  void unknownCourseRefused() {
    Patient p = patient("P-1", "H");
    TreatmentCourse stray = new TreatmentCourse(new CourseId("C-X"), T0, p,
        new AppointmentRequest(new RequestId("R-X"), T0, RequestChannel.ONLINE, p));
    assertThrows(ConcurrentUpdateException.class, () -> store.saveCourse(stray, 0));
  }

  @Test
  @DisplayName("inv M_request_course: a request cannot start a second course")
  void requestStartsOneCourse() {
    TreatmentCourse first = create("P-1", "R-1", "C-1");
    TreatmentCourse second = new TreatmentCourse(new CourseId("C-2"), T0, first.patient(),
        first.appointmentRequest());
    ContractViolation v = assertThrows(ContractViolation.class,
        () -> store.createInitiation(first.patient(), first.appointmentRequest(), second));
    assertEquals("AppointmentRequest::M_request_course", v.constraintId());
  }

  @Test
  @DisplayName("inv I_uniqueCourseId and I_uniquePatientId are enforced on create")
  void uniqueIdentifiers() {
    create("P-1", "R-1", "C-1");
    Patient other = patient("P-2", "Other");
    AppointmentRequest r2 =
        new AppointmentRequest(new RequestId("R-2"), T0, RequestChannel.ONLINE, other);
    ContractViolation v = assertThrows(ContractViolation.class, () -> store.createInitiation(
        other, r2, new TreatmentCourse(new CourseId("C-1"), T0, other, r2)));
    assertEquals("TreatmentCourse::I_uniqueCourseId", v.constraintId());
    Patient clash = patient("P-1", "Different");
    AppointmentRequest r3 =
        new AppointmentRequest(new RequestId("R-3"), T0, RequestChannel.ONLINE, clash);
    ContractViolation w = assertThrows(ContractViolation.class, () -> store.createInitiation(
        clash, r3, new TreatmentCourse(new CourseId("C-3"), T0, clash, r3)));
    assertEquals("Patient::I_uniquePatientId", w.constraintId());
  }

  @Test
  @DisplayName("findPossiblePatients matches name and birth date only, ignoring case")
  void possiblePatients() {
    store.addPatient(patient("P-7", "Smith"));
    List<PatientSummary> found = store.findPossiblePatients(
        new PatientDetails("SMITH", "amira", LocalDate.of(1988, 4, 12), "other@x.com"));
    assertEquals(1, found.size());
    assertEquals(new PatientId("P-7"), found.get(0).patientId());
    assertTrue(store.findPossiblePatients(
        new PatientDetails("Smith", "Amira", LocalDate.of(1990, 1, 1), "x")).isEmpty());
  }

  @Test
  @DisplayName("listUnallocatedRequests lists courses with no contact, oldest first")
  void unallocated() {
    create("P-1", "R-1", "C-1");
    create("P-2", "R-2", "C-2");
    TreatmentCourse c1 = store.loadCourse(new CourseId("C-1")).orElseThrow();
    c1.allocateContact(SARAH);
    store.saveCourse(c1, 0);
    List<InitiationSummary> open = store.listUnallocatedRequests();
    assertEquals(List.of(new CourseId("C-2")), open.stream().map(InitiationSummary::courseId)
        .toList());
    assertEquals(RequestChannel.ONLINE, open.get(0).channel());
  }

  @Test
  @DisplayName("Practitioners and policies are looked up by identifier")
  void lookups() {
    store.addPractitioner(SARAH);
    InsurancePolicy policy = new InsurancePolicy(new PolicyId("POL-1"), "N1",
        LocalDate.of(2027, 1, 1), new Insurer(new InsurerId("I-1"), "Thames"),
        new PatientId("P-1"));
    store.addPolicy(policy);
    assertEquals(List.of(SARAH), store.listPractitioners());
    assertEquals(SARAH, store.loadPractitioner(new PractitionerId("PR-01")).orElseThrow());
    assertTrue(store.loadPractitioner(new PractitionerId("PR-99")).isEmpty());
    assertEquals(policy, store.loadPolicy(new PolicyId("POL-1")).orElseThrow());
    assertTrue(store.loadPolicy(new PolicyId("POL-9")).isEmpty());
  }
}
