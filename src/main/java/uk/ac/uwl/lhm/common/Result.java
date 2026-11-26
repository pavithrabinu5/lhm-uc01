package uk.ac.uwl.lhm.common;

import java.util.Objects;
import java.util.function.Function;

/**
 * The A1 {@code Result<T>}: either a value or an error, never both and never an empty value.
 * Business failures (a denied rule, a missing course, an unreachable EDMS) are returned as
 * values rather than thrown, so callers must look at them; exceptions are kept for programming
 * errors.
 *
 * @param <T> the type of the value on success
 */
public final class Result<T> {

  private final T value;
  private final ErrorCode error;
  private final String detail;

  private Result(T value, ErrorCode error, String detail) {
    this.value = value;
    this.error = error;
    this.detail = detail;
  }

  /**
   * Creates a successful result.
   *
   * @param <T> the value type
   * @param value the value, which may not be null
   * @return a success holding the value
   */
  public static <T> Result<T> success(T value) {
    return new Result<>(Objects.requireNonNull(value, "a success needs a value"), null, null);
  }

  /**
   * Creates a failed result.
   *
   * @param <T> the value type the caller expected
   * @param error why the operation failed
   * @param detail a short explanation, such as an identifier or constraint name
   * @return a failure
   */
  public static <T> Result<T> failure(ErrorCode error, String detail) {
    return new Result<>(null, Objects.requireNonNull(error, "error"), Objects.toString(detail, ""));
  }

  /**
   * Turns a broken OCL constraint into a failure whose detail is the constraint name.
   *
   * @param <T> the value type the caller expected
   * @param violation the broken constraint
   * @return a RULE_VIOLATED failure
   */
  public static <T> Result<T> failure(ContractViolation violation) {
    return failure(ErrorCode.RULE_VIOLATED, violation.constraintId());
  }

  /**
   * Tells whether the operation succeeded.
   *
   * @return true for a success
   */
  public boolean isSuccess() {
    return error == null;
  }

  /**
   * Tells whether the operation failed.
   *
   * @return true for a failure
   */
  public boolean isFailure() {
    return error != null;
  }

  /**
   * Returns the value of a success.
   *
   * @return the value
   * @throws IllegalStateException if this is a failure
   */
  public T value() {
    if (isFailure()) {
      throw new IllegalStateException("no value: " + error + " " + detail);
    }
    return value;
  }

  /**
   * Returns the error code of a failure.
   *
   * @return the error code
   * @throws IllegalStateException if this is a success
   */
  public ErrorCode error() {
    if (isSuccess()) {
      throw new IllegalStateException("a success has no error");
    }
    return error;
  }

  /**
   * Returns the failure detail, or an empty string for a success.
   *
   * @return the detail text
   */
  public String detail() {
    return isSuccess() ? "" : detail;
  }

  /**
   * Transforms the value of a success; a failure is passed on unchanged.
   *
   * @param <R> the new value type
   * @param mapper the transformation
   * @return the transformed result
   */
  public <R> Result<R> map(Function<? super T, ? extends R> mapper) {
    return isSuccess() ? success(mapper.apply(value)) : failure(error, detail);
  }

  @Override
  public String toString() {
    return isSuccess() ? "Success[" + value + "]" : "Failure[" + error + ": " + detail + "]";
  }
}
