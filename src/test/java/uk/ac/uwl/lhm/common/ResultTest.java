package uk.ac.uwl.lhm.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link Result}, the A1 Result&lt;T&gt;: either a value or an error, never both.
 */
class ResultTest {

  @Test
  @DisplayName("A success carries its value and no error")
  void successCarriesValue() {
    Result<String> result = Result.success("ok");
    assertTrue(result.isSuccess());
    assertFalse(result.isFailure());
    assertEquals("ok", result.value());
  }

  @Test
  @DisplayName("A failure carries an error code and detail, and has no value")
  void failureCarriesError() {
    Result<String> result = Result.failure(ErrorCode.NOT_FOUND, "course C-9");
    assertTrue(result.isFailure());
    assertEquals(ErrorCode.NOT_FOUND, result.error());
    assertEquals("course C-9", result.detail());
    assertThrows(IllegalStateException.class, result::value);
  }

  @Test
  @DisplayName("A success has no error code to read")
  void successHasNoError() {
    assertThrows(IllegalStateException.class, () -> Result.success(1).error());
  }

  @Test
  @DisplayName("A success may not be empty: null is rejected")
  void successRejectsNull() {
    assertThrows(NullPointerException.class, () -> Result.success(null));
  }

  @Test
  @DisplayName("A failure needs an error code")
  void failureNeedsCode() {
    assertThrows(NullPointerException.class, () -> Result.failure(null, "x"));
  }

  @Test
  @DisplayName("map transforms a success and passes a failure through unchanged")
  void mapKeepsFailures() {
    assertEquals(4, Result.success(2).map(x -> x * 2).value());
    Result<Integer> failed = Result.<Integer>failure(ErrorCode.CONFLICT, "stale").map(x -> x * 2);
    assertEquals(ErrorCode.CONFLICT, failed.error());
    assertEquals("stale", failed.detail());
  }

  @Test
  @DisplayName("A failure built from a contract violation keeps the OCL constraint name")
  void failureFromViolation() {
    ContractViolation violation =
        new ContractViolation(ContractViolation.Kind.PRE,
            "TreatmentCourse::recordReview pre snapshotOfCoursePatient");
    Result<String> result = Result.failure(violation);
    assertEquals(ErrorCode.RULE_VIOLATED, result.error());
    assertEquals("TreatmentCourse::recordReview pre snapshotOfCoursePatient", result.detail());
  }
}
