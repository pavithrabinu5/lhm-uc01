package uk.ac.uwl.lhm.clinicaldata;

import java.util.List;
import java.util.Optional;
import uk.ac.uwl.lhm.domain.HistoryEntry;
import uk.ac.uwl.lhm.domain.HistorySnapshot;
import uk.ac.uwl.lhm.domain.PatientId;
import uk.ac.uwl.lhm.domain.SnapshotId;

/** Red-phase stub. */
public interface HistoryStore {
  List<HistoryEntry> loadEntries(PatientId patientId);

  void saveSnapshot(HistorySnapshot snapshot);

  Optional<HistorySnapshot> loadSnapshot(SnapshotId id);
}
