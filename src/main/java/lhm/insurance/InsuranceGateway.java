package lhm.insurance;

import lhm.common.Result;
import lhm.domain.CostEstimate;
import lhm.domain.InsuranceDecision;
import lhm.domain.InsurancePolicy;

/**
 * Provided interface of the Insurance Management component (A1 InsuranceGateway). It returns
 * the insurer's decision about one estimate version, or an error. It never invents a decision.
 */
public interface InsuranceGateway {

  /**
   * Asks the insurer to approve or deny cover for an estimate.
   *
   * @param policy the patient's policy
   * @param estimate the exact estimate version
   * @return an APPROVED or DENIED decision, or INSURER_NO_RESPONSE, INVALID_INPUT or
   *     RULE_VIOLATED
   */
  Result<InsuranceDecision> requestApproval(InsurancePolicy policy, CostEstimate estimate);
}
