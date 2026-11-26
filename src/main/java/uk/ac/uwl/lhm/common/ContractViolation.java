package uk.ac.uwl.lhm.common;

/** Raised when an OCL constraint is broken (red-phase stub). */
public class ContractViolation extends RuntimeException {
  private static final long serialVersionUID = 1L;

  /** Kind of constraint. */
  public enum Kind { PRE, POST, INVARIANT }

  /**
   * Creates the violation.
   *
   * @param kind kind
   * @param constraintId id
   */
  public ContractViolation(Kind kind, String constraintId) {
    super("not implemented");
  }

  /** Returns the kind. @return kind */
  public Kind kind() {
    throw new UnsupportedOperationException("not implemented");
  }

  /** Returns the id. @return id */
  public String constraintId() {
    throw new UnsupportedOperationException("not implemented");
  }
}
