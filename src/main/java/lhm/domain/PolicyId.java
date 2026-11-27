package lhm.domain;

/**
 * Identifier of a policy (A1 class diagram type {@code PolicyId}).
 *
 * @param value the identifier text, never blank
 */
public record PolicyId(String value) {

  /**
   * Rejects a missing or blank identifier.
   *
   * @param value the identifier text, never blank
   */
  public PolicyId {
    Identifiers.requireText(value, "PolicyId");
  }

  @Override
  public String toString() {
    return value;
  }
}
