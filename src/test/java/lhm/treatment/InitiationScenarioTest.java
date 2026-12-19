package lhm.treatment;

import static lhm.treatment.World.JAMES;
import static lhm.treatment.World.ONLINE;
import static lhm.treatment.World.RECEPTION;
import static lhm.treatment.World.SARAH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import lhm.app.SeedData;
import lhm.clinicaldata.InitiationSummary;
import lhm.common.ErrorCode;
import lhm.common.Result;
import lhm.domain.CostEstimate;
import lhm.domain.CourseId;
import lhm.domain.DecisionStatus;
import lhm.domain.EstimateId;
import lhm.domain.FundingSource;
import lhm.domain.HistoryReview;
import lhm.domain.HistorySnapshot;
import lhm.domain.InsuranceDecision;
import lhm.domain.Money;
import lhm.domain.PatientDetails;
import lhm.domain.PolicyId;
import lhm.domain.PractitionerId;
import lhm.domain.RequestChannel;
import lhm.domain.SnapshotId;
import lhm.history.HistoryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * System tests of UC01 through the InitiationOperations interface, one nested group per row of
 * the A1 use case description (Table 1.4). Each test drives the whole Composition A assembly:
 * system class, stores, history service with the Bridge, EDMS and insurer simulators.
 */
class InitiationScenarioTest {

  private static final PolicyId AMIRA_POLICY = new PolicyId("POL-5001");

  @Nested
  @DisplayName("Main success scenario (A1 steps 1-14, sequence messages 1-28)")
  class MainScenario {

    @Test
    @DisplayName("Self-pay: request, allocation, printed history, review, estimate, agreement")
    void selfPay() {
      World w = new World();
      // messages 1-2: online request
      Result<InitiationReference> intake =
          w.ops.requestInitialTreatment(SeedData.AMIRA, RequestChannel.ONLINE, ONLINE);
      CourseId course = intake.value().courseId();
      assertEquals("C-0001", course.value());
      assertEquals("P-1001", intake.value().patientId().value());
      // her referral letters and insurance policy are filed under the new patient reference
      SeedData.fileRecordsForAmira(w.lhm, intake.value().patientId());
      // messages 5-10: the receptionist finds the request and the directory
      List<InitiationSummary> waiting = w.ops.listRequestsForAllocation(RECEPTION).value();
      assertEquals(List.of(course), waiting.stream().map(InitiationSummary::courseId).toList());
      assertEquals(0, w.ops.getInitiationDetails(course, RECEPTION).value().revision());
      assertEquals(3, w.ops.listPractitioners(RECEPTION).value().size());
      // messages 11-12: allocation
      InitiationView allocated =
          w.ops.allocatePractitioner(course, new PractitionerId("PR-01"), RECEPTION).value();
      assertEquals("Dr Sarah Patel", allocated.contactPractitioner());
      assertTrue(w.ops.listRequestsForAllocation(RECEPTION).value().isEmpty());
      // messages 13-18: the contact opens the course and the history is printed
      assertEquals(1, w.ops.getInitiationDetails(course, SARAH).value().revision());
      HistorySnapshot snapshot = w.ops.printPatientHistory(course, SARAH).value();
      assertEquals(2, snapshot.documents().size());
      assertEquals(1, w.printed.size());
      assertTrue(w.printed.get(0).contains("Clinical reports and documents: 2022"));
      // messages 19-20: review of the received copy
      HistoryReview review = w.ops.recordHistoryReview(course, snapshot.id(),
          "Penicillin allergy in 2022 referral letter", "", true, SARAH).value();
      assertEquals(snapshot.id(), review.reviewedSnapshot().id());
      // messages 21-22: estimate
      CostEstimate estimate = w.ops.recordInitialEstimate(course,
          "Consultation, allergy panel, 2 follow-up check-ups", Money.gbp("1250.00"), SARAH)
          .value();
      // messages 27-28: agreement, self-pay
      InitiationConfirmation confirmation = w.ops.recordEstimateAgreement(course,
          estimate.id(), FundingSource.SELF_PAY, SARAH).value();
      assertEquals(FundingSource.SELF_PAY, confirmation.funding());
      assertEquals(Money.gbp("1250.00"), confirmation.amount());
      assertNull(confirmation.surcharge());
      InitiationView done = w.view(course);
      assertTrue(done.initiationSatisfied());
      // four saved changes: allocation, review, estimate, agreement (printing saves a snapshot)
      assertEquals(4, done.revision());
    }

