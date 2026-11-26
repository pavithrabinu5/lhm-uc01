package uk.ac.uwl.lhm.history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import uk.ac.uwl.lhm.clinicaldata.HistoryStore;
import uk.ac.uwl.lhm.clinicaldata.InMemoryHistoryStore;
import uk.ac.uwl.lhm.clinicaldata.StoreUnavailableException;
import uk.ac.uwl.lhm.common.ErrorCode;
import uk.ac.uwl.lhm.common.Result;
import uk.ac.uwl.lhm.common.SequentialIdSource;
import uk.ac.uwl.lhm.domain.HistoryEntry;
import uk.ac.uwl.lhm.domain.HistorySnapshot;
import uk.ac.uwl.lhm.domain.PatientDocument;
import uk.ac.uwl.lhm.domain.PatientId;
import uk.ac.uwl.lhm.domain.SnapshotId;
import uk.ac.uwl.lhm.domain.TreatmentCategory;
import uk.ac.uwl.lhm.edms.PatientDocumentSource;
import uk.ac.uwl.lhm.print.HistoryPrinter;
import uk.ac.uwl.lhm.print.PrintStatus;
import uk.ac.uwl.lhm.print.PrintSubmission;
import uk.ac.uwl.lhm.print.PrintableHistoryDocument;

/** HistoryService and the Bridge: assemble, print by category and interval, save (A1 6-8). */
class HistoryReportingTest {

  private static final PatientId AMIRA = new PatientId("P-1001");
  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-11-21T10:30:00Z"), ZoneOffset.UTC);

  /** A printer double that records what it was asked to print. */
  static final class RecordingPrinter implements HistoryPrinter {
    final List<PrintableHistoryDocument> printed = new ArrayList<>();
    PrintStatus outcome = PrintStatus.ACCEPTED;

    @Override
    public PrintSubmission print(PrintableHistoryDocument document) {
      printed.add(document);
      return new PrintSubmission(outcome, "TEST-1", outcome.name());
    }
  }

  private final InMemoryHistoryStore store = new InMemoryHistoryStore();
  private final RecordingPrinter printer = new RecordingPrinter();

  private HistoryService service(PatientDocumentSource documents, HistoryStore historyStore) {
    return new HistoryService(historyStore, documents,
        new CategoryIntervalHistoryReport(printer), CLOCK, new SequentialIdSource());
  }

  private static PatientDocumentSource documents(PatientDocument... docs) {
    return patient -> Result.success(List.of(docs));
  }

  private void seedEntries() {
    store.addEntry(AMIRA, new HistoryEntry(LocalDate.of(2023, 1, 5),
        TreatmentCategory.OPERATION_OR_VACCINATION, "Influenza vaccination"));
    store.addEntry(AMIRA, new HistoryEntry(LocalDate.of(2021, 3, 2),
        TreatmentCategory.CONSULTATION_OR_CHECKUP, "Asthma review"));
    store.addEntry(AMIRA, new HistoryEntry(LocalDate.of(2021, 9, 14),
        TreatmentCategory.CONSULTATION_OR_CHECKUP, "Asthma follow-up"));
  }

  @Test
  @DisplayName("Success: the history is printed, saved as a snapshot and returned")
  void printsAndSaves() {
    seedEntries();
    PatientDocument letter = new PatientDocument("DOC-77", AMIRA, LocalDate.of(2022, 6, 1),
        TreatmentCategory.CLINICAL_REPORT, "Clinic letter");
    Result<HistorySnapshot> result = service(documents(letter), store).printPatientHistory(AMIRA);
    assertTrue(result.isSuccess());
    HistorySnapshot snapshot = result.value();
    assertEquals(new SnapshotId("S-0001"), snapshot.id());
    assertEquals(3, snapshot.entries().size());
    assertEquals(1, snapshot.documents().size());
    assertTrue(store.loadSnapshot(snapshot.id()).isPresent());
    assertEquals(1, printer.printed.size());
  }

