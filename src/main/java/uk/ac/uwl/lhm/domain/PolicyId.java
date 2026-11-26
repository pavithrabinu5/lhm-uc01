package uk.ac.uwl.lhm.domain;

/**
 * Identifier of a policy (A1 class diagram type {@code PolicyId}).
 *
 * @param value the identifier text, never blank
 */
public record PolicyId(String value) {

  /** Rejects a missing or blank identifier. */
  public PolicyId {
    Identifiers.requireText(value, "PolicyId");
  }

  @Override
  public String toString() {
    return value;
  }
}
