package lhm.domain;

import static lhm.domain.EstimateTest.assertPre;
import static lhm.domain.Fixtures.agreement;
import static lhm.domain.Fixtures.amira;
import static lhm.domain.Fixtures.approved;
import static lhm.domain.Fixtures.daniel;
import static lhm.domain.Fixtures.denied;
import static lhm.domain.Fixtures.estimate;
import static lhm.domain.Fixtures.policy;
import static lhm.domain.Fixtures.sarah;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import lhm.common.ContractViolation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The patient's agreement and the completion of initiation (BR-13 to BR-16). */
class AgreementTest {

  @ParameterizedTest(name = "{0} with decision {1} -> {2}")
  @CsvSource({"SELF_PAY, NONE, true", "SELF_PAY, DENIED, true", "SELF_PAY, APPROVED, true",
      "INSURED, NONE, false", "INSURED, DENIED, false", "INSURED, APPROVED, true"})
  @DisplayName("inv F_insuredNeedsApproval (decision table: funding x decision)")
  void insuredNeedsApproval(FundingSource funding, String decision, boolean holds) {
    InsuranceDecision d = null;
    if ("APPROVED".equals(decision)) {
      d = approved(policy(amira()), null);
    } else if ("DENIED".equals(decision)) {
      d = denied(policy(amira()));
    }
    assertEquals(holds, EstimateAgreement.insuredNeedsApproval(funding, d));
  }

  @Test
  @DisplayName("Self-pay agreement completes initiation (posts agreementOnCurrent, "
      + "initiationSatisfied)")
  void selfPayCompletes() {
    TreatmentCourse course = Fixtures.estimatedCourse();
    CostEstimate current = course.currentEstimate().orElseThrow();
    course.recordAgreement(agreement(current, amira(), FundingSource.SELF_PAY));
    assertTrue(course.isInitiationSatisfied());
    assertEquals(FundingSource.SELF_PAY, current.agreement().orElseThrow().funding());
  }

  @Test
  @DisplayName("addEstimate pre noAgreementYet: no new estimate after the agreement; the course "
      + "is unchanged and still valid")
  void noEstimateAfterAgreement() {
    TreatmentCourse course = Fixtures.estimatedCourse();
    CostEstimate agreed = course.currentEstimate().orElseThrow();
    course.recordAgreement(agreement(agreed, amira(), FundingSource.SELF_PAY));
    List<CostEstimate> before = List.copyOf(course.estimates());
    assertPre("TreatmentCourse::addEstimate pre noAgreementYet",
        () -> course.addEstimate(estimate("E-9999", sarah(), "10.00")));
    assertEquals(before, course.estimates());
    assertEquals(agreed, course.currentEstimate().orElseThrow());
    course.checkInvariants();
    assertTrue(course.isInitiationSatisfied());
  }

  @Test
  @DisplayName("Insured agreement with an approved decision completes initiation")
  void insuredApprovedCompletes() {
    TreatmentCourse course = Fixtures.estimatedCourse();
    course.recordInsuranceDecision(approved(policy(amira()), "75.00"));
    course.recordAgreement(
        agreement(course.currentEstimate().orElseThrow(), amira(), FundingSource.INSURED));
    assertTrue(course.isInitiationSatisfied());
  }

  @Test
  @DisplayName("pre insuredNeedsApproval: insured agreement after a denial is refused")
  void insuredAfterDenialRefused() {
    TreatmentCourse course = Fixtures.estimatedCourse();
    course.recordInsuranceDecision(denied(policy(amira())));
    CostEstimate current = course.currentEstimate().orElseThrow();
    assertPre("TreatmentCourse::recordAgreement pre insuredNeedsApproval",
        () -> course.recordAgreement(agreement(current, amira(), FundingSource.INSURED)));
    assertFalse(course.isInitiationSatisfied());
  }

  @Test
  @DisplayName("After a denial the patient can switch to self-pay (A1 12.3)")
  void deniedThenSelfPay() {
    TreatmentCourse course = Fixtures.estimatedCourse();
    course.recordInsuranceDecision(denied(policy(amira())));
    course.recordAgreement(
        agreement(course.currentEstimate().orElseThrow(), amira(), FundingSource.SELF_PAY));
    assertTrue(course.isInitiationSatisfied());
  }

  @Test
  @DisplayName("pre readyForAgreement: no agreement before allocation and review")
  void readyForAgreement() {
    TreatmentCourse course = Fixtures.allocatedCourse();
    CostEstimate loose = estimate("E-0001", sarah(), "10");
    assertPre("TreatmentCourse::recordAgreement pre readyForAgreement",
        () -> course.recordAgreement(agreement(loose, amira(), FundingSource.SELF_PAY)));
  }

