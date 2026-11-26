package uk.ac.uwl.lhm.clinicaldata;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import uk.ac.uwl.lhm.domain.HistoryEntry;
import uk.ac.uwl.lhm.domain.HistorySnapshot;
import uk.ac.uwl.lhm.domain.PatientId;
import uk.ac.uwl.lhm.domain.SnapshotId;

/** In-memory HistoryStore for the demonstration and the tests. Thread-safe. */
public final class InMemoryHistoryStore implements HistoryStore {

  private final Map<PatientId, List<HistoryEntry>> entries = new HashMap<>();
  private final Map<SnapshotId, HistorySnapshot> snapshots = new HashMap<>();

  /** Creates an empty store. */
  public InMemoryHistoryStore() {
    // nothing to initialise beyond the field defaults
  }

  /**
   * Adds a history entry (used to load seed data).
   *
   * @param patientId the patient
   * @param entry the entry
   */
  public synchronized void addEntry(PatientId patientId, HistoryEntry entry) {
    entries.computeIfAbsent(patientId, p -> new ArrayList<>()).add(entry);
  }

  @Override
  public synchronized List<HistoryEntry> loadEntries(PatientId patientId) {
    List<HistoryEntry> found = new ArrayList<>(entries.getOrDefault(patientId, List.of()));
    found.sort(Comparator.comparing(HistoryEntry::date));
    return List.copyOf(found);
  }

  @Override
  public synchronized void saveSnapshot(HistorySnapshot snapshot) {
    if (snapshots.putIfAbsent(snapshot.id(), snapshot) != null) {
      throw new IllegalStateException("snapshot " + snapshot.id() + " already saved");
    }
  }

  @Override
  public synchronized Optional<HistorySnapshot> loadSnapshot(SnapshotId snapshotId) {
    return Optional.ofNullable(snapshots.get(snapshotId));
  }
}
