package uk.ac.uwl.lhm.domain;

import java.time.Instant;
import java.util.Objects;
import uk.ac.uwl.lhm.common.Contract;

/**
 * The patient's agreement to one estimate version, recorded by a practitioner (A1
 * EstimateAgreement). It is an attestation, not a payment. The agreed estimate is held by
 * identifier; the estimate itself holds the agreement.
 */
public final class EstimateAgreement {

  private final AgreementId id;
  private final Instant recordedAt;
  private final EstimateId estimateId;
  private final Patient agreedBy;
  private final Practitioner recordedBy;
  private final FundingSource funding;

  /**
   * Creates an agreement. This is the A1 creation contract
   * {@code EstimateAgreement(estimate, patient, recordedBy, funding)} with the identifier and
   * time added, so that they come from the system's generator and clock.
   *
   * @param id the agreement identifier
   * @param recordedAt when the agreement was recorded
   * @param estimate the estimate agreed to (multiplicity 1)
   * @param agreedBy the patient who agreed (multiplicity 1)
   * @param recordedBy the practitioner who recorded it (multiplicity 1)
   * @param funding self-pay or insured
   */
  public EstimateAgreement(AgreementId id, Instant recordedAt, CostEstimate estimate,
      Patient agreedBy, Practitioner recordedBy, FundingSource funding) {
    this.id = Objects.requireNonNull(id, "id");
    this.recordedAt = Objects.requireNonNull(recordedAt, "recordedAt");
    this.funding = Objects.requireNonNull(funding, "funding");
    Contract.invariant(estimate != null && agreedBy != null && recordedBy != null,
        "EstimateAgreement::M_agreement_parts");
    this.estimateId = estimate.id();
    this.agreedBy = agreedBy;
    this.recordedBy = recordedBy;
  }

  /**
   * OCL {@code inv F_insuredNeedsApproval: self.funding = FundingSource::INSURED implies
   * (self.costEstimate.decision->notEmpty() and
   * self.costEstimate.decision.status = DecisionStatus::APPROVED)}.
   *
   * @param funding the agreement's funding
   * @param decisionOnEstimate the decision on the agreed estimate, or null
   * @return true when the invariant holds
   */
  static boolean insuredNeedsApproval(FundingSource funding, InsuranceDecision decisionOnEstimate) {
    return funding != FundingSource.INSURED
        || (decisionOnEstimate != null && decisionOnEstimate.isApproved());
  }

  /**
   * OCL {@code inv N_agreedByCoursePatient:
   * self.agreedBy = self.costEstimate.treatmentCourse.patient}.
   *
   * @param agreement the agreement
   * @param coursePatient the patient of the course that holds the agreed estimate
   * @return true when the invariant holds
   */
  static boolean agreedByCoursePatient(EstimateAgreement agreement, Patient coursePatient) {
    return agreement.agreedBy.equals(coursePatient);
  }

  /**
   * Returns the identifier.
   *
   * @return the agreement identifier
   */
  public AgreementId id() {
    return id;
  }

  /**
   * Returns when the agreement was recorded.
   *
   * @return the time recorded
   */
  public Instant recordedAt() {
    return recordedAt;
  }

  /**
   * Returns the agreed estimate version.
   *
   * @return the estimate identifier
   */
  public EstimateId estimateId() {
    return estimateId;
  }

  /**
   * Returns the patient who agreed.
   *
   * @return the patient
   */
  public Patient agreedBy() {
    return agreedBy;
  }

  /**
   * Returns the practitioner who recorded the agreement.
   *
   * @return the practitioner
   */
  public Practitioner recordedBy() {
    return recordedBy;
  }

  /**
   * Returns who pays.
   *
   * @return the funding source
   */
  public FundingSource funding() {
    return funding;
  }
}
