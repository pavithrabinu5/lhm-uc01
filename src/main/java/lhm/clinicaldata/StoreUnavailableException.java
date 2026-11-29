package lhm.clinicaldata;

/**
 * Thrown when a store cannot be reached, for example after a lost connection. After a write,
 * callers must treat the outcome as unknown, not as "nothing was written"; after a read, the
 * lookup has failed and must be reported as a failure, not as an empty or missing result.
 */
public class StoreUnavailableException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  /**
   * Creates the exception.
   *
   * @param message what could not be confirmed
   */
  public StoreUnavailableException(String message) {
    super(message);
  }
}
