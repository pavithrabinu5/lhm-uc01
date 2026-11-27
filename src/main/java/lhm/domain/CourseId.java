package lhm.domain;

/**
 * Identifier of a course (A1 class diagram type {@code CourseId}).
 *
 * @param value the identifier text, never blank
 */
public record CourseId(String value) {

  /**
   * Rejects a missing or blank identifier.
   *
   * @param value the identifier text, never blank
   */
  public CourseId {
    Identifiers.requireText(value, "CourseId");
  }

  @Override
  public String toString() {
    return value;
  }
}
