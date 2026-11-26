package uk.ac.uwl.lhm.edms;

import java.util.List;
import uk.ac.uwl.lhm.common.Result;
import uk.ac.uwl.lhm.domain.PatientDocument;
import uk.ac.uwl.lhm.domain.PatientId;

/**
 * Provided interface of the EDMS Access component (A1 PatientDocumentSource). It returns the
 * patient's documents or a genuine error; an empty list means "no documents", never "failed".
 */
public interface PatientDocumentSource {

  /**
   * Fetches a patient's documents.
   *
   * @param patientId the patient
   * @return the documents, or a RETRIEVAL_FAILED failure
   */
  Result<List<PatientDocument>> fetchDocuments(PatientId patientId);
}
