package uk.ac.uwl.lhm.staffaccess;

/**
 * Thrown by a {@link StaffAccessPolicy} when the caller lacks authority for an action.
 */
public class AccessDeniedException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  /**
   * Creates the exception.
   *
   * @param message why the action is not allowed
   */
  public AccessDeniedException(String message) {
    super(message);
  }
}
