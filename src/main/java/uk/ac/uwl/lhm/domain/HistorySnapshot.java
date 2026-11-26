package uk.ac.uwl.lhm.domain;

import java.time.Instant;
import java.util.List;

/** Red-phase stub. */
public final class HistorySnapshot {
  private final PatientId patientId;

  public HistorySnapshot(SnapshotId id, Instant at, PatientId patientId, String limitations, List<HistoryEntry> entries, List<PatientDocument> documents) {
    this.patientId = patientId;
  }

  static boolean absenceIsStated(List<?> entries, List<?> documents, String limitations) {
    throw new UnsupportedOperationException("not implemented");
  }

  public PatientId patientId() {
    return patientId;
  }

  public List<HistoryEntry> entries() {
    throw new UnsupportedOperationException("not implemented");
  }

  public List<PatientDocument> documents() {
    throw new UnsupportedOperationException("not implemented");
  }

  public boolean isEmpty() {
    throw new UnsupportedOperationException("not implemented");
  }
}
