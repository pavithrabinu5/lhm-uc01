package uk.ac.uwl.lhm.domain;

import java.time.LocalDate;

/**
 * Patient details (red-phase stub).
 *
 * @param familyName family name
 * @param givenName given name
 * @param dateOfBirth date of birth
 * @param contact contact
 */
public record PatientDetails(String familyName, String givenName, LocalDate dateOfBirth,
    String contact) {
  /** Stub. @return flag */
  public boolean isComplete() {
    throw new UnsupportedOperationException("not implemented");
  }

  /** Stub. @param o other @return flag */
  public boolean sameIdentityAs(PatientDetails o) {
    throw new UnsupportedOperationException("not implemented");
  }
}
