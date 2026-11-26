package uk.ac.uwl.lhm.domain;

/** Red-phase stub. */
public final class Patient {
  private final PatientId id;
  private final PatientDetails details;

  public Patient(PatientId id, PatientDetails details) {
    this.id = id;
    this.details = details;
  }

  public PatientId id() {
    return id;
  }

  public PatientDetails details() {
    return details;
  }
}
