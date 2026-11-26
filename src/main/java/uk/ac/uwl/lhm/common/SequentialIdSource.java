package uk.ac.uwl.lhm.common;

/** Red-phase stub. */
public final class SequentialIdSource implements IdSource {
  @Override
  public String next(String prefix) {
    throw new UnsupportedOperationException("not implemented");
  }

  public void startAfter(String prefix, int last) {
    throw new UnsupportedOperationException("not implemented");
  }
}