    @Test
    @DisplayName("Insured: the insurer approves with a surcharge (A1 12.1-12.2, messages 23-26)")
    void insuredApproved() {
      World w = new World();
      CourseId course = w.amiraEstimated();
      EstimateId estimate = w.view(course).currentEstimateId();
      InsuranceDecision decision =
          w.ops.requestInsuranceApproval(course, estimate, AMIRA_POLICY, SARAH).value();
      assertEquals(DecisionStatus.APPROVED, decision.status());
      assertEquals("THI-778812", w.lhm.insurer().lastRequest().orElseThrow().policyNumber());
      assertEquals("E-0001", w.lhm.insurer().lastRequest().orElseThrow().estimateReference());
      InitiationConfirmation confirmation = w.agree(course, FundingSource.INSURED).value();
      assertEquals(Money.gbp("75.00"), confirmation.surcharge());
      assertEquals(DecisionStatus.APPROVED, w.view(course).decisionStatus());
      assertTrue(w.view(course).initiationSatisfied());
      // five saved changes: allocation, review, estimate, insurer decision, agreement
      assertEquals(5, w.view(course).revision());
    }
  }

  @Nested
  @DisplayName("1.1 and 2.x: intake")
  class Intake {

    @Test
    @DisplayName("1.1 A receptionist enters a walk-in request")
    void walkIn() {
      World w = new World();
      Result<InitiationReference> result =
          w.ops.requestInitialTreatment(SeedData.DANIEL, RequestChannel.WALK_IN, RECEPTION);
      assertTrue(result.isSuccess());
      assertEquals(RequestChannel.WALK_IN,
          w.ops.listRequestsForAllocation(RECEPTION).value().get(0).channel());
    }

    @Test
    @DisplayName("1.1 Only a receptionist may enter a walk-in request")
    void walkInNeedsReceptionist() {
      World w = new World();
      assertEquals(ErrorCode.NOT_AUTHORISED, w.ops.requestInitialTreatment(SeedData.DANIEL,
          RequestChannel.WALK_IN, SARAH).error());
      assertEquals(ErrorCode.NOT_AUTHORISED, w.ops.requestInitialTreatment(SeedData.DANIEL,
          RequestChannel.WALK_IN, ONLINE).error());
    }

    @Test
    @DisplayName("2.1 Missing details: corrections requested, nothing recorded")
    void invalidDetails() {
      World w = new World();
      PatientDetails noName = new PatientDetails("", "Daniel", LocalDate.of(1975, 2, 3), "x");
      Result<InitiationReference> result =
          w.ops.requestInitialTreatment(noName, RequestChannel.ONLINE, ONLINE);
      assertEquals(ErrorCode.INVALID_INPUT, result.error());
      assertEquals("LHMPracticeManagementSystem::requestInitialTreatment pre detailsComplete",
          result.detail());
      assertTrue(w.ops.listRequestsForAllocation(RECEPTION).value().isEmpty());
    }

    @Test
    @DisplayName("2.1 A date of birth in the future is invalid")
    void futureBirthDate() {
      World w = new World();
      PatientDetails future = new PatientDetails("Okoye", "Daniel", LocalDate.of(2030, 1, 1),
          "x");
      assertEquals(ErrorCode.INVALID_INPUT,
          w.ops.requestInitialTreatment(future, RequestChannel.ONLINE, ONLINE).error());
    }

