package lhm.domain;

/**
 * Identifier of a decision (A1 class diagram type {@code DecisionId}).
 *
 * @param value the identifier text, never blank
 */
public record DecisionId(String value) {

  /**
   * Rejects a missing or blank identifier.
   *
   * @param value the identifier text, never blank
   */
  public DecisionId {
    Identifiers.requireText(value, "DecisionId");
  }

  @Override
  public String toString() {
    return value;
  }
}
