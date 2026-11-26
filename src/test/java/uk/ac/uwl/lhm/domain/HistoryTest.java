package uk.ac.uwl.lhm.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static uk.ac.uwl.lhm.domain.Fixtures.amira;
import static uk.ac.uwl.lhm.domain.Fixtures.daniel;
import static uk.ac.uwl.lhm.domain.Fixtures.james;
import static uk.ac.uwl.lhm.domain.Fixtures.sarah;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import uk.ac.uwl.lhm.common.ContractViolation;

/** History snapshots, reviews and recordReview (BR-05, BR-06, BR-07). */
class HistoryTest {

  @ParameterizedTest(name = "entries={0} documents={1} limitations=''{2}'' -> {3}")
  @CsvSource({"true, true, '', true", "false, false, '', false", "false, false, None held, true",
      "true, false, '', true", "false, true, '', true"})
  @DisplayName("inv H_absenceIsStated (decision table)")
  void absenceIsStated(boolean entries, boolean documents, String limitations, boolean holds) {
    assertEquals(holds, HistorySnapshot.absenceIsStated(entries ? List.of("e") : List.of(),
        documents ? List.of("d") : List.of(), limitations));
  }

  @Test
  @DisplayName("An empty snapshot without an absence statement is rejected")
  void emptySnapshotNeedsStatement() {
    ContractViolation v = assertThrows(ContractViolation.class,
        () -> new HistorySnapshot(new SnapshotId("S-9"), Fixtures.T1, amira().id(), "",
            List.of(), List.of()));
    assertEquals("HistorySnapshot::H_absenceIsStated", v.constraintId());
  }

  @Test
  @DisplayName("inv M_snapshot_patient and M_request_patient: the patient is required")
  void patientRequired() {
    ContractViolation v = assertThrows(ContractViolation.class,
        () -> new HistorySnapshot(new SnapshotId("S-9"), Fixtures.T1, null, "x", List.of(),
            List.of()));
    assertEquals("HistorySnapshot::M_snapshot_patient", v.constraintId());
    ContractViolation w = assertThrows(ContractViolation.class,
        () -> new AppointmentRequest(new RequestId("R-9"), Fixtures.T0, RequestChannel.ONLINE,
            null));
    assertEquals("AppointmentRequest::M_request_patient", w.constraintId());
  }

  @Test
  @DisplayName("A snapshot keeps its own copy of the entries and documents")
  void snapshotIsImmutable() {
    HistorySnapshot snapshot = Fixtures.snapshot(amira(), "");
    assertThrows(UnsupportedOperationException.class, () -> snapshot.entries().clear());
    assertThrows(UnsupportedOperationException.class, () -> snapshot.documents().clear());
    assertFalse(snapshot.isEmpty());
  }

  @Test
  @DisplayName("inv H_onlyAfterPrintedCopy: a review needs the printed copy received")
  void reviewNeedsPrintedCopy() {
    HistorySnapshot snapshot = Fixtures.snapshot(amira(), "");
    ContractViolation v = assertThrows(ContractViolation.class,
        () -> new HistoryReview(new ReviewId("R-9"), Fixtures.T1, "f", "", false, snapshot,
            sarah()));
    assertEquals("HistoryReview::H_onlyAfterPrintedCopy", v.constraintId());
  }

  @ParameterizedTest(name = "snapshot limits=''{0}'' review limits=''{1}'' -> {2}")
  @CsvSource({"'', '', true", "'', Noted, true", "Pre-2019 missing, Pre-2019 missing, true",
      "Pre-2019 missing, '', false"})
  @DisplayName("inv H_limitationsCarriedOver (all four combinations)")
  void limitationsCarriedOver(String snapshotLimits, String reviewLimits, boolean holds) {
    assertEquals(holds, HistoryReview.limitationsCarriedOver(snapshotLimits, reviewLimits));
  }

  @Test
  @DisplayName("A review that drops the snapshot's limitation is rejected")
  void reviewMustCarryLimitation() {
    HistorySnapshot snapshot = Fixtures.snapshot(amira(), "No records before 2019");
    ContractViolation v = assertThrows(ContractViolation.class,
        () -> Fixtures.review(snapshot, sarah(), ""));
    assertEquals("HistoryReview::H_limitationsCarriedOver", v.constraintId());
  }

