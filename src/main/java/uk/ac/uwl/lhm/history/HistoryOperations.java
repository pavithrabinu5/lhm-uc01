package uk.ac.uwl.lhm.history;

import uk.ac.uwl.lhm.common.Result;
import uk.ac.uwl.lhm.domain.HistorySnapshot;
import uk.ac.uwl.lhm.domain.PatientId;

/** Red-phase stub. */
public interface HistoryOperations {
  Result<HistorySnapshot> printPatientHistory(PatientId patientId);
}
