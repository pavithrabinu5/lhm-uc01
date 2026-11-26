package uk.ac.uwl.lhm.history;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import uk.ac.uwl.lhm.clinicaldata.HistoryStore;
import uk.ac.uwl.lhm.clinicaldata.StoreUnavailableException;
import uk.ac.uwl.lhm.common.Contract;
import uk.ac.uwl.lhm.common.ErrorCode;
import uk.ac.uwl.lhm.common.IdSource;
import uk.ac.uwl.lhm.common.Result;
import uk.ac.uwl.lhm.domain.HistoryEntry;
import uk.ac.uwl.lhm.domain.HistorySnapshot;
import uk.ac.uwl.lhm.domain.PatientDocument;
import uk.ac.uwl.lhm.domain.PatientId;
import uk.ac.uwl.lhm.domain.SnapshotId;
import uk.ac.uwl.lhm.edms.PatientDocumentSource;
import uk.ac.uwl.lhm.print.PrintSubmission;

/**
 * The Client of the Bridge and the History Reporting service (A1 HistoryService). It reads
 * LHM's own history, fetches EDMS documents, freezes them in a snapshot, prints it through the
 * report and then saves it.
 *
 * <p>The snapshot is printed before it is saved, so a failed print leaves nothing behind (OCL
 * {@code printPatientHistory post failureSavesNoSnapshot}). A1 described the step as "assemble,
 * save and print" without fixing the order; this order is recorded in the design-to-code log.
 */
public final class HistoryService implements HistoryOperations {

  /** The explicit statement printed when no history exists (A1 8.1). */
  public static final String NO_HISTORY_STATEMENT =
      "No previous history is held for this patient by LHM or the EDMS.";

  private final HistoryStore store;
  private final PatientDocumentSource documents;
  private final PatientHistoryReport report;
  private final Clock clock;
  private final IdSource ids;

  /**
   * Creates the service.
   *
   * @param store LHM's history store (A1 role {@code -store})
   * @param documents the EDMS document source (A1 role {@code -documents})
   * @param report the report used for printing (A1 role {@code -report})
   * @param clock the time source for the snapshot
   * @param ids the identifier source
   */
  public HistoryService(HistoryStore store, PatientDocumentSource documents,
      PatientHistoryReport report, Clock clock, IdSource ids) {
    this.store = Objects.requireNonNull(store, "store");
    this.documents = Objects.requireNonNull(documents, "documents");
    this.report = Objects.requireNonNull(report, "report");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.ids = Objects.requireNonNull(ids, "ids");
  }

  @Override
  public Result<HistorySnapshot> printPatientHistory(PatientId patientId) {
    Objects.requireNonNull(patientId, "patientId");
    List<HistoryEntry> entries = store.loadEntries(patientId);
    Result<List<PatientDocument>> fetched = documents.fetchDocuments(patientId);
    if (fetched.isFailure()) {
      return Result.failure(fetched.error(), fetched.detail());
    }
    String limitations = entries.isEmpty() && fetched.value().isEmpty()
        ? NO_HISTORY_STATEMENT : "";
    HistorySnapshot snapshot = new HistorySnapshot(new SnapshotId(ids.next("S")),
        clock.instant(), patientId, limitations, entries, fetched.value());

    PrintSubmission submission = report.print(snapshot);
    if (!submission.isAccepted()) {
      Contract.ensure(store.loadSnapshot(snapshot.id()).isEmpty(),
          "LHMPracticeManagementSystem::printPatientHistory post failureSavesNoSnapshot");
      return Result.failure(ErrorCode.PRINT_FAILED,
          "print " + submission.status() + ": " + submission.message());
    }
    try {
      store.saveSnapshot(snapshot);
    } catch (StoreUnavailableException e) {
      return Result.failure(ErrorCode.SAVE_UNCONFIRMED, "snapshot " + snapshot.id() + ": "
          + e.getMessage());
    }
    return Result.success(snapshot);
  }
}
