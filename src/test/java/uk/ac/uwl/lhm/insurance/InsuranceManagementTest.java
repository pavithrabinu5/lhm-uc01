package uk.ac.uwl.lhm.insurance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import uk.ac.uwl.lhm.common.ErrorCode;
import uk.ac.uwl.lhm.common.Result;
import uk.ac.uwl.lhm.common.SequentialIdSource;
import uk.ac.uwl.lhm.domain.CostEstimate;
import uk.ac.uwl.lhm.domain.DecisionStatus;
import uk.ac.uwl.lhm.domain.EstimateId;
import uk.ac.uwl.lhm.domain.InsuranceDecision;
import uk.ac.uwl.lhm.domain.InsurancePolicy;
import uk.ac.uwl.lhm.domain.Insurer;
import uk.ac.uwl.lhm.domain.InsurerId;
import uk.ac.uwl.lhm.domain.Money;
import uk.ac.uwl.lhm.domain.PatientId;
import uk.ac.uwl.lhm.domain.PolicyId;
import uk.ac.uwl.lhm.domain.Practitioner;
import uk.ac.uwl.lhm.domain.PractitionerId;
import uk.ac.uwl.lhm.external.SimulatedInsurer;

/**
 * Insurance Management adapts the insurer exchange to InsuranceGateway: it returns a decision or
 * an error and never invents a decision when the insurer does not answer (A1 12.1-12.4, R04).
 */
class InsuranceManagementTest {

  private static final Instant NOW = Instant.parse("2026-11-22T14:00:00Z");
  private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
  private static final InsurancePolicy POLICY = new InsurancePolicy(new PolicyId("POL-5001"),
      "THI-778812", LocalDate.of(2027, 12, 31),
      new Insurer(new InsurerId("INS-1"), "Thames Health Insurance"), new PatientId("P-1001"));
  private static final CostEstimate ESTIMATE = new CostEstimate(new EstimateId("E-0001"), NOW,
      "Consultation, allergy panel", Money.gbp("1250.00"),
      new Practitioner(new PractitionerId("PR-01"), "Dr Sarah Patel"));

  private final SimulatedInsurer insurer = new SimulatedInsurer(CLOCK);
  private final InsuranceGateway gateway =
      new InsuranceManagement(insurer, CLOCK, new SequentialIdSource());

  @Test
  @DisplayName("Approval with a surcharge becomes an APPROVED decision under the policy")
  void approvedWithSurcharge() {
    insurer.willApprove("THI-778812", Money.gbp("75.00"));
    Result<InsuranceDecision> result = gateway.requestApproval(POLICY, ESTIMATE);
    InsuranceDecision decision = result.value();
    assertEquals(DecisionStatus.APPROVED, decision.status());
    assertEquals(Money.gbp("75.00"), decision.surcharge().orElseThrow());
    assertEquals(POLICY, decision.madeUnder());
    assertEquals("D-0001", decision.id().value());
  }

  @Test
  @DisplayName("A denial is a decision too: a successful result with status DENIED")
  void denied() {
    insurer.willDeny("THI-778812", "Allergy testing not covered");
    InsuranceDecision decision = gateway.requestApproval(POLICY, ESTIMATE).value();
    assertEquals(DecisionStatus.DENIED, decision.status());
    assertEquals("Allergy testing not covered", decision.reason().orElseThrow());
  }

  @Test
  @DisplayName("No response is a failure, never a decision (A1 12.4, risk R04)")
  void noResponse() {
    insurer.willNotRespond("THI-778812");
    Result<InsuranceDecision> result = gateway.requestApproval(POLICY, ESTIMATE);
    assertEquals(ErrorCode.INSURER_NO_RESPONSE, result.error());
  }

  @Test
  @DisplayName("The request names the exact estimate version and its amount")
  void requestNamesTheEstimate() {
    insurer.willApprove("THI-778812", null);
    gateway.requestApproval(POLICY, ESTIMATE);
    PreApprovalRequest sent = insurer.lastRequest().orElseThrow();
    assertEquals("E-0001", sent.estimateReference());
    assertEquals(Money.gbp("1250.00"), sent.amount());
    assertEquals("THI-778812", sent.policyNumber());
  }

  @Test
  @DisplayName("An expired policy is refused before the insurer is contacted")
  void expiredPolicy() {
    InsurancePolicy expired = new InsurancePolicy(new PolicyId("POL-1"), "OLD-1",
        LocalDate.of(2026, 1, 31), POLICY.insurer(), POLICY.holderId());
    Result<InsuranceDecision> result = gateway.requestApproval(expired, ESTIMATE);
    assertEquals(ErrorCode.INVALID_INPUT, result.error());
    assertEquals("policy POL-1 expired on 2026-01-31", result.detail());
    assertTrue(insurer.lastRequest().isEmpty());
  }

  @Test
  @DisplayName("A malformed reply (surcharge on a denial) is refused by the OCL invariant")
  void malformedReply() {
    insurer.willReply("THI-778812", new InsurerResponse(DecisionStatus.DENIED,
        Money.gbp("10.00"), "odd", NOW));
    Result<InsuranceDecision> result = gateway.requestApproval(POLICY, ESTIMATE);
    assertEquals(ErrorCode.RULE_VIOLATED, result.error());
    assertEquals("InsuranceDecision::F_surchargeOnlyOnApproval", result.detail());
  }

  @Test
  @DisplayName("An unknown policy number at the insurer is treated as no decision")
  void unknownPolicyAtInsurer() {
    Result<InsuranceDecision> result = gateway.requestApproval(POLICY, ESTIMATE);
    assertEquals(ErrorCode.INSURER_NO_RESPONSE, result.error());
  }
}
