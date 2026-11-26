package uk.ac.uwl.lhm.history;

import java.time.Clock;
import uk.ac.uwl.lhm.clinicaldata.HistoryStore;
import uk.ac.uwl.lhm.common.IdSource;
import uk.ac.uwl.lhm.common.Result;
import uk.ac.uwl.lhm.domain.HistorySnapshot;
import uk.ac.uwl.lhm.domain.PatientId;
import uk.ac.uwl.lhm.edms.PatientDocumentSource;

/** Red-phase stub. */
public final class HistoryService implements HistoryOperations {
  public static final String NO_HISTORY_STATEMENT = "stub";

  public HistoryService(HistoryStore store, PatientDocumentSource documents, PatientHistoryReport report, Clock clock, IdSource ids) {
  }

  @Override
  public Result<HistorySnapshot> printPatientHistory(PatientId patientId) {
    throw new UnsupportedOperationException("not implemented");
  }
}
