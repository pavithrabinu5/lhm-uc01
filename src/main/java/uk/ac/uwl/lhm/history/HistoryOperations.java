package uk.ac.uwl.lhm.history;

import uk.ac.uwl.lhm.common.Result;
import uk.ac.uwl.lhm.domain.HistorySnapshot;
import uk.ac.uwl.lhm.domain.PatientId;

/**
 * Provided interface of the History Reporting component (A1 HistoryOperations). It hides
 * retrieval and printing from Treatment Management.
 */
public interface HistoryOperations {

  /**
   * Assembles, prints and saves a patient's history.
   *
   * @param patientId the patient
   * @return the saved snapshot that was printed, or RETRIEVAL_FAILED, PRINT_FAILED or
   *     SAVE_UNCONFIRMED
   */
  Result<HistorySnapshot> printPatientHistory(PatientId patientId);
}
