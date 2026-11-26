package uk.ac.uwl.lhm.insurance;

import java.time.Clock;
import uk.ac.uwl.lhm.common.IdSource;
import uk.ac.uwl.lhm.common.Result;
import uk.ac.uwl.lhm.domain.CostEstimate;
import uk.ac.uwl.lhm.domain.InsuranceDecision;
import uk.ac.uwl.lhm.domain.InsurancePolicy;

/** Red-phase stub. */
public final class InsuranceManagement implements InsuranceGateway {
  public InsuranceManagement(InsurerExchange exchange, Clock clock, IdSource ids) {
  }

  @Override
  public Result<InsuranceDecision> requestApproval(InsurancePolicy policy, CostEstimate estimate) {
    throw new UnsupportedOperationException("not implemented");
  }
}
