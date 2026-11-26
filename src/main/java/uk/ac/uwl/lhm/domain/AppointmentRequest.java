package uk.ac.uwl.lhm.domain;

import java.time.Instant;
import java.util.Objects;
import uk.ac.uwl.lhm.common.Contract;

/**
 * A record that a new patient asked for treatment. It is a moment of contact, not a booked
 * appointment (A1 2.1). Association A1 "identifies": each request has exactly one patient.
 */
public final class AppointmentRequest {

  private final RequestId id;
  private final Instant receivedAt;
  private final RequestChannel channel;
  private final Patient patient;

  /**
   * Creates a request.
   *
   * @param id the request identifier
   * @param receivedAt when the request was received
   * @param channel online or walk-in
   * @param patient the patient the request is for (multiplicity 1)
   */
  public AppointmentRequest(RequestId id, Instant receivedAt, RequestChannel channel,
      Patient patient) {
    this.id = Objects.requireNonNull(id, "id");
    this.receivedAt = Objects.requireNonNull(receivedAt, "receivedAt");
    this.channel = Objects.requireNonNull(channel, "channel");
    Contract.invariant(patient != null, "AppointmentRequest::M_request_patient");
    this.patient = patient;
  }

  /**
   * Returns the identifier.
   *
   * @return the request identifier
   */
  public RequestId id() {
    return id;
  }

  /**
   * Returns when the request arrived.
   *
   * @return the time received
   */
  public Instant receivedAt() {
    return receivedAt;
  }

  /**
   * Returns how the request arrived.
   *
   * @return the channel
   */
  public RequestChannel channel() {
    return channel;
  }

  /**
   * Returns the patient the request is for.
   *
   * @return the patient
   */
  public Patient patient() {
    return patient;
  }
}
