package uk.ac.uwl.lhm.edms;

/**
 * Thrown by an {@link EdmsClient} when the external EDMS cannot be reached or fails.
 */
public class EdmsUnavailableException extends Exception {

  private static final long serialVersionUID = 1L;

  /**
   * Creates the exception.
   *
   * @param message what went wrong
   */
  public EdmsUnavailableException(String message) {
    super(message);
  }
}
