package uk.ac.uwl.lhm.domain;

import java.time.Instant;

/** Red-phase stub. */
public final class AppointmentRequest {
  private final Patient patient;

  public AppointmentRequest(RequestId id, Instant receivedAt, RequestChannel channel, Patient patient) {
    this.patient = patient;
  }

  public Patient patient() {
    return patient;
  }
}
