package lhm.history;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import lhm.clinicaldata.HistoryStore;
import lhm.clinicaldata.StoreUnavailableException;
import lhm.common.Contract;
import lhm.common.ErrorCode;
import lhm.common.IdSource;
import lhm.common.Result;
import lhm.domain.HistoryEntry;
import lhm.domain.HistorySnapshot;
import lhm.domain.PatientDocument;
import lhm.domain.PatientId;
import lhm.domain.SnapshotId;
import lhm.edms.PatientDocumentSource;
import lhm.print.PrintSubmission;

/**
 * The Client of the Bridge and the History Reporting service (A1 HistoryService). It reads
 * LHM's own history, fetches EDMS documents, freezes them in a snapshot, prints it through the
 * report and then saves it.
 *
 * <p>The snapshot is printed before it is saved, so a failed print leaves nothing behind (OCL
 * {@code printPatientHistory post failureSavesNoSnapshot}). This deliberately reverses A1, which
 * saves the snapshot first and then prints it (A1 2.4 and 3.2); the change is deviation D1 in
 * the design-to-code log.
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
    List<HistoryEntry> entries;
    try {
      entries = store.loadEntries(patientId);
    } catch (StoreUnavailableException e) {
      // a history that cannot be read is a failure, never "no history" (A1 3.1)
      return Result.failure(ErrorCode.RETRIEVAL_FAILED, e.getMessage());
    }
    Result<List<PatientDocument>> fetched = documents.fetchDocuments(patientId);
    if (fetched.isFailure()) {
      return Result.failure(fetched.error(), fetched.detail());
    }
    String limitations = entries.isEmpty() && fetched.value().isEmpty()
        ? NO_HISTORY_STATEMENT : undatedStatement(fetched.value());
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

  /**
   * Names every EDMS document that has no date, so the gap is stated rather than hidden
   * (A1 step 8 and flow 8.1).
   *
   * @param documents the documents fetched from the EDMS
   * @return one sentence per undated document, or an empty string if all are dated
   */
  static String undatedStatement(List<PatientDocument> documents) {
    return documents.stream().filter(d -> d.date() == null)
        .map(d -> "EDMS document " + d.documentId()
            + " has no date; it is printed under \"date not recorded\".")
        .collect(Collectors.joining(" "));
  }
}
