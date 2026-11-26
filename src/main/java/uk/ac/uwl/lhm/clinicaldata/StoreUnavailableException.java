package uk.ac.uwl.lhm.clinicaldata;

/**
 * Thrown when a store cannot confirm whether a write happened, for example after a lost
 * connection. Callers must treat the outcome as unknown, not as "nothing was written".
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
