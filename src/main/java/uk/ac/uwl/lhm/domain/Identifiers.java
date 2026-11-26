package uk.ac.uwl.lhm.domain;

import java.util.Objects;

/** Shared validation for the identifier value types. */
final class Identifiers {

  private Identifiers() {
  }

  /**
   * Checks that an identifier has visible text.
   *
   * @param value the identifier text
   * @param type the identifier type, used in the error message
   */
  static void requireText(String value, String type) {
    Objects.requireNonNull(value, type);
    if (value.isBlank()) {
      throw new IllegalArgumentException(type + " may not be blank");
    }
  }
}