  @Test
  @DisplayName("pre agreesCurrentEstimate: an older version cannot be agreed (A1 2.6)")
  void olderVersionRefused() {
    TreatmentCourse course = Fixtures.estimatedCourse();
    CostEstimate first = course.currentEstimate().orElseThrow();
    course.addEstimate(estimate("E-0002", sarah(), "900.00"));
    assertPre("TreatmentCourse::recordAgreement pre agreesCurrentEstimate",
        () -> course.recordAgreement(agreement(first, amira(), FundingSource.SELF_PAY)));
  }

  @Test
  @DisplayName("pre agreesCurrentEstimate: the current estimate can be agreed only once")
  void agreedOnlyOnce() {
    TreatmentCourse course = Fixtures.estimatedCourse();
    CostEstimate current = course.currentEstimate().orElseThrow();
    course.recordAgreement(agreement(current, amira(), FundingSource.SELF_PAY));
    assertPre("TreatmentCourse::recordAgreement pre agreesCurrentEstimate",
        () -> course.recordAgreement(agreement(current, amira(), FundingSource.SELF_PAY)));
  }

  @Test
  @DisplayName("pre agreedByCoursePatient: only the course's patient can agree")
  void otherPatientRefused() {
    TreatmentCourse course = Fixtures.estimatedCourse();
    CostEstimate current = course.currentEstimate().orElseThrow();
    assertPre("TreatmentCourse::recordAgreement pre agreedByCoursePatient",
        () -> course.recordAgreement(agreement(current, daniel(), FundingSource.SELF_PAY)));
  }

  @Test
  @DisplayName("inv M_agreement_parts: estimate, patient and recorder are required")
  void agreementParts() {
    ContractViolation v = assertThrows(ContractViolation.class,
        () -> new EstimateAgreement(new AgreementId("A-9"), Fixtures.T2, null, amira(), sarah(),
            FundingSource.SELF_PAY));
    assertEquals("EstimateAgreement::M_agreement_parts", v.constraintId());
  }

  @Test
  @DisplayName("Agreement invariants E_atMostOneAgreedEstimate and E_agreementOnlyOnCurrent")
  void agreementInvariants() {
    CostEstimate e1 = estimate("E-1", sarah(), "10");
    CostEstimate e2 = estimate("E-2", sarah(), "10");
    assertTrue(TreatmentCourse.atMostOneAgreedEstimate(List.of(e1, e2)));
    assertTrue(TreatmentCourse.agreementOnlyOnCurrent(List.of(e1, e2), e2));
    e1.attachAgreement(agreement(e1, amira(), FundingSource.SELF_PAY));
    assertTrue(TreatmentCourse.atMostOneAgreedEstimate(List.of(e1, e2)));
    assertFalse(TreatmentCourse.agreementOnlyOnCurrent(List.of(e1, e2), e2));
    assertTrue(TreatmentCourse.agreementOnlyOnCurrent(List.of(e1, e2), e1));
    e2.attachAgreement(agreement(e2, amira(), FundingSource.SELF_PAY));
    assertFalse(TreatmentCourse.atMostOneAgreedEstimate(List.of(e1, e2)));
  }

  @Test
  @DisplayName("inv N_agreedByCoursePatient")
  void agreedByCoursePatient() {
    CostEstimate e1 = estimate("E-1", sarah(), "10");
    EstimateAgreement a = agreement(e1, amira(), FundingSource.SELF_PAY);
    assertTrue(EstimateAgreement.agreedByCoursePatient(a, amira()));
    assertFalse(EstimateAgreement.agreedByCoursePatient(a, daniel()));
  }

  @Test
  @DisplayName("Write-once links: a second decision or agreement on one estimate is refused")
  void writeOnceLinks() {
    CostEstimate e1 = estimate("E-1", sarah(), "10");
    e1.attachAgreement(agreement(e1, amira(), FundingSource.SELF_PAY));
    assertThrows(IllegalStateException.class,
        () -> e1.attachAgreement(agreement(e1, amira(), FundingSource.SELF_PAY)));
    e1.attachDecision(denied(policy(amira())));
    assertThrows(IllegalStateException.class, () -> e1.attachDecision(denied(policy(amira()))));
  }

  @Test
  @DisplayName("A copy of a course owns copies of its estimates (no shared state)")
  void copiesAreDeep() {
    TreatmentCourse original = Fixtures.estimatedCourse();
    TreatmentCourse copy = original.copy();
    copy.recordAgreement(
        agreement(copy.currentEstimate().orElseThrow(), amira(), FundingSource.SELF_PAY));
    assertTrue(copy.isInitiationSatisfied());
    assertFalse(original.isInitiationSatisfied());
    assertTrue(original.currentEstimate().orElseThrow().agreement().isEmpty());
  }
}
