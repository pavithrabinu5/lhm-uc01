package lhm.domain;

/**
 * Identifier of a request (A1 class diagram type {@code RequestId}).
 *
 * @param value the identifier text, never blank
 */
public record RequestId(String value) {

  /**
   * Rejects a missing or blank identifier.
   *
   * @param value the identifier text, never blank
   */
  public RequestId {
    Identifiers.requireText(value, "RequestId");
  }

  @Override
  public String toString() {
    return value;
  }
}
