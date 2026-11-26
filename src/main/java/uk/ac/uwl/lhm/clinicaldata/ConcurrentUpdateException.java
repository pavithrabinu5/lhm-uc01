package uk.ac.uwl.lhm.clinicaldata;

/**
 * Thrown when a course is saved against a revision that is no longer current, because another
 * session saved first (OCL {@code InitiationStore::saveCourse pre revisionMatches}, risk R02).
 */
public class ConcurrentUpdateException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  /**
   * Creates the exception.
   *
   * @param message which constraint was broken
   */
  public ConcurrentUpdateException(String message) {
    super(message);
  }
}