    @Test
    @DisplayName("2.2 Possible existing patient: warned without exposing records, no merge")
    void possibleDuplicate() {
      World w = new World();
      Result<InitiationReference> result =
          w.ops.requestInitialTreatment(SeedData.GRACE, RequestChannel.ONLINE, ONLINE);
      assertEquals(ErrorCode.POSSIBLE_DUPLICATE, result.error());
      assertFalse(result.detail().contains("P-0900"));
      assertFalse(result.detail().contains("Smith"));
      assertTrue(w.ops.listRequestsForAllocation(RECEPTION).value().isEmpty());
    }

    @Test
    @DisplayName("Two new patients get separate courses")
    void twoPatients() {
      World w = new World();
      w.amiraRequests();
      w.ops.requestInitialTreatment(SeedData.DANIEL, RequestChannel.ONLINE, ONLINE).value();
      assertEquals(2, w.ops.listRequestsForAllocation(RECEPTION).value().size());
    }
  }

  @Nested
  @DisplayName("5.1: allocation")
  class Allocation {

    @Test
    @DisplayName("allocatePractitioner returns the saved state (revision and contact as stored)")
    void allocationReturnsSavedState() {
      World w = new World();
      CourseId course = w.amiraRequests();
      InitiationView returned =
          w.ops.allocatePractitioner(course, new PractitionerId("PR-01"), RECEPTION).value();
      InitiationView stored = w.view(course);
      assertEquals(stored.revision(), returned.revision());
      assertEquals(1, returned.revision());
      assertEquals(stored.contactPractitioner(), returned.contactPractitioner());
    }

    @Test
    @DisplayName("5.1 Unknown practitioner: no allocation")
    void unknownPractitioner() {
      World w = new World();
      CourseId course = w.amiraRequests();
      Result<InitiationView> result =
          w.ops.allocatePractitioner(course, new PractitionerId("PR-99"), RECEPTION);
      assertEquals(ErrorCode.NOT_FOUND, result.error());
      assertEquals("LHMPracticeManagementSystem::allocatePractitioner pre practitionerExists",
          result.detail());
      assertNull(w.view(course).contactPractitioner());
      assertEquals(0, w.view(course).revision());
    }

    @Test
    @DisplayName("The contact cannot be reallocated during initiation (BR-04)")
    void noReallocation() {
      World w = new World();
      CourseId course = w.allocated(SeedData.AMIRA);
      Result<InitiationView> result =
          w.ops.allocatePractitioner(course, new PractitionerId("PR-02"), RECEPTION);
      assertEquals(ErrorCode.RULE_VIOLATED, result.error());
      assertEquals("TreatmentCourse::allocateContact pre noContactYet", result.detail());
    }

    @Test
    @DisplayName("Unknown course: NOT_FOUND")
    void unknownCourse() {
      World w = new World();
      assertEquals(ErrorCode.NOT_FOUND, w.ops.allocatePractitioner(new CourseId("C-9999"),
          new PractitionerId("PR-01"), RECEPTION).error());
      assertEquals(ErrorCode.NOT_FOUND,
          w.ops.getInitiationDetails(new CourseId("C-9999"), RECEPTION).error());
    }
  }

  @Nested
  @DisplayName("7.1, 8.1, 8.2: printed history and review")
  class HistoryAndReview {

    @Test
    @DisplayName("7.1 EDMS retrieval fails: a failure, not \"no history\"; no review possible")
    void edmsFailure() {
      World w = new World();
      CourseId course = w.allocated(SeedData.AMIRA);
      w.lhm.edms().setAvailable(false);
      Result<HistorySnapshot> result = w.ops.printPatientHistory(course, SARAH);
      assertEquals(ErrorCode.RETRIEVAL_FAILED, result.error());
      assertTrue(w.printed.isEmpty());
      assertEquals(ErrorCode.NOT_FOUND, w.ops.recordHistoryReview(course,
          new SnapshotId("S-0001"), "f", "", true, SARAH).error());
    }

