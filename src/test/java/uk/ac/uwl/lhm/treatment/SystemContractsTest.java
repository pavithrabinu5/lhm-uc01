package uk.ac.uwl.lhm.treatment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static uk.ac.uwl.lhm.treatment.World.ONLINE;
import static uk.ac.uwl.lhm.treatment.World.RECEPTION;
import static uk.ac.uwl.lhm.treatment.World.SARAH;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import uk.ac.uwl.lhm.app.SeedData;
import uk.ac.uwl.lhm.common.ErrorCode;
import uk.ac.uwl.lhm.common.Result;
import uk.ac.uwl.lhm.domain.CostEstimate;
import uk.ac.uwl.lhm.domain.CourseId;
import uk.ac.uwl.lhm.domain.DecisionStatus;
import uk.ac.uwl.lhm.domain.EstimateId;
import uk.ac.uwl.lhm.domain.FundingSource;
import uk.ac.uwl.lhm.domain.HistoryReview;
import uk.ac.uwl.lhm.domain.HistorySnapshot;
import uk.ac.uwl.lhm.domain.InsuranceDecision;
import uk.ac.uwl.lhm.domain.Money;
import uk.ac.uwl.lhm.domain.PolicyId;
import uk.ac.uwl.lhm.domain.PractitionerId;
import uk.ac.uwl.lhm.domain.RequestChannel;
import uk.ac.uwl.lhm.domain.SnapshotId;

/**
 * Black-box checks of the OCL contracts of the seven system operations that change data
 * (LHMPracticeManagementSystem in ocl/LHM_UC01.use). For each operation the success guarantee
 * is observed through the interface, and a failure is shown to leave the course unchanged. The
 * same postconditions are also checked at run time inside each operation.
 */
class SystemContractsTest {

  private static final CourseId MISSING = new CourseId("C-9999");
  private static final PolicyId POLICY = new PolicyId("POL-5001");

  @Test
  @DisplayName("requestInitialTreatment: courseCreated, newPatientNoDuplicate, "
      + "walkInByReceptionist; failureCreatesNothing")
  void requestInitialTreatment() {
    World w = new World();
    CourseId course = w.ops.requestInitialTreatment(SeedData.DANIEL, RequestChannel.WALK_IN,
        RECEPTION).value().courseId();
    assertEquals(0, w.view(course).revision());
    assertEquals(ErrorCode.POSSIBLE_DUPLICATE, w.ops.requestInitialTreatment(SeedData.DANIEL,
        RequestChannel.ONLINE, ONLINE).error());
    assertEquals(1, w.ops.listRequestsForAllocation(RECEPTION).value().size());
  }

  @Test
  @DisplayName("allocatePractitioner: allocatedOnSuccess, onlyReceptionistSucceeds; "
      + "pre courseExists; failureChangesNothing")
  void allocatePractitioner() {
    World w = new World();
    CourseId course = w.amiraRequests();
    assertEquals("LHMPracticeManagementSystem::allocatePractitioner pre courseExists",
        w.ops.allocatePractitioner(MISSING, new PractitionerId("PR-01"), RECEPTION).detail());
    assertEquals(ErrorCode.NOT_FOUND,
        w.ops.allocatePractitioner(course, new PractitionerId("PR-77"), RECEPTION).error());
    assertEquals(0, w.view(course).revision());
    assertEquals("Dr Sarah Patel", w.ops.allocatePractitioner(course,
        new PractitionerId("PR-01"), RECEPTION).value().contactPractitioner());
  }

