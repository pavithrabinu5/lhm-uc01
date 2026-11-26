package uk.ac.uwl.lhm.domain;

/**
 * Identifier of a insurer (A1 class diagram type {@code InsurerId}).
 *
 * @param value the identifier text, never blank
 */
public record InsurerId(String value) {

  /** Rejects a missing or blank identifier. */
  public InsurerId {
    Identifiers.requireText(value, "InsurerId");
  }

  @Override
  public String toString() {
    return value;
  }
}
