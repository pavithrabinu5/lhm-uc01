package uk.ac.uwl.lhm.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Tests the patient details value used by requestInitialTreatment (OCL pre detailsComplete,
 * BR-03).
 */
class PatientDetailsTest {

  private static final LocalDate DOB = LocalDate.of(1988, 4, 12);

  @Test
  @DisplayName("Complete details: names, date of birth and contact all present")
  void completeDetails() {
    assertTrue(new PatientDetails("Hassan", "Amira", DOB, "amira@example.com").isComplete());
  }

  @ParameterizedTest(name = "family=''{0}'' given=''{1}'' contact=''{2}''")
  @CsvSource({"'', Amira, a@x.com", "Hassan, '', a@x.com", "Hassan, Amira, ''",
      "'  ', Amira, a@x.com"})
  @DisplayName("Any blank field makes the details incomplete")
  void incompleteDetails(String family, String given, String contact) {
    assertFalse(new PatientDetails(family, given, DOB, contact).isComplete());
  }

  @Test
  @DisplayName("Missing date of birth makes the details incomplete")
  void missingDateOfBirth() {
    assertFalse(new PatientDetails("Hassan", "Amira", null, "a@x.com").isComplete());
  }

  @Test
  @DisplayName("Same identity: names match ignoring case and spaces, and the birth date is equal")
  void sameIdentity() {
    PatientDetails a = new PatientDetails("Hassan", "Amira", DOB, "a@x.com");
    PatientDetails b = new PatientDetails(" hassan ", "AMIRA", DOB, "other@x.com");
    assertTrue(a.sameIdentityAs(b));
  }

  @Test
  @DisplayName("A different birth date or name is a different identity")
  void differentIdentity() {
    PatientDetails a = new PatientDetails("Hassan", "Amira", DOB, "a@x.com");
    PatientDetails laterBirth = new PatientDetails("Hassan", "Amira", DOB.plusDays(1), "a@x.com");
    assertFalse(a.sameIdentityAs(laterBirth));
    assertFalse(a.sameIdentityAs(new PatientDetails("Hassan", "Amina", DOB, "a@x.com")));
  }

  @Test
  @DisplayName("Incomplete details never match anyone")
  void incompleteNeverMatches() {
    PatientDetails blank = new PatientDetails("", "", null, "");
    assertFalse(blank.sameIdentityAs(blank));
  }

  @Test
  @DisplayName("Null fields are stored as empty text rather than null")
  void nullTextBecomesEmpty() {
    PatientDetails details = new PatientDetails("a", "b", DOB, "c");
    assertThrows(NullPointerException.class, () -> details.sameIdentityAs(null));
    assertFalse(new PatientDetails(null, null, DOB, null).isComplete());
  }
}
