package uk.ac.uwl.lhm.clinicaldata;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import uk.ac.uwl.lhm.domain.AppointmentRequest;
import uk.ac.uwl.lhm.domain.CostEstimate;
import uk.ac.uwl.lhm.domain.CourseId;
import uk.ac.uwl.lhm.domain.EstimateId;
import uk.ac.uwl.lhm.domain.HistoryReview;
import uk.ac.uwl.lhm.domain.HistorySnapshot;
import uk.ac.uwl.lhm.domain.Money;
import uk.ac.uwl.lhm.domain.Patient;
import uk.ac.uwl.lhm.domain.PatientDetails;
import uk.ac.uwl.lhm.domain.PatientId;
import uk.ac.uwl.lhm.domain.Practitioner;
import uk.ac.uwl.lhm.domain.PractitionerId;
import uk.ac.uwl.lhm.domain.RequestChannel;
import uk.ac.uwl.lhm.domain.RequestId;
import uk.ac.uwl.lhm.domain.ReviewId;
import uk.ac.uwl.lhm.domain.SnapshotId;
import uk.ac.uwl.lhm.domain.TreatmentCourse;

/**
 * The model audit evaluates the OCL invariants that count over all objects (allInstances), the
 * way the USE "check" command does, and reports the names of the ones that fail.
 */
class ModelAuditTest {

  private static final Instant T0 = Instant.parse("2026-11-20T09:00:00Z");
  private static final Practitioner SARAH = new Practitioner(new PractitionerId("PR-01"), "Dr S");

  private static TreatmentCourse course(String n) {
    Patient p = new Patient(new PatientId("P-" + n),
        new PatientDetails("F" + n, "G", LocalDate.of(1980, 1, 1), "c"));
    TreatmentCourse c = new TreatmentCourse(new CourseId("C-" + n), T0, p,
        new AppointmentRequest(new RequestId("R-" + n), T0, RequestChannel.ONLINE, p));
    c.allocateContact(SARAH);
    return c;
  }

  private static HistoryReview review(TreatmentCourse c, String id) {
    HistorySnapshot s = new HistorySnapshot(new SnapshotId("S-" + id), T0, c.patient().id(),
        "None held", List.of(), List.of());
    return new HistoryReview(new ReviewId(id), T0, "f", "None held", true, s, SARAH);
  }

  private static CostEstimate estimate(String id) {
    return new CostEstimate(new EstimateId(id), T0, "Consultation", Money.gbp("100"), SARAH);
  }

  @Test
  @DisplayName("A consistent set of courses passes every audited invariant")
  void cleanModel() {
    TreatmentCourse a = course("1");
    a.recordReview(review(a, "R-1"));
    a.addEstimate(estimate("E-1"));
    TreatmentCourse b = course("2");
    assertTrue(ModelAudit.audit(List.of(a, b)).isEmpty());
  }

  @Test
  @DisplayName("inv I_uniqueCourseId and M_request_course fail for duplicated courses")
  void duplicateCourse() {
    TreatmentCourse a = course("1");
    assertEquals(List.of("TreatmentCourse::I_uniqueCourseId",
        "AppointmentRequest::M_request_course", "Patient::I_uniquePatientId"),
        ModelAudit.audit(List.of(a, a.copy())));
  }

  @Test
  @DisplayName("inv I_uniqueEstimateId and M_review_parts fail when courses share them")
  void sharedEstimateAndReview() {
    TreatmentCourse a = course("1");
    TreatmentCourse b = course("2");
    a.recordReview(review(a, "R-1"));
    b.recordReview(review(b, "R-1"));
    a.addEstimate(estimate("E-1"));
    b.addEstimate(estimate("E-1"));
    assertEquals(List.of("CostEstimate::I_uniqueEstimateId", "HistoryReview::M_review_parts"),
        ModelAudit.audit(List.of(a, b)));
  }
}
