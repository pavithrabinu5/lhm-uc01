package uk.ac.uwl.lhm.clinicaldata;

import java.util.List;
import java.util.Optional;
import uk.ac.uwl.lhm.domain.HistoryEntry;
import uk.ac.uwl.lhm.domain.HistorySnapshot;
import uk.ac.uwl.lhm.domain.PatientId;
import uk.ac.uwl.lhm.domain.SnapshotId;

/**
 * Provided interface of the Clinical Data component for history data (A1 HistoryStore). Both
 * Treatment Management and History Reporting require it.
 */
public interface HistoryStore {

  /**
   * Loads LHM's own history entries for a patient, oldest first.
   *
   * @param patientId the patient
   * @return the entries, empty when LHM holds none
   */
  List<HistoryEntry> loadEntries(PatientId patientId);

  /**
   * Saves a snapshot. Snapshots are never overwritten.
   *
   * @param snapshot the snapshot
   * @throws StoreUnavailableException if the write cannot be confirmed
   */
  void saveSnapshot(HistorySnapshot snapshot);

  /**
   * Loads a snapshot. A missing snapshot is reported as missing, never as an empty one.
   *
   * @param snapshotId the snapshot
   * @return the snapshot, or empty if it does not exist
   */
  Optional<HistorySnapshot> loadSnapshot(SnapshotId snapshotId);
}
