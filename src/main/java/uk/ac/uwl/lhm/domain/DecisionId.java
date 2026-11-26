package uk.ac.uwl.lhm.domain;

/**
 * Identifier of a decision (A1 class diagram type {@code DecisionId}).
 *
 * @param value the identifier text, never blank
 */
public record DecisionId(String value) {

  /** Rejects a missing or blank identifier. */
  public DecisionId {
    Identifiers.requireText(value, "DecisionId");
  }

  @Override
  public String toString() {
    return value;
  }
}
