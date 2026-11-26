package uk.ac.uwl.lhm.clinicaldata;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import uk.ac.uwl.lhm.domain.HistoryEntry;
import uk.ac.uwl.lhm.domain.HistorySnapshot;
import uk.ac.uwl.lhm.domain.PatientId;
import uk.ac.uwl.lhm.domain.SnapshotId;
import uk.ac.uwl.lhm.domain.TreatmentCategory;

/** The in-memory HistoryStore: entries by patient, snapshots by identifier. */
class InMemoryHistoryStoreTest {

  private static final PatientId AMIRA = new PatientId("P-1001");

  @Test
  @DisplayName("loadEntries returns the patient's entries in date order, and nothing for others")
  void entriesByPatient() {
    InMemoryHistoryStore store = new InMemoryHistoryStore();
    HistoryEntry later = new HistoryEntry(LocalDate.of(2023, 1, 5),
        TreatmentCategory.OPERATION_OR_VACCINATION, "Influenza vaccination");
    HistoryEntry earlier = new HistoryEntry(LocalDate.of(2021, 3, 2),
        TreatmentCategory.CONSULTATION_OR_CHECKUP, "Asthma review");
    store.addEntry(AMIRA, later);
    store.addEntry(AMIRA, earlier);
    assertEquals(List.of(earlier, later), store.loadEntries(AMIRA));
    assertTrue(store.loadEntries(new PatientId("P-2")).isEmpty());
  }

  @Test
  @DisplayName("A saved snapshot loads back; a missing one is reported as missing, not empty")
  void snapshots() {
    InMemoryHistoryStore store = new InMemoryHistoryStore();
    HistorySnapshot snapshot = new HistorySnapshot(new SnapshotId("S-1"),
        Instant.parse("2026-11-21T10:00:00Z"), AMIRA, "No history held", List.of(), List.of());
    store.saveSnapshot(snapshot);
    assertSame(snapshot, store.loadSnapshot(new SnapshotId("S-1")).orElseThrow());
    assertTrue(store.loadSnapshot(new SnapshotId("S-2")).isEmpty());
    assertThrows(IllegalStateException.class, () -> store.saveSnapshot(snapshot));
  }
}