    @Test
    @DisplayName("8.1 No history: an explicit statement is printed and must be carried over")
    void noHistory() {
      World w = new World();
      CourseId course = w.allocated(SeedData.DANIEL);
      HistorySnapshot snapshot = w.ops.printPatientHistory(course, SARAH).value();
      assertEquals(HistoryService.NO_HISTORY_STATEMENT, snapshot.limitations());
      assertTrue(w.printed.get(0).contains(HistoryService.NO_HISTORY_STATEMENT));
      Result<HistoryReview> dropped =
          w.ops.recordHistoryReview(course, snapshot.id(), "None", "", true, SARAH);
      assertEquals(ErrorCode.RULE_VIOLATED, dropped.error());
      assertEquals("HistoryReview::H_limitationsCarriedOver", dropped.detail());
      assertTrue(w.ops.recordHistoryReview(course, snapshot.id(), "No known allergies",
          "No previous history held", true, SARAH).isSuccess());
    }

    @Test
    @DisplayName("8.2 Printing fails: PRINT_FAILED, nothing saved")
    void printRejected() {
      World w = new World();
      CourseId course = w.allocated(SeedData.AMIRA);
      w.printMode = World.PrintMode.REJECT;
      assertEquals(ErrorCode.PRINT_FAILED, w.ops.printPatientHistory(course, SARAH).error());
      w.printMode = World.PrintMode.TIMEOUT;
      Result<HistorySnapshot> unconfirmed = w.ops.printPatientHistory(course, SARAH);
      assertEquals(ErrorCode.PRINT_FAILED, unconfirmed.error());
      assertTrue(unconfirmed.detail().startsWith("print UNCONFIRMED"));
    }

    @Test
    @DisplayName("8.2 No printed copy received: no review can be recorded")
    void copyNotReceived() {
      World w = new World();
      CourseId course = w.allocated(SeedData.AMIRA);
      HistorySnapshot snapshot = w.ops.printPatientHistory(course, SARAH).value();
      Result<HistoryReview> result =
          w.ops.recordHistoryReview(course, snapshot.id(), "f", "", false, SARAH);
      assertEquals(ErrorCode.RULE_VIOLATED, result.error());
      assertEquals("HistoryReview::H_onlyAfterPrintedCopy", result.detail());
      assertFalse(w.view(course).reviewRecorded());
    }

    @Test
    @DisplayName("A review must name a snapshot of the course's own patient")
    void snapshotOfAnotherPatient() {
      World w = new World();
      CourseId amira = w.allocated(SeedData.AMIRA);
      CourseId daniel = w.allocated(SeedData.DANIEL);
      HistorySnapshot danielsSnapshot = w.ops.printPatientHistory(daniel, SARAH).value();
      Result<HistoryReview> result = w.ops.recordHistoryReview(amira, danielsSnapshot.id(), "f",
          "No previous history held", true, SARAH);
      assertEquals("TreatmentCourse::recordReview pre snapshotOfCoursePatient", result.detail());
    }

    @Test
    @DisplayName("No printout before a contact practitioner is allocated")
    void printNeedsContact() {
      World w = new World();
      CourseId course = w.amiraRequests();
      assertEquals(ErrorCode.NOT_AUTHORISED, w.ops.printPatientHistory(course, SARAH).error());
    }
  }

  @Nested
  @DisplayName("11.1 and 13.1: estimates and revisions")
  class Estimates {

