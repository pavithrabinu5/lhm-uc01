package uk.ac.uwl.lhm.domain;

import java.time.LocalDate;
import java.util.Objects;
import uk.ac.uwl.lhm.common.Contract;

/**
 * A policy held by a patient and provided by an insurer (A1 associations "holds" and
 * "provides", both multiplicity 1 at the policy's ends). The holder is kept by identifier.
 */
public final class InsurancePolicy {

  private final PolicyId id;
  private final String policyNumber;
  private final LocalDate validUntil;
  private final Insurer insurer;
  private final PatientId holderId;

  /**
   * Creates a policy.
   *
   * @param id the policy identifier
   * @param policyNumber the insurer's policy number
   * @param validUntil the last day the policy is valid
   * @param insurer the insurer providing it (multiplicity 1)
   * @param holderId the patient holding it (multiplicity 1)
   */
  public InsurancePolicy(PolicyId id, String policyNumber, LocalDate validUntil, Insurer insurer,
      PatientId holderId) {
    this.id = Objects.requireNonNull(id, "id");
    this.policyNumber = Objects.requireNonNull(policyNumber, "policyNumber");
    this.validUntil = Objects.requireNonNull(validUntil, "validUntil");
    Contract.invariant(insurer != null && holderId != null, "InsurancePolicy::M_policy_parts");
    this.insurer = insurer;
    this.holderId = holderId;
  }

  /**
   * Returns the identifier.
   *
   * @return the policy identifier
   */
  public PolicyId id() {
    return id;
  }

  /**
   * Returns the insurer's policy number.
   *
   * @return the policy number
   */
  public String policyNumber() {
    return policyNumber;
  }

  /**
   * Returns the last day of cover.
   *
   * @return the expiry date
   */
  public LocalDate validUntil() {
    return validUntil;
  }

  /**
   * Returns the insurer.
   *
   * @return the insurer
   */
  public Insurer insurer() {
    return insurer;
  }

  /**
   * Returns the patient who holds the policy.
   *
   * @return the holder's identifier
   */
  public PatientId holderId() {
    return holderId;
  }
}
