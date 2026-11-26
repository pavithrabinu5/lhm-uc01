package uk.ac.uwl.lhm.common;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link Contract}, which turns OCL pre, post and inv statements into run-time
 * checks.
 */
class ContractTest {

  @Test
  @DisplayName("A true condition passes for pre, post and invariant checks")
  void trueConditionsPass() {
    assertDoesNotThrow(() -> Contract.require(true, "X::op pre a"));
    assertDoesNotThrow(() -> Contract.ensure(true, "X::op post b"));
    assertDoesNotThrow(() -> Contract.invariant(true, "X::inv c"));
  }

  @Test
  @DisplayName("A false precondition is reported as PRE with the constraint name")
  void falsePrecondition() {
    ContractViolation v =
        assertThrows(ContractViolation.class, () -> Contract.require(false, "X::op pre a"));
    assertEquals(ContractViolation.Kind.PRE, v.kind());
    assertEquals("X::op pre a", v.constraintId());
  }

  @Test
  @DisplayName("A false postcondition is reported as POST")
  void falsePostcondition() {
    ContractViolation v =
        assertThrows(ContractViolation.class, () -> Contract.ensure(false, "X::op post b"));
    assertEquals(ContractViolation.Kind.POST, v.kind());
  }

  @Test
  @DisplayName("A false invariant is reported as INVARIANT")
  void falseInvariant() {
    ContractViolation v =
        assertThrows(ContractViolation.class, () -> Contract.invariant(false, "X::c"));
    assertEquals(ContractViolation.Kind.INVARIANT, v.kind());
    assertEquals("INVARIANT X::c", v.getMessage());
  }
}
