package uk.ac.uwl.lhm.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static uk.ac.uwl.lhm.domain.Fixtures.amira;
import static uk.ac.uwl.lhm.domain.Fixtures.daniel;
import static uk.ac.uwl.lhm.domain.Fixtures.james;
import static uk.ac.uwl.lhm.domain.Fixtures.sarah;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import uk.ac.uwl.lhm.common.ContractViolation;

/** Creating a course and allocating its contact practitioner (BR-01, BR-04). */
class TreatmentCourseAllocationTest {

  @Test
  @DisplayName("A new course starts at revision 0 with no contact, review or estimate")
  void newCourseIsEmpty() {
    TreatmentCourse course = Fixtures.course(amira());
    assertEquals(0, course.revision());
    assertTrue(course.contactPractitioner().isEmpty());
    assertTrue(course.review().isEmpty());
    assertTrue(course.estimates().isEmpty());
    assertTrue(course.currentEstimate().isEmpty());
    assertFalse(course.isInitiationSatisfied());
  }

  @Test
  @DisplayName("inv N_requestSamePatient: the request must belong to the course's patient")
  void requestMustBeSamePatient() {
    AppointmentRequest danielsRequest = Fixtures.request(daniel());
    ContractViolation v = assertThrows(ContractViolation.class,
        () -> new TreatmentCourse(new CourseId("C-1"), Fixtures.T0, amira(), danielsRequest));
    assertEquals("TreatmentCourse::N_requestSamePatient", v.constraintId());
  }

  @Test
  @DisplayName("inv M_course_patient / M_course_request: patient and request are required")
  void patientAndRequestRequired() {
    ContractViolation v = assertThrows(ContractViolation.class,
        () -> new TreatmentCourse(new CourseId("C-1"), Fixtures.T0, null, null));
    assertEquals("TreatmentCourse::M_course_patient", v.constraintId());
    ContractViolation w = assertThrows(ContractViolation.class,
        () -> new TreatmentCourse(new CourseId("C-1"), Fixtures.T0, amira(), null));
    assertEquals("TreatmentCourse::M_course_request", w.constraintId());
  }

  @Test
  @DisplayName("allocateContact sets the contact practitioner (post contactSet)")
  void allocateContact() {
    TreatmentCourse course = Fixtures.course(amira());
    course.allocateContact(sarah());
    assertEquals(sarah(), course.contactPractitioner().orElseThrow());
  }

  @Test
  @DisplayName("pre noContactYet: a contact cannot be reallocated (inv M_course_contact)")
  void noReallocation() {
    TreatmentCourse course = Fixtures.allocatedCourse();
    ContractViolation v =
        assertThrows(ContractViolation.class, () -> course.allocateContact(james()));
    assertEquals(ContractViolation.Kind.PRE, v.kind());
    assertEquals("TreatmentCourse::allocateContact pre noContactYet", v.constraintId());
    assertEquals(sarah(), course.contactPractitioner().orElseThrow());
  }

  @Test
  @DisplayName("allocateContact rejects a missing practitioner")
  void allocateNullRejected() {
    TreatmentCourse course = Fixtures.course(amira());
    assertThrows(NullPointerException.class, () -> course.allocateContact(null));
  }

  @Test
  @DisplayName("A copy is independent: changing it leaves the original untouched")
  void copyIsIndependent() {
    TreatmentCourse original = Fixtures.course(amira());
    TreatmentCourse copy = original.copy();
    copy.allocateContact(sarah());
    assertNotSame(original, copy);
    assertTrue(original.contactPractitioner().isEmpty());
  }

  @Test
  @DisplayName("withRevision returns a copy at the new revision (inv I_revisionNotNegative)")
  void withRevision() {
    TreatmentCourse course = Fixtures.allocatedCourse();
    TreatmentCourse saved = course.withRevision(3);
    assertEquals(3, saved.revision());
    assertEquals(0, course.revision());
    assertEquals(sarah(), saved.contactPractitioner().orElseThrow());
    ContractViolation v = assertThrows(ContractViolation.class, () -> course.withRevision(-1));
    assertEquals("TreatmentCourse::I_revisionNotNegative", v.constraintId());
  }

  @Test
  @DisplayName("Entities compare by identifier")
  void identityByIdentifier() {
    assertEquals(sarah(), new Practitioner(new PractitionerId("PR-01"), "renamed"));
    assertEquals(sarah().hashCode(), new Practitioner(new PractitionerId("PR-01"), "x").hashCode());
    assertEquals(amira(), new Patient(new PatientId("P-1001"), daniel().details()));
    assertFalse(sarah().equals(james()));
  }
}
