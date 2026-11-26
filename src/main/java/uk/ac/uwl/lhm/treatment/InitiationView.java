package uk.ac.uwl.lhm.treatment;

import uk.ac.uwl.lhm.domain.CostEstimate;
import uk.ac.uwl.lhm.domain.CourseId;
import uk.ac.uwl.lhm.domain.DecisionStatus;
import uk.ac.uwl.lhm.domain.EstimateAgreement;
import uk.ac.uwl.lhm.domain.EstimateId;
import uk.ac.uwl.lhm.domain.FundingSource;
import uk.ac.uwl.lhm.domain.InsuranceDecision;
import uk.ac.uwl.lhm.domain.Money;
import uk.ac.uwl.lhm.domain.PatientId;
import uk.ac.uwl.lhm.domain.Practitioner;
import uk.ac.uwl.lhm.domain.RequestChannel;
import uk.ac.uwl.lhm.domain.TreatmentCourse;

/**
 * A read-only view of a course for staff screens (A1 InitiationView). Fields that do not apply
 * yet are null; the view never exposes the course object itself.
 *
 * @param courseId the course
 * @param revision the stored revision
 * @param patientId the patient
 * @param patientName the patient's name
 * @param channel how the request arrived
 * @param contactPractitioner the contact's name, or null
 * @param reviewRecorded whether the history review is saved
 * @param estimateCount how many estimate versions exist
 * @param currentEstimateId the current estimate, or null
 * @param currentAmount the current amount, or null
 * @param decisionStatus the insurer decision on the current estimate, or null
 * @param agreedFunding the agreed funding source, or null
 * @param initiationSatisfied whether initiation is complete
 */
public record InitiationView(CourseId courseId, int revision, PatientId patientId,
    String patientName, RequestChannel channel, String contactPractitioner,
    boolean reviewRecorded, int estimateCount, EstimateId currentEstimateId,
    Money currentAmount, DecisionStatus decisionStatus, FundingSource agreedFunding,
    boolean initiationSatisfied) {

  /**
   * Builds the view of a course.
   *
   * @param course the course
   * @return its view
   */
  public static InitiationView of(TreatmentCourse course) {
    CostEstimate current = course.currentEstimate().orElse(null);
    return new InitiationView(course.id(), course.revision(), course.patient().id(),
        course.patient().details().givenName() + " " + course.patient().details().familyName(),
        course.appointmentRequest().channel(),
        course.contactPractitioner().map(Practitioner::displayName).orElse(null),
        course.review().isPresent(), course.estimates().size(),
        current == null ? null : current.id(),
        current == null ? null : current.amount(),
        current == null ? null : current.decision().map(InsuranceDecision::status).orElse(null),
        current == null ? null
            : current.agreement().map(EstimateAgreement::funding).orElse(null),
        course.isInitiationSatisfied());
  }
}
