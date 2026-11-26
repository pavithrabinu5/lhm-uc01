package uk.ac.uwl.lhm.insurance;

/**
 * Thrown when an insurer does not answer in time. The caller must report a failure, never a
 * decision (A1 12.4).
 */
public class InsurerTimeoutException extends Exception {

  private static final long serialVersionUID = 1L;

  /**
   * Creates the exception.
   *
   * @param message what happened
   */
  public InsurerTimeoutException(String message) {
    super(message);
  }
}
