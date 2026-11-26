package uk.ac.uwl.lhm.common;

/** Runtime checks for OCL statements (red-phase stub). */
public final class Contract {
  private Contract() {
  }

  /** Stub. @param c condition @param id constraint */
  public static void require(boolean c, String id) {
    throw new UnsupportedOperationException("not implemented");
  }

  /** Stub. @param c condition @param id constraint */
  public static void ensure(boolean c, String id) {
    throw new UnsupportedOperationException("not implemented");
  }

  /** Stub. @param c condition @param id constraint */
  public static void invariant(boolean c, String id) {
    throw new UnsupportedOperationException("not implemented");
  }
}
