package uk.ac.uwl.lhm.insurance;

import uk.ac.uwl.lhm.common.Result;
import uk.ac.uwl.lhm.domain.CostEstimate;
import uk.ac.uwl.lhm.domain.InsuranceDecision;
import uk.ac.uwl.lhm.domain.InsurancePolicy;

/** Red-phase stub. */
public interface InsuranceGateway {
  Result<InsuranceDecision> requestApproval(InsurancePolicy policy, CostEstimate estimate);
}
