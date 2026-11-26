package uk.ac.uwl.lhm.common;

/**
 * Design-by-contract helpers that implement OCL statements as run-time checks.
 *
 * <p>{@code require} implements an OCL {@code pre:}, {@code ensure} an OCL {@code post:} and
 * {@code invariant} an OCL {@code inv:}. The checks are always on (unlike Java {@code assert}),
 * because a broken rule in a hospital record should stop the operation, not pass silently.
 */
public final class Contract {

  private Contract() {
  }

  /**
   * Checks a precondition.
   *
   * @param condition the OCL precondition, evaluated
   * @param constraintId the constraint name from the OCL model
   * @throws ContractViolation of kind PRE when the condition is false
   */
  public static void require(boolean condition, String constraintId) {
    check(condition, ContractViolation.Kind.PRE, constraintId);
  }

  /**
   * Checks a postcondition.
   *
   * @param condition the OCL postcondition, evaluated after the change
   * @param constraintId the constraint name from the OCL model
   * @throws ContractViolation of kind POST when the condition is false
   */
  public static void ensure(boolean condition, String constraintId) {
    check(condition, ContractViolation.Kind.POST, constraintId);
  }

  /**
   * Checks an invariant.
   *
   * @param condition the OCL invariant, evaluated on the current state
   * @param constraintId the constraint name from the OCL model
   * @throws ContractViolation of kind INVARIANT when the condition is false
   */
  public static void invariant(boolean condition, String constraintId) {
    check(condition, ContractViolation.Kind.INVARIANT, constraintId);
  }

  private static void check(boolean condition, ContractViolation.Kind kind, String constraintId) {
    if (!condition) {
      throw new ContractViolation(kind, constraintId);
    }
  }
}
