package uk.ac.uwl.lhm.treatment;

import java.util.List;
import uk.ac.uwl.lhm.clinicaldata.InitiationSummary;
import uk.ac.uwl.lhm.common.Result;
import uk.ac.uwl.lhm.domain.CostEstimate;
import uk.ac.uwl.lhm.domain.CourseId;
import uk.ac.uwl.lhm.domain.EstimateId;
import uk.ac.uwl.lhm.domain.FundingSource;
import uk.ac.uwl.lhm.domain.HistoryReview;
import uk.ac.uwl.lhm.domain.HistorySnapshot;
import uk.ac.uwl.lhm.domain.InsuranceDecision;
import uk.ac.uwl.lhm.domain.Money;
import uk.ac.uwl.lhm.domain.PatientDetails;
import uk.ac.uwl.lhm.domain.PolicyId;
import uk.ac.uwl.lhm.domain.PractitionerId;
import uk.ac.uwl.lhm.domain.RequestChannel;
import uk.ac.uwl.lhm.domain.SnapshotId;
import uk.ac.uwl.lhm.staffaccess.CallerContext;

/**
 * The provided interface of the Treatment Management component: the ten system operations of
 * UC01, with the A1 signatures (A1 Figure 2 and Section 5.7). Every operation returns a
 * {@link Result}; none throws for a business failure.
 */
public interface InitiationOperations {

  /**
   * Records a new patient's request and creates the treatment course (A1 messages 1-4).
   *
   * @param details the patient's details
   * @param channel online or walk-in
   * @param caller the patient (online) or the receptionist (walk-in)
   * @return the identifiers created
   */
  Result<InitiationReference> requestInitialTreatment(PatientDetails details,
      RequestChannel channel, CallerContext caller);

  /**
   * Lists requests waiting for a practitioner (A1 messages 5-6).
   *
   * @param caller the receptionist
   * @return the waiting requests
   */
  Result<List<InitiationSummary>> listRequestsForAllocation(CallerContext caller);

  /**
   * Shows a course (A1 messages 7-8 and 13-14).
   *
   * @param courseId the course
   * @param caller the receptionist or the contact practitioner
   * @return the course view
   */
  Result<InitiationView> getInitiationDetails(CourseId courseId, CallerContext caller);

  /**
   * Lists the practitioner directory (A1 messages 9-10).
   *
   * @param caller the receptionist
   * @return the practitioners
   */
  Result<List<PractitionerSummary>> listPractitioners(CallerContext caller);

  /**
   * Records the contact practitioner chosen by LHM (A1 messages 11-12).
   *
   * @param courseId the course
   * @param practitionerId the chosen practitioner
   * @param caller the receptionist
   * @return the updated view
   */
  Result<InitiationView> allocatePractitioner(CourseId courseId, PractitionerId practitionerId,
      CallerContext caller);

  /**
   * Retrieves, prints and saves the patient's history (A1 messages 15-18).
   *
   * @param courseId the course
   * @param caller the contact practitioner
   * @return the printed and saved snapshot
   */
  Result<HistorySnapshot> printPatientHistory(CourseId courseId, CallerContext caller);

  /**
   * Records the review of the printed history (A1 messages 19-20).
   *
   * @param courseId the course
   * @param snapshotId the printed snapshot
   * @param findings the findings
   * @param limitations the limitations noted
   * @param printedCopyReceived whether the paper copy was received
   * @param caller the contact practitioner
   * @return the saved review
   */
  Result<HistoryReview> recordHistoryReview(CourseId courseId, SnapshotId snapshotId,
      String findings, String limitations, boolean printedCopyReceived, CallerContext caller);

  /**
   * Records a new estimate version (A1 messages 21-22).
   *
   * @param courseId the course
   * @param proposedServices the services proposed
   * @param amount the estimated cost
   * @param caller the contact practitioner
   * @return the saved estimate
   */
  Result<CostEstimate> recordInitialEstimate(CourseId courseId, String proposedServices,
      Money amount, CallerContext caller);

  /**
   * Asks the insurer to approve the current estimate (A1 messages 23-26, UC01.2).
   *
   * @param courseId the course
   * @param estimateId the current estimate
   * @param policyId the patient's policy
   * @param caller the contact practitioner
   * @return the recorded decision, approved or denied
   */
  Result<InsuranceDecision> requestInsuranceApproval(CourseId courseId, EstimateId estimateId,
      PolicyId policyId, CallerContext caller);

  /**
   * Records the patient's agreement to the current estimate (A1 messages 27-28).
   *
   * @param courseId the course
   * @param estimateId the current estimate
   * @param funding self-pay or insured
   * @param caller the contact practitioner
   * @return the initiation confirmation
   */
  Result<InitiationConfirmation> recordEstimateAgreement(CourseId courseId,
      EstimateId estimateId, FundingSource funding, CallerContext caller);
}
