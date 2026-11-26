package uk.ac.uwl.lhm.domain;

/** The insurer's answer for one estimate version (A1 enumeration DecisionStatus). */
public enum DecisionStatus {
  /** Cover approved, possibly with a surcharge. */
  APPROVED,
  /** Cover refused. */
  DENIED
}
