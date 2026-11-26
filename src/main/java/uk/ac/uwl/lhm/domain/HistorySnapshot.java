package uk.ac.uwl.lhm.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import uk.ac.uwl.lhm.common.Contract;

/**
 * The evidence assembled for one printout of a patient's history. A snapshot is immutable, so a
 * later change to a source document cannot change what a saved review was based on (A1 2.1).
 * Association "concerns": a snapshot is about exactly one patient, held here by identifier.
 */
public final class HistorySnapshot {

  private final SnapshotId id;
  private final Instant assembledAt;
  private final PatientId patientId;
  private final String limitations;
  private final List<HistoryEntry> entries;
  private final List<PatientDocument> documents;

  /**
   * Creates a snapshot and checks its invariants.
   *
   * @param id the snapshot identifier
   * @param assembledAt when the history was assembled
   * @param patientId the patient the history is about (multiplicity 1)
   * @param limitations known gaps, or an explicit statement that nothing is held
   * @param entries LHM's own history entries
   * @param documents EDMS documents for the patient
   */
  public HistorySnapshot(SnapshotId id, Instant assembledAt, PatientId patientId,
      String limitations, List<HistoryEntry> entries, List<PatientDocument> documents) {
    this.id = Objects.requireNonNull(id, "id");
    this.assembledAt = Objects.requireNonNull(assembledAt, "assembledAt");
    Contract.invariant(patientId != null, "HistorySnapshot::M_snapshot_patient");
    this.patientId = patientId;
    this.limitations = Objects.toString(limitations, "");
    this.entries = List.copyOf(entries);
    this.documents = List.copyOf(documents);
    Contract.invariant(absenceIsStated(this.entries, this.documents, this.limitations),
        "HistorySnapshot::H_absenceIsStated");
  }

  /**
   * OCL {@code context HistorySnapshot inv H_absenceIsStated:
   * (self.entries->isEmpty() and self.documents->isEmpty()) implies self.limitations.size() > 0}.
   *
   * @param entries the history entries
   * @param documents the EDMS documents
   * @param limitations the limitations text
   * @return true when the invariant holds
   */
  static boolean absenceIsStated(List<?> entries, List<?> documents, String limitations) {
    return !(entries.isEmpty() && documents.isEmpty()) || !limitations.isBlank();
  }

  /**
   * Returns the identifier.
   *
   * @return the snapshot identifier
   */
  public SnapshotId id() {
    return id;
  }

  /**
   * Returns when the history was assembled.
   *
   * @return the assembly time
   */
  public Instant assembledAt() {
    return assembledAt;
  }

  /**
   * Returns the patient the snapshot is about.
   *
   * @return the patient identifier
   */
  public PatientId patientId() {
    return patientId;
  }

  /**
   * Returns the stated limitations, which may be empty.
   *
   * @return the limitations text
   */
  public String limitations() {
    return limitations;
  }

  /**
   * Returns LHM's own history entries (read-only).
   *
   * @return the entries
   */
  public List<HistoryEntry> entries() {
    return entries;
  }

  /**
   * Returns the EDMS documents (read-only).
   *
   * @return the documents
   */
  public List<PatientDocument> documents() {
    return documents;
  }

  /**
   * Tells whether no history at all was found.
   *
   * @return true when there are no entries and no documents
   */
  public boolean isEmpty() {
    return entries.isEmpty() && documents.isEmpty();
  }
}
