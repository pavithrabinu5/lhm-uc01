package uk.ac.uwl.lhm.common;

import java.util.function.Function;

/**
 * Value or error (red-phase stub).
 *
 * @param <T> value type
 */
public final class Result<T> {
  private Result() {
  }

  /** Stub. @param <T> type @param v value @return result */
  public static <T> Result<T> success(T v) {
    throw new UnsupportedOperationException("not implemented");
  }

  /** Stub. @param <T> type @param c code @param d detail @return result */
  public static <T> Result<T> failure(ErrorCode c, String d) {
    throw new UnsupportedOperationException("not implemented");
  }

  /** Stub. @param <T> type @param v violation @return result */
  public static <T> Result<T> failure(ContractViolation v) {
    throw new UnsupportedOperationException("not implemented");
  }

  /** Stub. @return flag */
  public boolean isSuccess() {
    throw new UnsupportedOperationException("not implemented");
  }

  /** Stub. @return flag */
  public boolean isFailure() {
    throw new UnsupportedOperationException("not implemented");
  }

  /** Stub. @return value */
  public T value() {
    throw new UnsupportedOperationException("not implemented");
  }

  /** Stub. @return code */
  public ErrorCode error() {
    throw new UnsupportedOperationException("not implemented");
  }

  /** Stub. @return detail */
  public String detail() {
    throw new UnsupportedOperationException("not implemented");
  }

  /** Stub. @param <R> type @param f function @return result */
  public <R> Result<R> map(Function<? super T, ? extends R> f) {
    throw new UnsupportedOperationException("not implemented");
  }
}
