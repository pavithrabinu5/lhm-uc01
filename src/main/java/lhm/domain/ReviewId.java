package lhm.domain;

/**
 * Identifier of a review (A1 class diagram type {@code ReviewId}).
 *
 * @param value the identifier text, never blank
 */
public record ReviewId(String value) {

  /**
   * Rejects a missing or blank identifier.
   *
   * @param value the identifier text, never blank
   */
  public ReviewId {
    Identifiers.requireText(value, "ReviewId");
  }

  @Override
  public String toString() {
    return value;
  }
}