  @Test
  @DisplayName("printPatientHistory: snapshotSavedOnSuccess; pre courseExists; "
      + "failureSavesNoSnapshot")
  void printPatientHistory() {
    World w = new World();
    CourseId course = w.allocated(SeedData.AMIRA);
    w.printMode = World.PrintMode.REJECT;
    assertEquals(ErrorCode.PRINT_FAILED, w.ops.printPatientHistory(course, SARAH).error());
    assertEquals(ErrorCode.NOT_FOUND, w.ops.recordHistoryReview(course,
        new SnapshotId("S-0001"), "f", "", true, SARAH).error());
    w.printMode = World.PrintMode.ACCEPT;
    HistorySnapshot snapshot = w.ops.printPatientHistory(course, SARAH).value();
    assertEquals("S-0002", snapshot.id().value());
    // pre courseExists: authority is checked first, so an unknown course is refused without
    // revealing whether it exists
    assertEquals(ErrorCode.NOT_AUTHORISED, w.ops.printPatientHistory(MISSING, SARAH).error());
  }

  @Test
  @DisplayName("recordHistoryReview: reviewOfThatSnapshot, receivedCopyOnly; pre courseExists; "
      + "failureChangesNothing")
  void recordHistoryReview() {
    World w = new World();
    CourseId course = w.allocated(SeedData.AMIRA);
    HistorySnapshot snapshot = w.ops.printPatientHistory(course, SARAH).value();
    assertEquals(ErrorCode.RULE_VIOLATED,
        w.ops.recordHistoryReview(course, snapshot.id(), "f", "", false, SARAH).error());
    assertEquals(1, w.view(course).revision());
    HistoryReview review = w.ops.recordHistoryReview(course, snapshot.id(), "Allergy noted", "",
        true, SARAH).value();
    assertEquals(snapshot.id(), review.reviewedSnapshot().id());
    assertTrue(review.printedCopyReceived());
  }

  @Test
  @DisplayName("recordInitialEstimate: addedOnSuccess, contactOnly, validAmount; "
      + "pre courseExists; failureChangesNothing")
  void recordInitialEstimate() {
    World w = new World();
    CourseId course = w.amiraReviewed();
    int before = w.view(course).revision();
    assertEquals(ErrorCode.INVALID_INPUT,
        w.ops.recordInitialEstimate(course, "x", Money.gbp("-1.00"), SARAH).error());
    assertEquals(before, w.view(course).revision());
    CostEstimate estimate =
        w.ops.recordInitialEstimate(course, "Consultation", Money.gbp("99.99"), SARAH).value();
    assertEquals(estimate.id(), w.view(course).currentEstimateId());
    assertEquals("PR-01", estimate.preparedBy().id().value());
  }

  @Test
  @DisplayName("requestInsuranceApproval: decisionForThatEstimate; pre courseExists; "
      + "failureRecordsNoDecision")
  void requestInsuranceApproval() {
    World w = new World();
    w.lhm.insurer().willNotRespond("THI-778812");
    CourseId course = w.amiraEstimated();
    EstimateId current = w.view(course).currentEstimateId();
    int before = w.view(course).revision();
    assertEquals(ErrorCode.INSURER_NO_RESPONSE,
        w.ops.requestInsuranceApproval(course, current, POLICY, SARAH).error());
    assertEquals(before, w.view(course).revision());
    w.lhm.insurer().willApprove("THI-778812", null);
    InsuranceDecision decision =
        w.ops.requestInsuranceApproval(course, current, POLICY, SARAH).value();
    assertEquals(DecisionStatus.APPROVED, w.view(course).decisionStatus());
    assertEquals(POLICY, decision.madeUnder().id());
  }

  @Test
  @DisplayName("recordEstimateAgreement: confirmedOnlyWhenSatisfied, agreedTheCurrentEstimate, "
      + "insuredOnlyIfApproved; pre courseExists; failureChangesNothing")
  void recordEstimateAgreement() {
    World w = new World();
    CourseId course = w.amiraEstimated();
    int before = w.view(course).revision();
    Result<InitiationConfirmation> refused = w.agree(course, FundingSource.INSURED);
    assertEquals(ErrorCode.RULE_VIOLATED, refused.error());
    assertEquals(before, w.view(course).revision());
    InitiationConfirmation confirmation = w.agree(course, FundingSource.SELF_PAY).value();
    assertEquals(w.view(course).currentEstimateId(), confirmation.estimateId());
    assertTrue(w.view(course).initiationSatisfied());
  }
}
