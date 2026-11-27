package lhm.domain;

/**
 * Identifier of a estimate (A1 class diagram type {@code EstimateId}).
 *
 * @param value the identifier text, never blank
 */
public record EstimateId(String value) {

  /**
   * Rejects a missing or blank identifier.
   *
   * @param value the identifier text, never blank
   */
  public EstimateId {
    Identifiers.requireText(value, "EstimateId");
  }

  @Override
  public String toString() {
    return value;
  }
}
