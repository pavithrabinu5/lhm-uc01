package uk.ac.uwl.lhm.domain;

/**
 * Identifier of a patient (A1 class diagram type {@code PatientId}).
 *
 * @param value the identifier text, never blank
 */
public record PatientId(String value) {

  /** Rejects a missing or blank identifier. */
  public PatientId {
    Identifiers.requireText(value, "PatientId");
  }

  @Override
  public String toString() {
    return value;
  }
}
