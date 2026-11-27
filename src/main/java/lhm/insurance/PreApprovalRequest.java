package lhm.insurance;

import java.util.Objects;
import lhm.domain.Money;

/**
 * What LHM sends to an insurer: the policy and one exact estimate version (A1 message 24).
 *
 * @param policyNumber the insurer's policy number
 * @param estimateReference the estimate version the decision will apply to
 * @param amount the estimated cost
 * @param services the proposed services
 */
public record PreApprovalRequest(String policyNumber, String estimateReference, Money amount,
    String services) {

  /**
   * Requires every component.
   *
   * @param policyNumber the insurer's policy number
   * @param estimateReference the estimate version the decision will apply to
   * @param amount the estimated cost
   * @param services the proposed services
   */
  public PreApprovalRequest {
    Objects.requireNonNull(policyNumber, "policyNumber");
    Objects.requireNonNull(estimateReference, "estimateReference");
    Objects.requireNonNull(amount, "amount");
    Objects.requireNonNull(services, "services");
  }
}
