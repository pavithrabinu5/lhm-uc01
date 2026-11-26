package uk.ac.uwl.lhm.treatment;

import java.time.Clock;
import java.util.List;
import uk.ac.uwl.lhm.clinicaldata.HistoryStore;
import uk.ac.uwl.lhm.clinicaldata.InitiationStore;
import uk.ac.uwl.lhm.clinicaldata.InitiationSummary;
import uk.ac.uwl.lhm.common.IdSource;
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
import uk.ac.uwl.lhm.history.HistoryOperations;
import uk.ac.uwl.lhm.insurance.InsuranceGateway;
import uk.ac.uwl.lhm.staffaccess.CallerContext;
import uk.ac.uwl.lhm.staffaccess.StaffAccessPolicy;

/** Red-phase stub. */
public final class LHMPracticeManagementSystem implements InitiationOperations {
  public LHMPracticeManagementSystem(InitiationStore store, HistoryStore historyStore, HistoryOperations history, StaffAccessPolicy access, InsuranceGateway insurance, Clock clock, IdSource ids) {
  }

  @Override
  public Result<InitiationReference> requestInitialTreatment(PatientDetails details, RequestChannel channel, CallerContext caller) {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public Result<List<InitiationSummary>> listRequestsForAllocation(CallerContext caller) {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public Result<InitiationView> getInitiationDetails(CourseId courseId, CallerContext caller) {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public Result<List<PractitionerSummary>> listPractitioners(CallerContext caller) {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public Result<InitiationView> allocatePractitioner(CourseId courseId, PractitionerId practitionerId, CallerContext caller) {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public Result<HistorySnapshot> printPatientHistory(CourseId courseId, CallerContext caller) {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public Result<HistoryReview> recordHistoryReview(CourseId courseId, SnapshotId snapshotId, String findings, String limitations, boolean printedCopyReceived, CallerContext caller) {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public Result<CostEstimate> recordInitialEstimate(CourseId courseId, String proposedServices, Money amount, CallerContext caller) {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public Result<InsuranceDecision> requestInsuranceApproval(CourseId courseId, EstimateId estimateId, PolicyId policyId, CallerContext caller) {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public Result<InitiationConfirmation> recordEstimateAgreement(CourseId courseId, EstimateId estimateId, FundingSource funding, CallerContext caller) {
    throw new UnsupportedOperationException("not implemented");
  }
}
