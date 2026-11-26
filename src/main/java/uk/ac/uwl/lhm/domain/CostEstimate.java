package uk.ac.uwl.lhm.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import uk.ac.uwl.lhm.common.Contract;

/**
 * One version of the cost estimate for a course (A1 CostEstimate). A revision is a new object,
 * so an earlier figure is never overwritten. The insurer decision and the patient's agreement
 * are attached at most once each, and only by the owning TreatmentCourse (package-private).
 */
public final class CostEstimate {

  private final EstimateId id;
  private final Instant recordedAt;
  private final String proposedServices;
  private final Money amount;
  private final Practitioner preparedBy;
  private InsuranceDecision decision;
  private EstimateAgreement agreement;

  /**
   * Creates an estimate version and checks its invariants.
   *
   * @param id the estimate identifier
   * @param recordedAt when it was recorded
   * @param proposedServices the services the estimate covers
   * @param amount the estimated cost, above zero
   * @param preparedBy the practitioner who prepared it (multiplicity 1)
   */
  public CostEstimate(EstimateId id, Instant recordedAt, String proposedServices, Money amount,
      Practitioner preparedBy) {
    this.id = Objects.requireNonNull(id, "id");
    this.recordedAt = Objects.requireNonNull(recordedAt, "recordedAt");
    this.proposedServices = Objects.toString(proposedServices, "");
    this.amount = Objects.requireNonNull(amount, "amount");
    Contract.invariant(preparedBy != null, "CostEstimate::M_estimate_parts");
    this.preparedBy = preparedBy;
    Contract.invariant(amount.isPositive(), "CostEstimate::E_positiveAmount");
    Contract.invariant(!this.proposedServices.isBlank(), "CostEstimate::E_servicesStated");
  }

  /**
   * Returns an independent copy, including the attached decision and agreement (which are
   * themselves immutable).
   *
   * @return the copy
   */
  CostEstimate copy() {
    CostEstimate copy = new CostEstimate(id, recordedAt, proposedServices, amount, preparedBy);
    copy.decision = decision;
    copy.agreement = agreement;
    return copy;
  }

  /**
   * Attaches the insurer decision for this version (association "decision", 0..1).
   *
   * @param newDecision the decision
   * @throws IllegalStateException if a decision is already attached
   */
  void attachDecision(InsuranceDecision newDecision) {
    if (decision != null) {
      throw new IllegalStateException("estimate " + id + " already has a decision");
    }
    decision = Objects.requireNonNull(newDecision, "decision");
  }

  /**
   * Attaches the patient's agreement to this version (association "agreement", 0..1).
   *
   * @param newAgreement the agreement
   * @throws IllegalStateException if an agreement is already attached
   */
  void attachAgreement(EstimateAgreement newAgreement) {
    if (agreement != null) {
      throw new IllegalStateException("estimate " + id + " is already agreed");
    }
    agreement = Objects.requireNonNull(newAgreement, "agreement");
  }

  /**
   * Returns the identifier.
   *
   * @return the estimate identifier
   */
  public EstimateId id() {
    return id;
  }

  /**
   * Returns when the estimate was recorded.
   *
   * @return the time recorded
   */
  public Instant recordedAt() {
    return recordedAt;
  }

  /**
   * Returns the proposed services.
   *
   * @return the services text
   */
  public String proposedServices() {
    return proposedServices;
  }

  /**
   * Returns the estimated cost.
   *
   * @return the amount
   */
  public Money amount() {
    return amount;
  }

  /**
   * Returns the practitioner who prepared the estimate.
   *
   * @return the practitioner
   */
  public Practitioner preparedBy() {
    return preparedBy;
  }

  /**
   * Returns the insurer decision for this version, if any.
   *
   * @return the decision
   */
  public Optional<InsuranceDecision> decision() {
    return Optional.ofNullable(decision);
  }

  /**
   * Returns the patient's agreement to this version, if any.
   *
   * @return the agreement
   */
  public Optional<EstimateAgreement> agreement() {
    return Optional.ofNullable(agreement);
  }
}
