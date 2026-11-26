package uk.ac.uwl.lhm.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;
import java.util.Optional;
import uk.ac.uwl.lhm.common.Contract;

/**
 * The insurer's decision about one estimate version (A1 InsuranceDecision). It is attached to
 * exactly one CostEstimate, so a revised estimate needs a new decision.
 */
public final class InsuranceDecision {

  /** LHM is a London hospital, so policy dates are read in London time. */
  static final ZoneId LONDON = ZoneId.of("Europe/London");

  private final DecisionId id;
  private final DecisionStatus status;
  private final Money surcharge;
  private final String reason;
  private final Instant decidedAt;
  private final InsurancePolicy madeUnder;

  /**
   * Creates a decision and checks its invariants.
   *
   * @param id the decision identifier
   * @param status approved or denied
   * @param surcharge an extra charge on approval, or null (multiplicity 0..1)
   * @param reason the insurer's reason, or null (multiplicity 0..1)
   * @param decidedAt when the insurer decided
   * @param madeUnder the policy the decision was made under (multiplicity 1)
   */
  public InsuranceDecision(DecisionId id, DecisionStatus status, Money surcharge, String reason,
      Instant decidedAt, InsurancePolicy madeUnder) {
    this.id = Objects.requireNonNull(id, "id");
    this.status = Objects.requireNonNull(status, "status");
    this.decidedAt = Objects.requireNonNull(decidedAt, "decidedAt");
    Contract.invariant(madeUnder != null, "InsuranceDecision::M_decision_parts");
    this.surcharge = surcharge;
    this.reason = reason;
    this.madeUnder = madeUnder;
    Contract.invariant(surchargeOnlyOnApproval(status, surcharge),
        "InsuranceDecision::F_surchargeOnlyOnApproval");
    Contract.invariant(policyValidWhenDecided(madeUnder.validUntil(), decidedAt),
        "InsuranceDecision::F_policyValidWhenDecided");
  }

  /**
   * OCL {@code inv F_surchargeOnlyOnApproval: not self.surcharge.oclIsUndefined() implies
   * (self.status = DecisionStatus::APPROVED and self.surcharge > 0)}.
   *
   * @param status the decision status
   * @param surcharge the surcharge, or null
   * @return true when the invariant holds
   */
  static boolean surchargeOnlyOnApproval(DecisionStatus status, Money surcharge) {
    return surcharge == null || (status == DecisionStatus.APPROVED && surcharge.isPositive());
  }

  /**
   * OCL {@code inv F_policyValidWhenDecided: self.madeUnder.validUntil >= self.decidedAt}, with
   * the decision time converted to a London calendar date.
   *
   * @param validUntil the policy's last valid day
   * @param decidedAt when the decision was made
   * @return true when the policy was valid on the decision day
   */
  static boolean policyValidWhenDecided(LocalDate validUntil, Instant decidedAt) {
    return !validUntil.isBefore(LocalDate.ofInstant(decidedAt, LONDON));
  }

  /**
   * OCL {@code inv N_policyHeldByCoursePatient:
   * self.madeUnder.patient = self.costEstimate.treatmentCourse.patient}. The course is the
   * aggregate that knows the decision, so it supplies its patient.
   *
   * @param decision the decision
   * @param coursePatient the patient of the course the decision belongs to
   * @return true when the invariant holds
   */
  static boolean policyHeldByCoursePatient(InsuranceDecision decision, Patient coursePatient) {
    return decision.madeUnder.holderId().equals(coursePatient.id());
  }

  /**
   * Tells whether cover was approved.
   *
   * @return true for APPROVED
   */
  public boolean isApproved() {
    return status == DecisionStatus.APPROVED;
  }

  /**
   * Returns the identifier.
   *
   * @return the decision identifier
   */
  public DecisionId id() {
    return id;
  }

  /**
   * Returns the decision status.
   *
   * @return approved or denied
   */
  public DecisionStatus status() {
    return status;
  }

  /**
   * Returns the surcharge on an approval, if any.
   *
   * @return the surcharge
   */
  public Optional<Money> surcharge() {
    return Optional.ofNullable(surcharge);
  }

  /**
   * Returns the insurer's reason, if given.
   *
   * @return the reason
   */
  public Optional<String> reason() {
    return Optional.ofNullable(reason);
  }

  /**
   * Returns when the decision was made.
   *
   * @return the decision time
   */
  public Instant decidedAt() {
    return decidedAt;
  }

  /**
   * Returns the policy the decision was made under.
   *
   * @return the policy
   */
  public InsurancePolicy madeUnder() {
    return madeUnder;
  }
}