    @Test
    @DisplayName("11.1 Invalid estimate: correction requested (amount and services checked)")
    void invalidEstimate() {
      World w = new World();
      CourseId course = w.amiraReviewed();
      assertEquals(ErrorCode.INVALID_INPUT,
          w.ops.recordInitialEstimate(course, "Consultation", Money.gbp("0.00"), SARAH).error());
      assertEquals(ErrorCode.INVALID_INPUT,
          w.ops.recordInitialEstimate(course, " ", Money.gbp("10.00"), SARAH).error());
      assertEquals(ErrorCode.INVALID_INPUT,
          w.ops.recordInitialEstimate(course, "Consultation", null, SARAH).error());
      assertTrue(w.ops.recordInitialEstimate(course, "Consultation", Money.gbp("0.01"), SARAH)
          .isSuccess());
    }

    @Test
    @DisplayName("No estimate before the history review (BR-08)")
    void estimateNeedsReview() {
      World w = new World();
      CourseId course = w.allocated(SeedData.AMIRA);
      Result<CostEstimate> result =
          w.ops.recordInitialEstimate(course, "Consultation", Money.gbp("10.00"), SARAH);
      assertEquals("TreatmentCourse::addEstimate pre reviewRecorded", result.detail());
    }

    @Test
    @DisplayName("13.1 Revision: the old version can no longer be agreed or sent to the insurer")
    void revision() {
      World w = new World();
      CourseId course = w.amiraEstimated();
      EstimateId first = w.view(course).currentEstimateId();
      CostEstimate revised = w.ops.recordInitialEstimate(course, "Consultation only",
          Money.gbp("400.00"), SARAH).value();
      assertEquals(revised.id(), w.view(course).currentEstimateId());
      assertEquals(2, w.view(course).estimateCount());
      Result<InitiationConfirmation> old =
          w.ops.recordEstimateAgreement(course, first, FundingSource.SELF_PAY, SARAH);
      assertEquals("TreatmentCourse::recordAgreement pre agreesCurrentEstimate", old.detail());
      Result<InsuranceDecision> oldApproval =
          w.ops.requestInsuranceApproval(course, first, AMIRA_POLICY, SARAH);
      assertEquals(ErrorCode.RULE_VIOLATED, oldApproval.error());
      assertTrue(w.agree(course, FundingSource.SELF_PAY).isSuccess());
    }
  }

  @Nested
  @DisplayName("12.x and 13.2: insurer decisions and the patient's answer")
  class Insurance {

    @Test
    @DisplayName("A surcharge is confirmed only for an insured agreement, not for self-pay")
    void surchargeOnlyWhenInsured() {
      World w = new World();
      CourseId course = w.amiraEstimated();
      EstimateId estimate = w.view(course).currentEstimateId();
      InsuranceDecision decision =
          w.ops.requestInsuranceApproval(course, estimate, AMIRA_POLICY, SARAH).value();
      assertEquals(Money.gbp("75.00"), decision.surcharge().orElseThrow());
      InitiationConfirmation confirmation = w.agree(course, FundingSource.SELF_PAY).value();
      assertEquals(FundingSource.SELF_PAY, confirmation.funding());
      assertNull(confirmation.surcharge());
    }

    @Test
    @DisplayName("recordInitialEstimate after the agreement: refused by addEstimate pre "
        + "noAgreementYet; nothing is saved")
    void noEstimateAfterAgreement() {
      World w = new World();
      CourseId course = w.amiraEstimated();
      w.agree(course, FundingSource.SELF_PAY).value();
      int revision = w.view(course).revision();
      Result<CostEstimate> late =
          w.ops.recordInitialEstimate(course, "Extra check-up", Money.gbp("50.00"), SARAH);
      assertEquals(ErrorCode.RULE_VIOLATED, late.error());
      assertEquals("TreatmentCourse::addEstimate pre noAgreementYet", late.detail());
      assertEquals(revision, w.view(course).revision());
      assertEquals(1, w.view(course).estimateCount());
    }

