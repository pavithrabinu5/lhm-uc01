package uk.ac.uwl.lhm.domain;

/** Who pays for the agreed estimate (A1 enumeration FundingSource). */
public enum FundingSource {
  /** The patient pays. */
  SELF_PAY,
  /** An insurer pays under an approved decision for that estimate. */
  INSURED
}
