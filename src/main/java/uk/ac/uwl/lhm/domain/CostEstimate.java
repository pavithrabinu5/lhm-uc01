package uk.ac.uwl.lhm.domain;

import java.time.Instant;
import java.util.Optional;

/** Red-phase stub. */
public final class CostEstimate {
  public CostEstimate(EstimateId id, Instant at, String services, Money amount, Practitioner by) {
  }

  public EstimateId id() {
    throw new UnsupportedOperationException("not implemented");
  }

  public Money amount() {
    throw new UnsupportedOperationException("not implemented");
  }

  public Optional<InsuranceDecision> decision() {
    throw new UnsupportedOperationException("not implemented");
  }

  public Optional<EstimateAgreement> agreement() {
    return Optional.empty();
  }

  void attachDecision(InsuranceDecision d) {
    throw new UnsupportedOperationException("not implemented");
  }

  void attachAgreement(EstimateAgreement a) {
    throw new UnsupportedOperationException("not implemented");
  }
}
