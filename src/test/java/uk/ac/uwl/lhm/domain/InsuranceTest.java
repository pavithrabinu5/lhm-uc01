package uk.ac.uwl.lhm.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static uk.ac.uwl.lhm.domain.EstimateTest.assertPre;
import static uk.ac.uwl.lhm.domain.Fixtures.amira;
import static uk.ac.uwl.lhm.domain.Fixtures.approved;
import static uk.ac.uwl.lhm.domain.Fixtures.daniel;
import static uk.ac.uwl.lhm.domain.Fixtures.denied;
import static uk.ac.uwl.lhm.domain.Fixtures.policy;

import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import uk.ac.uwl.lhm.common.ContractViolation;

/** Insurer decisions on one estimate version (BR-11, BR-12). */
class InsuranceTest {

  @ParameterizedTest(name = "{0} with surcharge ''{1}'' -> {2}")
  @CsvSource({"APPROVED, '', true", "APPROVED, 75.00, true", "APPROVED, 0.00, false",
      "DENIED, '', true", "DENIED, 5.00, false", "DENIED, 75.00, false"})
  @DisplayName("inv F_surchargeOnlyOnApproval (decision table)")
  void surchargeRule(DecisionStatus status, String surcharge, boolean holds) {
    Money money = surcharge.isEmpty() ? null : Money.gbp(surcharge);
    assertEquals(holds, InsuranceDecision.surchargeOnlyOnApproval(status, money));
  }

  @Test
  @DisplayName("A denial with a surcharge is rejected")
  void deniedWithSurchargeRejected() {
    ContractViolation v = assertThrows(ContractViolation.class,
        () -> new InsuranceDecision(new DecisionId("D-9"), DecisionStatus.DENIED,
            Money.gbp("5"), "x", Fixtures.T2, policy(amira())));
    assertEquals("InsuranceDecision::F_surchargeOnlyOnApproval", v.constraintId());
  }

  @ParameterizedTest(name = "valid until {0}, decided {1} -> {2}")
  @CsvSource({"2026-11-22, 2026-11-22T10:00:00Z, true", "2026-11-21, 2026-11-22T10:00:00Z, false",
      "2026-11-22, 2026-11-22T23:30:00Z, true"})
  @DisplayName("inv F_policyValidWhenDecided: boundary on the expiry day (London time)")
  void policyValidOnDecisionDay(String validUntil, String decidedAt, boolean holds) {
    assertEquals(holds, InsuranceDecision.policyValidWhenDecided(LocalDate.parse(validUntil),
        Instant.parse(decidedAt)));
  }

  @Test
  @DisplayName("A decision under an expired policy is rejected")
  void expiredPolicyRejected() {
    InsurancePolicy expired = new InsurancePolicy(new PolicyId("POL-1"), "N", LocalDate.of(2026, 1,
        1), Fixtures.thames(), amira().id());
    ContractViolation v = assertThrows(ContractViolation.class, () -> approved(expired, null));
    assertEquals("InsuranceDecision::F_policyValidWhenDecided", v.constraintId());
  }

  @Test
  @DisplayName("inv M_decision_parts and M_policy_parts: required ends are enforced")
  void requiredEnds() {
    ContractViolation v = assertThrows(ContractViolation.class,
        () -> new InsuranceDecision(new DecisionId("D-9"), DecisionStatus.DENIED, null, null,
            Fixtures.T2, null));
    assertEquals("InsuranceDecision::M_decision_parts", v.constraintId());
    ContractViolation w = assertThrows(ContractViolation.class,
        () -> new InsurancePolicy(new PolicyId("P"), "N", LocalDate.MAX, null, amira().id()));
    assertEquals("InsurancePolicy::M_policy_parts", w.constraintId());
  }

  @Test
  @DisplayName("recordInsuranceDecision: posts decisionOnCurrent and estimateUnchanged")
  void decisionOnCurrent() {
    TreatmentCourse course = Fixtures.estimatedCourse();
    course.recordInsuranceDecision(approved(policy(amira()), "75.00"));
    InsuranceDecision decision = course.currentEstimate().orElseThrow().decision().orElseThrow();
    assertTrue(decision.isApproved());
    assertEquals(Money.gbp("75.00"), decision.surcharge().orElseThrow());
    assertTrue(decision.reason().isEmpty());
  }

  @Test
  @DisplayName("pre hasCurrentEstimate: no decision without an estimate")
  void needsEstimate() {
    TreatmentCourse course = Fixtures.reviewedCourse();
    assertPre("TreatmentCourse::recordInsuranceDecision pre hasCurrentEstimate",
        () -> course.recordInsuranceDecision(approved(policy(amira()), null)));
  }

  @Test
  @DisplayName("pre noDecisionYet: one decision per estimate version")
  void oneDecisionPerVersion() {
    TreatmentCourse course = Fixtures.estimatedCourse();
    course.recordInsuranceDecision(denied(policy(amira())));
    assertPre("TreatmentCourse::recordInsuranceDecision pre noDecisionYet",
        () -> course.recordInsuranceDecision(approved(policy(amira()), null)));
  }

  @Test
  @DisplayName("A revised estimate starts without a decision, so it needs a new one (BR-11)")
  void revisionNeedsNewDecision() {
    TreatmentCourse course = Fixtures.estimatedCourse();
    course.recordInsuranceDecision(denied(policy(amira())));
    course.addEstimate(Fixtures.estimate("E-0002", Fixtures.sarah(), "900.00"));
    assertTrue(course.currentEstimate().orElseThrow().decision().isEmpty());
    course.recordInsuranceDecision(approved(policy(amira()), null));
    assertTrue(course.currentEstimate().orElseThrow().decision().orElseThrow().isApproved());
  }

  @Test
  @DisplayName("pre policyOfCoursePatient: the policy must be held by the course's patient")
  void policyOfCoursePatient() {
    TreatmentCourse course = Fixtures.estimatedCourse();
    assertPre("TreatmentCourse::recordInsuranceDecision pre policyOfCoursePatient",
        () -> course.recordInsuranceDecision(approved(policy(daniel()), null)));
  }

  @Test
  @DisplayName("inv N_policyHeldByCoursePatient")
  void policyHeldByCoursePatient() {
    InsuranceDecision decision = approved(policy(amira()), null);
    assertTrue(InsuranceDecision.policyHeldByCoursePatient(decision, amira()));
    assertFalse(InsuranceDecision.policyHeldByCoursePatient(decision, daniel()));
  }
}
