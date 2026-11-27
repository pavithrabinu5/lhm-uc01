package lhm.domain;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;

/**
 * Identifying and contact details given with a new-patient request (A1 type
 * {@code PatientDetails}). Missing text is stored as an empty string, so an incomplete request
 * can be reported as invalid input (A1 flow 2.1) instead of failing with a null reference.
 *
 * @param familyName the family name
 * @param givenName the given name
 * @param dateOfBirth the date of birth, or null when not given
 * @param contact an e-mail address or telephone number
 */
public record PatientDetails(String familyName, String givenName, LocalDate dateOfBirth,
    String contact) {

  /**
   * Replaces missing text with empty strings.
   *
   * @param familyName the family name
   * @param givenName the given name
   * @param dateOfBirth the date of birth, or null when not given
   * @param contact an e-mail address or telephone number
   */
  public PatientDetails {
    familyName = Objects.toString(familyName, "");
    givenName = Objects.toString(givenName, "");
    contact = Objects.toString(contact, "");
  }

  /**
   * OCL {@code requestInitialTreatment pre detailsComplete}: both names, the date of birth and a
   * contact are present.
   *
   * @return true when every required field has a value
   */
  public boolean isComplete() {
    return !familyName.isBlank() && !givenName.isBlank() && dateOfBirth != null
        && !contact.isBlank();
  }

  /**
   * Tells whether these details may describe the same person as another set (BR-03). Names are
   * compared ignoring case and surrounding spaces, together with the date of birth. Incomplete
   * details never match, so a half-filled form cannot be taken for an existing patient.
   *
   * @param other the details to compare with
   * @return true when both are complete and the names and birth date agree
   */
  public boolean sameIdentityAs(PatientDetails other) {
    Objects.requireNonNull(other, "other");
    return isComplete() && other.isComplete()
        && normal(familyName).equals(normal(other.familyName))
        && normal(givenName).equals(normal(other.givenName))
        && dateOfBirth.equals(other.dateOfBirth);
  }

  private static String normal(String text) {
    return text.strip().toLowerCase(Locale.ROOT);
  }
}
