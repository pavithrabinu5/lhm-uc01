package uk.ac.uwl.lhm.common;

import java.util.Objects;

/**
 * Thrown when an OCL constraint is broken at run time. The constraint identifier uses the names
 * from the USE model (ocl/LHM_UC01.use), for example
 * {@code "TreatmentCourse::recordReview pre snapshotOfCoursePatient"} or
 * {@code "TreatmentCourse::E_currentSubsetsEstimates"}, so every failure can be traced to the
 * specification.
 */
public class ContractViolation extends RuntimeException {

  private static final long serialVersionUID = 1L;

  /** The three kinds of OCL statement that can fail at run time. */
  public enum Kind {
    /** A precondition: the caller asked for something the operation may not do. */
    PRE,
    /** A postcondition: the operation did not deliver what it promised. */
    POST,
    /** An invariant: an object or set of objects is in a state the model forbids. */
    INVARIANT
  }

  /** Whether a pre, post or invariant was broken. */
  private final Kind kind;
  /** The constraint name from the OCL model. */
  private final String constraintId;

  /**
   * Creates a violation of one named constraint.
   *
   * @param kind whether a pre, post or invariant was broken
   * @param constraintId the constraint name as written in the OCL model
   */
  public ContractViolation(Kind kind, String constraintId) {
    super(Objects.requireNonNull(kind, "kind") + " " + Objects.requireNonNull(constraintId, "id"));
    this.kind = kind;
    this.constraintId = constraintId;
  }

  /**
   * Returns which kind of constraint failed.
   *
   * @return the kind
   */
  public Kind kind() {
    return kind;
  }

  /**
   * Returns the OCL name of the failed constraint.
   *
   * @return the constraint identifier
   */
  public String constraintId() {
    return constraintId;
  }
}
