package uk.ac.uwl.lhm.clinicaldata;

import java.util.List;
import java.util.Optional;
import uk.ac.uwl.lhm.domain.HistoryEntry;
import uk.ac.uwl.lhm.domain.HistorySnapshot;
import uk.ac.uwl.lhm.domain.PatientId;
import uk.ac.uwl.lhm.domain.SnapshotId;

/** Red-phase stub. */
public final class InMemoryHistoryStore implements HistoryStore {
  public void addEntry(PatientId p, HistoryEntry e) {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public List<HistoryEntry> loadEntries(PatientId patientId) {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public void saveSnapshot(HistorySnapshot snapshot) {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public Optional<HistorySnapshot> loadSnapshot(SnapshotId id) {
    throw new UnsupportedOperationException("not implemented");
  }
}
