package uk.ac.uwl.lhm.domain;

import java.time.Instant;

/** Red-phase stub. */
public final class EstimateAgreement {
  public EstimateAgreement(AgreementId id, Instant at, CostEstimate estimate, Patient agreedBy, Practitioner recordedBy, FundingSource funding) {
  }

  static boolean insuredNeedsApproval(FundingSource f, InsuranceDecision d) {
    throw new UnsupportedOperationException("not implemented");
  }

  static boolean agreedByCoursePatient(EstimateAgreement a, Patient p) {
    throw new UnsupportedOperationException("not implemented");
  }

  public FundingSource funding() {
    throw new UnsupportedOperationException("not implemented");
  }
}
