package uk.ac.uwl.lhm.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Red-phase stub. */
public final class TreatmentCourse {
  private final Patient patient;

  public TreatmentCourse(CourseId id, Instant begunAt, Patient patient, AppointmentRequest request) {
    this.patient = patient;
  }

  static boolean reviewedSnapshotSamePatient(HistoryReview review, Patient patient) {
    throw new UnsupportedOperationException("not implemented");
  }

  static boolean reviewByContact(HistoryReview review, Practitioner contact) {
    throw new UnsupportedOperationException("not implemented");
  }

  public Patient patient() {
    return patient;
  }

  public int revision() {
    throw new UnsupportedOperationException("not implemented");
  }

  public Optional<Practitioner> contactPractitioner() {
    throw new UnsupportedOperationException("not implemented");
  }

  public Optional<HistoryReview> review() {
    throw new UnsupportedOperationException("not implemented");
  }

  public List<CostEstimate> estimates() {
    throw new UnsupportedOperationException("not implemented");
  }

  public Optional<CostEstimate> currentEstimate() {
    throw new UnsupportedOperationException("not implemented");
  }

  public boolean isInitiationSatisfied() {
    throw new UnsupportedOperationException("not implemented");
  }

  public void allocateContact(Practitioner p) {
    throw new UnsupportedOperationException("not implemented");
  }

  public void recordReview(HistoryReview r) {
    throw new UnsupportedOperationException("not implemented");
  }

  public TreatmentCourse copy() {
    throw new UnsupportedOperationException("not implemented");
  }

  public TreatmentCourse withRevision(int revision) {
    throw new UnsupportedOperationException("not implemented");
  }
}
