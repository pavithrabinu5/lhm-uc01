package uk.ac.uwl.lhm.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

/** Red-phase stub. */
public final class InsuranceDecision {
  public InsuranceDecision(DecisionId id, DecisionStatus status, Money surcharge, String reason, Instant at, InsurancePolicy policy) {
  }

  static boolean surchargeOnlyOnApproval(DecisionStatus s, Money m) {
    throw new UnsupportedOperationException("not implemented");
  }

  static boolean policyValidWhenDecided(LocalDate validUntil, Instant at) {
    throw new UnsupportedOperationException("not implemented");
  }

  static boolean policyHeldByCoursePatient(InsuranceDecision d, Patient p) {
    throw new UnsupportedOperationException("not implemented");
  }

  public boolean isApproved() {
    throw new UnsupportedOperationException("not implemented");
  }

  public Optional<Money> surcharge() {
    throw new UnsupportedOperationException("not implemented");
  }

  public Optional<String> reason() {
    throw new UnsupportedOperationException("not implemented");
  }
}
