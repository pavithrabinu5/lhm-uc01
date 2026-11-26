package uk.ac.uwl.lhm.edms;

import java.util.List;
import uk.ac.uwl.lhm.common.Result;
import uk.ac.uwl.lhm.domain.PatientDocument;
import uk.ac.uwl.lhm.domain.PatientId;

/** Red-phase stub. */
public interface PatientDocumentSource {
  Result<List<PatientDocument>> fetchDocuments(PatientId patientId);
}