    @Test
    @DisplayName("requestInsuranceApproval after the agreement: refused before the insurer is "
        + "asked; nothing is saved")
    void noInsurerRequestAfterAgreement() {
      World w = new World();
      CourseId course = w.amiraEstimated();
      w.agree(course, FundingSource.SELF_PAY).value();
      int revision = w.view(course).revision();
      Result<InsuranceDecision> late = w.ops.requestInsuranceApproval(course,
          w.view(course).currentEstimateId(), AMIRA_POLICY, SARAH);
      assertEquals(ErrorCode.RULE_VIOLATED, late.error());
      assertTrue(w.lhm.insurer().lastRequest().isEmpty());
      assertEquals(revision, w.view(course).revision());
      assertNull(w.view(course).decisionStatus());
    }

    @Test
    @DisplayName("12.3 Denied: insured agreement refused, self-pay still possible")
    void deniedThenSelfPay() {
      World w = new World();
      w.lhm.insurer().willDeny("THI-778812", "Allergy testing not covered");
      CourseId course = w.amiraEstimated();
      InsuranceDecision decision = w.ops.requestInsuranceApproval(course,
          w.view(course).currentEstimateId(), AMIRA_POLICY, SARAH).value();
      assertEquals(DecisionStatus.DENIED, decision.status());
      Result<InitiationConfirmation> insured = w.agree(course, FundingSource.INSURED);
      assertEquals("TreatmentCourse::recordAgreement pre insuredNeedsApproval", insured.detail());
      assertTrue(w.agree(course, FundingSource.SELF_PAY).isSuccess());
    }

    @Test
    @DisplayName("12.3 Denied, then revised: the revision needs a new decision (BR-11)")
    void deniedThenRevised() {
      World w = new World();
      w.lhm.insurer().willDeny("THI-778812", "Allergy testing not covered");
      CourseId course = w.amiraEstimated();
      w.ops.requestInsuranceApproval(course, w.view(course).currentEstimateId(), AMIRA_POLICY,
          SARAH).value();
      w.ops.recordInitialEstimate(course, "Consultation only", Money.gbp("400.00"), SARAH)
          .value();
      assertEquals(ErrorCode.RULE_VIOLATED, w.agree(course, FundingSource.INSURED).error());
      w.lhm.insurer().willApprove("THI-778812", null);
      w.ops.requestInsuranceApproval(course, w.view(course).currentEstimateId(), AMIRA_POLICY,
          SARAH).value();
      assertTrue(w.agree(course, FundingSource.INSURED).isSuccess());
    }

    @Test
    @DisplayName("12.4 No insurer decision: failure, nothing recorded, no insured agreement")
    void noDecision() {
      World w = new World();
      w.lhm.insurer().willNotRespond("THI-778812");
      CourseId course = w.amiraEstimated();
      int revision = w.view(course).revision();
      Result<InsuranceDecision> result = w.ops.requestInsuranceApproval(course,
          w.view(course).currentEstimateId(), AMIRA_POLICY, SARAH);
      assertEquals(ErrorCode.INSURER_NO_RESPONSE, result.error());
      assertNull(w.view(course).decisionStatus());
      assertEquals(revision, w.view(course).revision());
      assertEquals(ErrorCode.RULE_VIOLATED, w.agree(course, FundingSource.INSURED).error());
    }

    @Test
    @DisplayName("12.1 A policy held by another patient is refused before the insurer is asked")
    void policyOfAnotherPatient() {
      World w = new World();
      CourseId course = w.amiraEstimated();
      Result<InsuranceDecision> result = w.ops.requestInsuranceApproval(course,
          w.view(course).currentEstimateId(), new PolicyId("POL-6001"), SARAH);
      assertEquals("TreatmentCourse::recordInsuranceDecision pre policyOfCoursePatient",
          result.detail());
      assertTrue(w.lhm.insurer().lastRequest().isEmpty());
    }

