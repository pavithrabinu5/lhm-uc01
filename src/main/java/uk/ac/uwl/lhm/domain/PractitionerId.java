package uk.ac.uwl.lhm.domain;

/**
 * Identifier of a practitioner (A1 class diagram type {@code PractitionerId}).
 *
 * @param value the identifier text, never blank
 */
public record PractitionerId(String value) {

  /** Rejects a missing or blank identifier. */
  public PractitionerId {
    Identifiers.requireText(value, "PractitionerId");
  }

  @Override
  public String toString() {
    return value;
  }
}
