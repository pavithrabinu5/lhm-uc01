package uk.ac.uwl.lhm.clinicaldata;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import uk.ac.uwl.lhm.common.Contract;
import uk.ac.uwl.lhm.domain.AppointmentRequest;
import uk.ac.uwl.lhm.domain.CourseId;
import uk.ac.uwl.lhm.domain.InsurancePolicy;
import uk.ac.uwl.lhm.domain.Patient;
import uk.ac.uwl.lhm.domain.PatientDetails;
import uk.ac.uwl.lhm.domain.PatientId;
import uk.ac.uwl.lhm.domain.PolicyId;
import uk.ac.uwl.lhm.domain.Practitioner;
import uk.ac.uwl.lhm.domain.PractitionerId;
import uk.ac.uwl.lhm.domain.TreatmentCourse;

/**
 * In-memory Clinical Data store for the demonstration and the tests. It behaves like a database
 * in the ways the use case depends on: it hands out copies, saves only against the revision
 * that was loaded, and refuses any state that breaks an OCL invariant. All methods are
 * synchronized, so concurrent sessions see one consistent order of saves.
 */
public final class InMemoryInitiationStore implements InitiationStore {

  private final Map<PatientId, Patient> patients = new LinkedHashMap<>();
  private final Map<CourseId, TreatmentCourse> courses = new LinkedHashMap<>();
  private final Map<PractitionerId, Practitioner> practitioners = new LinkedHashMap<>();
  private final Map<PolicyId, InsurancePolicy> policies = new LinkedHashMap<>();

  /** Creates an empty store. */
  public InMemoryInitiationStore() {
    // nothing to initialise beyond the field defaults
  }

  /**
   * Registers an existing patient (seed data for duplicate detection).
   *
   * @param patient the patient
   */
  public synchronized void addPatient(Patient patient) {
    requireNewPatient(patient);
    patients.put(patient.id(), patient);
  }

  /**
   * Adds a practitioner to the directory (seed data).
   *
   * @param practitioner the practitioner
   */
  public synchronized void addPractitioner(Practitioner practitioner) {
    practitioners.put(practitioner.id(), practitioner);
  }

  /**
   * Adds an insurance policy (seed data).
   *
   * @param policy the policy
   */
  public synchronized void addPolicy(InsurancePolicy policy) {
    policies.put(policy.id(), policy);
  }

  @Override
  public synchronized List<PatientSummary> findPossiblePatients(PatientDetails details) {
    return patients.values().stream().filter(p -> p.details().sameIdentityAs(details))
        .map(p -> new PatientSummary(p.id())).toList();
  }

  @Override
  public synchronized void createInitiation(Patient patient, AppointmentRequest request,
      TreatmentCourse course) {
    List<TreatmentCourse> candidate = new ArrayList<>(courses.values());
    candidate.add(course);
    requireValid(candidate);
    requireNewPatient(patient);
    patients.put(patient.id(), patient);
    courses.put(course.id(), course.copy());
  }

  @Override
  public synchronized List<InitiationSummary> listUnallocatedRequests() {
    return courses.values().stream().filter(c -> c.contactPractitioner().isEmpty())
        .sorted(Comparator.comparing((TreatmentCourse c) -> c.appointmentRequest().receivedAt())
            .thenComparing(c -> c.id().value()))
        .map(c -> new InitiationSummary(c.id(), c.appointmentRequest().id(),
            c.appointmentRequest().channel(), c.appointmentRequest().receivedAt(),
            c.patient().details().givenName() + " " + c.patient().details().familyName()))
        .toList();
  }

  @Override
  public synchronized Optional<TreatmentCourse> loadCourse(CourseId courseId) {
    return Optional.ofNullable(courses.get(courseId)).map(TreatmentCourse::copy);
  }

  @Override
  public synchronized List<Practitioner> listPractitioners() {
    return List.copyOf(practitioners.values());
  }

  @Override
  public synchronized Optional<Practitioner> loadPractitioner(PractitionerId practitionerId) {
    return Optional.ofNullable(practitioners.get(practitionerId));
  }

  @Override
  public synchronized Optional<InsurancePolicy> loadPolicy(PolicyId policyId) {
    return Optional.ofNullable(policies.get(policyId));
  }

  @Override
  public synchronized void saveCourse(TreatmentCourse course, int expectedRevision) {
    TreatmentCourse stored = courses.get(course.id());
    if (stored == null || stored.revision() != expectedRevision
        || course.revision() != expectedRevision) {
      throw new ConcurrentUpdateException("InitiationStore::saveCourse pre revisionMatches");
    }
    TreatmentCourse saved = course.withRevision(expectedRevision + 1);
    List<TreatmentCourse> candidate = new ArrayList<>(courses.values());
    candidate.replaceAll(c -> c.id().equals(saved.id()) ? saved : c);
    requireValid(candidate);
    courses.put(saved.id(), saved);
    Contract.ensure(courses.get(course.id()).revision() == expectedRevision + 1,
        "InitiationStore::saveCourse post revisionAdvanced");
  }

  private void requireNewPatient(Patient patient) {
    // inv I_uniquePatientId: Patient.allInstances()->isUnique(p | p.patientId)
    Contract.invariant(!patients.containsKey(patient.id()), "Patient::I_uniquePatientId");
  }

  private static void requireValid(List<TreatmentCourse> candidate) {
    List<String> broken = ModelAudit.audit(candidate);
    if (!broken.isEmpty()) {
      Contract.invariant(false, broken.get(0));
    }
  }
}