    @Test
    @DisplayName("One decision per estimate version; unknown policy or estimate is NOT_FOUND")
    void oneDecisionAndLookups() {
      World w = new World();
      CourseId course = w.amiraEstimated();
      EstimateId current = w.view(course).currentEstimateId();
      w.ops.requestInsuranceApproval(course, current, AMIRA_POLICY, SARAH).value();
      assertEquals("TreatmentCourse::recordInsuranceDecision pre noDecisionYet",
          w.ops.requestInsuranceApproval(course, current, AMIRA_POLICY, SARAH).detail());
      assertEquals(ErrorCode.NOT_FOUND, w.ops.requestInsuranceApproval(course, current,
          new PolicyId("POL-0000"), SARAH).error());
      assertEquals(ErrorCode.NOT_FOUND, w.ops.requestInsuranceApproval(course,
          new EstimateId("E-9999"), AMIRA_POLICY, SARAH).error());
      assertEquals(ErrorCode.NOT_FOUND, w.ops.recordEstimateAgreement(course,
          new EstimateId("E-9999"), FundingSource.SELF_PAY, SARAH).error());
    }

    @Test
    @DisplayName("13.2 The patient declines: nothing is submitted and initiation is not satisfied")
    void declines() {
      World w = new World();
      CourseId course = w.amiraEstimated();
      assertFalse(w.view(course).initiationSatisfied());
      assertNull(w.view(course).agreedFunding());
    }

    @Test
    @DisplayName("The agreement can be recorded only once")
    void agreedOnce() {
      World w = new World();
      CourseId course = w.amiraEstimated();
      w.agree(course, FundingSource.SELF_PAY).value();
      assertEquals(ErrorCode.RULE_VIOLATED, w.agree(course, FundingSource.SELF_PAY).error());
      assertEquals(FundingSource.SELF_PAY, w.view(course).agreedFunding());
    }
  }

  @Nested
  @DisplayName("Any step: authority")
  class Authority {

    @Test
    @DisplayName("Another practitioner cannot act on the course; nothing changes")
    void otherPractitioner() {
      World w = new World();
      CourseId course = w.amiraEstimated();
      final int revision = w.view(course).revision();
      EstimateId current = w.view(course).currentEstimateId();
      assertEquals(ErrorCode.NOT_AUTHORISED, w.ops.printPatientHistory(course, JAMES).error());
      assertEquals(ErrorCode.NOT_AUTHORISED, w.ops.recordInitialEstimate(course, "x",
          Money.gbp("1.00"), JAMES).error());
      assertEquals(ErrorCode.NOT_AUTHORISED, w.ops.requestInsuranceApproval(course, current,
          AMIRA_POLICY, JAMES).error());
      assertEquals(ErrorCode.NOT_AUTHORISED, w.ops.recordEstimateAgreement(course, current,
          FundingSource.SELF_PAY, JAMES).error());
      assertEquals(ErrorCode.NOT_AUTHORISED, w.ops.recordHistoryReview(course,
          new SnapshotId("S-0001"), "f", "", true, JAMES).error());
      assertEquals(ErrorCode.NOT_AUTHORISED, w.ops.getInitiationDetails(course, JAMES).error());
      assertEquals(revision, w.view(course).revision());
    }

    @Test
    @DisplayName("A receptionist cannot do clinical steps; a practitioner cannot allocate")
    void rolesSeparated() {
      World w = new World();
      CourseId course = w.amiraRequests();
      assertEquals(ErrorCode.NOT_AUTHORISED,
          w.ops.printPatientHistory(course, RECEPTION).error());
      assertEquals(ErrorCode.NOT_AUTHORISED,
          w.ops.allocatePractitioner(course, new PractitionerId("PR-01"), SARAH).error());
      assertEquals(ErrorCode.NOT_AUTHORISED, w.ops.listRequestsForAllocation(SARAH).error());
      assertEquals(ErrorCode.NOT_AUTHORISED, w.ops.listPractitioners(ONLINE).error());
    }
  }
}