  @Test
  @DisplayName("inv M_review_parts: a review has one snapshot and one reviewer")
  void reviewParts() {
    ContractViolation v = assertThrows(ContractViolation.class,
        () -> new HistoryReview(new ReviewId("R-9"), Fixtures.T1, "f", "", true, null, sarah()));
    assertEquals("HistoryReview::M_review_parts", v.constraintId());
  }

  @Test
  @DisplayName("recordReview stores the review (post reviewSet)")
  void recordReview() {
    TreatmentCourse course = Fixtures.reviewedCourse();
    assertTrue(course.review().isPresent());
    assertEquals(sarah(), course.review().orElseThrow().reviewedBy());
  }

  @Test
  @DisplayName("pre contactAllocated: no review before a contact practitioner is allocated")
  void reviewNeedsContact() {
    TreatmentCourse course = Fixtures.course(amira());
    HistoryReview review = Fixtures.review(Fixtures.snapshot(amira(), ""), sarah(), "");
    assertPre("TreatmentCourse::recordReview pre contactAllocated",
        () -> course.recordReview(review));
  }

  @Test
  @DisplayName("pre noReviewYet: a course has at most one review (inv M_course_review)")
  void onlyOneReview() {
    TreatmentCourse course = Fixtures.reviewedCourse();
    HistoryReview second = Fixtures.review(Fixtures.snapshot(amira(), ""), sarah(), "");
    assertPre("TreatmentCourse::recordReview pre noReviewYet", () -> course.recordReview(second));
  }

  @Test
  @DisplayName("pre reviewerIsContact: only the contact practitioner records the review")
  void reviewerIsContact() {
    TreatmentCourse course = Fixtures.allocatedCourse();
    HistoryReview byJames = Fixtures.review(Fixtures.snapshot(amira(), ""), james(), "");
    assertPre("TreatmentCourse::recordReview pre reviewerIsContact",
        () -> course.recordReview(byJames));
  }

  @Test
  @DisplayName("pre snapshotOfCoursePatient: the snapshot must be of the course's patient")
  void snapshotOfCoursePatient() {
    TreatmentCourse course = Fixtures.allocatedCourse();
    HistoryReview other = Fixtures.review(Fixtures.snapshot(daniel(), ""), sarah(), "");
    assertPre("TreatmentCourse::recordReview pre snapshotOfCoursePatient",
        () -> course.recordReview(other));
  }

  @Test
  @DisplayName("A refused review leaves the course unchanged")
  void refusedReviewChangesNothing() {
    TreatmentCourse course = Fixtures.allocatedCourse();
    HistoryReview other = Fixtures.review(Fixtures.snapshot(daniel(), ""), sarah(), "");
    assertThrows(ContractViolation.class, () -> course.recordReview(other));
    assertTrue(course.review().isEmpty());
  }

  @Test
  @DisplayName("Course invariants N_reviewedSnapshotSamePatient and H_reviewByContact")
  void courseReviewInvariants() {
    assertTrue(TreatmentCourse.reviewedSnapshotSamePatient(null, amira()));
    HistoryReview review = Fixtures.review(Fixtures.snapshot(amira(), ""), sarah(), "");
    assertTrue(TreatmentCourse.reviewedSnapshotSamePatient(review, amira()));
    assertFalse(TreatmentCourse.reviewedSnapshotSamePatient(review, daniel()));
    assertTrue(TreatmentCourse.reviewByContact(null, null));
    assertTrue(TreatmentCourse.reviewByContact(review, sarah()));
    assertFalse(TreatmentCourse.reviewByContact(review, james()));
    assertFalse(TreatmentCourse.reviewByContact(review, null));
  }

  private static void assertPre(String id, org.junit.jupiter.api.function.Executable action) {
    ContractViolation v = assertThrows(ContractViolation.class, action);
    assertEquals(ContractViolation.Kind.PRE, v.kind());
    assertEquals(id, v.constraintId());
  }
}
