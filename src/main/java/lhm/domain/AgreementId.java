package lhm.domain;

/**
 * Identifier of a agreement (A1 class diagram type {@code AgreementId}).
 *
 * @param value the identifier text, never blank
 */
public record AgreementId(String value) {

  /**
   * Rejects a missing or blank identifier.
   *
   * @param value the identifier text, never blank
   */
  public AgreementId {
    Identifiers.requireText(value, "AgreementId");
  }

  @Override
  public String toString() {
    return value;
  }
}