  @Test
  @DisplayName("The printout is grouped by treatment category, then by year, oldest first")
  void groupedByCategoryAndInterval() {
    seedEntries();
    service(documents(), store).printPatientHistory(AMIRA);
    List<String> headings = printer.printed.get(0).sections().stream()
        .map(PrintableHistoryDocument.Section::heading).toList();
    assertEquals(List.of("Operations and vaccinations: 2023", "Consultations and check-ups: 2021"),
        headings);
    assertEquals(List.of("2021-03-02  Asthma review", "2021-09-14  Asthma follow-up"),
        printer.printed.get(0).sections().get(1).lines());
  }

  @Test
  @DisplayName("No history at all: an explicit absence statement is printed and saved (A1 8.1)")
  void absenceStated() {
    Result<HistorySnapshot> result = service(documents(), store).printPatientHistory(AMIRA);
    assertTrue(result.isSuccess());
    assertEquals(HistoryService.NO_HISTORY_STATEMENT, result.value().limitations());
    assertEquals("Limitations", printer.printed.get(0).sections().get(0).heading());
    assertEquals(List.of(HistoryService.NO_HISTORY_STATEMENT),
        printer.printed.get(0).sections().get(0).lines());
  }

  @Test
  @DisplayName("EDMS failure: reported as a failure, nothing printed or saved (A1 7.1)")
  void retrievalFailure() {
    seedEntries();
    Result<HistorySnapshot> result = service(
        patient -> Result.failure(ErrorCode.RETRIEVAL_FAILED, "EDMS unavailable"), store)
        .printPatientHistory(AMIRA);
    assertEquals(ErrorCode.RETRIEVAL_FAILED, result.error());
    assertTrue(printer.printed.isEmpty());
    assertTrue(store.loadSnapshot(new SnapshotId("S-0001")).isEmpty());
  }

  @Test
  @DisplayName("Print rejected or unconfirmed: a failure, and no snapshot is saved (A1 8.2)")
  void printFailure() {
    seedEntries();
    for (PrintStatus outcome : List.of(PrintStatus.REJECTED, PrintStatus.UNCONFIRMED)) {
      printer.outcome = outcome;
      Result<HistorySnapshot> result = service(documents(), store).printPatientHistory(AMIRA);
      assertEquals(ErrorCode.PRINT_FAILED, result.error());
      assertEquals("print " + outcome + ": " + outcome.name(), result.detail());
    }
    assertTrue(store.loadSnapshot(new SnapshotId("S-0001")).isEmpty());
  }

  @Test
  @DisplayName("Save not confirmed: reported as SAVE_UNCONFIRMED, never as success")
  void saveUnconfirmed() {
    HistoryStore failing = new HistoryStore() {
      @Override
      public List<HistoryEntry> loadEntries(PatientId patientId) {
        return List.of();
      }

      @Override
      public void saveSnapshot(HistorySnapshot snapshot) {
        throw new StoreUnavailableException("connection lost");
      }

      @Override
      public java.util.Optional<HistorySnapshot> loadSnapshot(SnapshotId snapshotId) {
        return java.util.Optional.empty();
      }
    };
    Result<HistorySnapshot> result = service(documents(), failing).printPatientHistory(AMIRA);
    assertEquals(ErrorCode.SAVE_UNCONFIRMED, result.error());
  }

  @Test
  @DisplayName("Bridge: a new layout works with any printer without changing either side")
  void bridgeVariesIndependently() {
    seedEntries();
    PatientHistoryReport chronological = new PatientHistoryReport(printer) {
      @Override
      protected PrintableHistoryDocument buildDocument(HistorySnapshot snapshot) {
        return new PrintableHistoryDocument("Chronological history", snapshot.patientId(),
            snapshot.id(), List.of(), "End");
      }
    };
    HistorySnapshot snapshot = service(documents(), store).printPatientHistory(AMIRA).value();
    PrintSubmission submission = chronological.print(snapshot);
    assertTrue(submission.isAccepted());
    assertEquals("Chronological history", printer.printed.get(1).title());
    assertFalse(printer.printed.get(0).title().equals(printer.printed.get(1).title()));
  }
}
