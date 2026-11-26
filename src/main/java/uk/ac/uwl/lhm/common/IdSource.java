package uk.ac.uwl.lhm.common;

/** Generates new identifiers, so that tests and the demonstration get predictable values. */
@FunctionalInterface
public interface IdSource {

  /**
   * Returns the next identifier for a kind of object.
   *
   * @param prefix the kind, for example "C" for courses
   * @return a new identifier such as "C-0001"
   */
  String next(String prefix);
}
