package uk.ac.uwl.lhm.insurance;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;
import uk.ac.uwl.lhm.common.ContractViolation;
import uk.ac.uwl.lhm.common.ErrorCode;
import uk.ac.uwl.lhm.common.IdSource;
import uk.ac.uwl.lhm.common.Result;
import uk.ac.uwl.lhm.domain.CostEstimate;
import uk.ac.uwl.lhm.domain.DecisionId;
import uk.ac.uwl.lhm.domain.InsuranceDecision;
import uk.ac.uwl.lhm.domain.InsurancePolicy;

/**
 * The Insurance Management component's implementation of {@link InsuranceGateway}. It plays the
 * same adapter role for insurers that EDMS Access plays for documents (A1 5.3): it checks the
 * policy, sends one estimate version, and turns the reply into a checked decision.
 */
public final class InsuranceManagement implements InsuranceGateway {

  private static final ZoneId LONDON = ZoneId.of("Europe/London");

  private final InsurerExchange exchange;
  private final Clock clock;
  private final IdSource ids;

  /**
   * Creates the gateway.
   *
   * @param exchange the exchange with the insurer
   * @param clock the time source used to check policy expiry
   * @param ids the identifier source for decisions
   */
  public InsuranceManagement(InsurerExchange exchange, Clock clock, IdSource ids) {
    this.exchange = Objects.requireNonNull(exchange, "exchange");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.ids = Objects.requireNonNull(ids, "ids");
  }

  @Override
  public Result<InsuranceDecision> requestApproval(InsurancePolicy policy,
      CostEstimate estimate) {
    Objects.requireNonNull(policy, "policy");
    Objects.requireNonNull(estimate, "estimate");
    if (policy.validUntil().isBefore(LocalDate.now(clock.withZone(LONDON)))) {
      return Result.failure(ErrorCode.INVALID_INPUT,
          "policy " + policy.id() + " expired on " + policy.validUntil());
    }
    InsurerResponse response;
    try {
      response = exchange.submitPreApproval(new PreApprovalRequest(policy.policyNumber(),
          estimate.id().value(), estimate.amount(), estimate.proposedServices()));
    } catch (InsurerTimeoutException e) {
      return Result.failure(ErrorCode.INSURER_NO_RESPONSE, e.getMessage());
    }
    try {
      return Result.success(new InsuranceDecision(new DecisionId(ids.next("D")),
          response.outcome(), response.surcharge(), response.reason(), response.decidedAt(),
          policy));
    } catch (ContractViolation v) {
      return Result.failure(v);
    }
  }
}
