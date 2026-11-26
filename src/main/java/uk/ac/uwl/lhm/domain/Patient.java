package uk.ac.uwl.lhm.domain;

import java.util.Objects;

/**
 * A person receiving care at LHM (the case study's "client"). Identity is the patient
 * identifier, so two objects with the same identifier are the same patient.
 */
public final class Patient {

  private final PatientId id;
  private final PatientDetails details;

  /**
   * Creates a patient.
   *
   * @param id the patient identifier
   * @param details the identifying and contact details
   */
  public Patient(PatientId id, PatientDetails details) {
    this.id = Objects.requireNonNull(id, "id");
    this.details = Objects.requireNonNull(details, "details");
  }

  /**
   * Returns the identifier.
   *
   * @return the patient identifier
   */
  public PatientId id() {
    return id;
  }

  /**
   * Returns the identifying and contact details.
   *
   * @return the details
   */
  public PatientDetails details() {
    return details;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof Patient && ((Patient) other).id.equals(id);
  }

  @Override
  public int hashCode() {
    return id.hashCode();
  }

  @Override
  public String toString() {
    return id + " " + details.givenName() + " " + details.familyName();
  }
}
