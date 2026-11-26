package uk.ac.uwl.lhm.edms;

import java.util.List;
import uk.ac.uwl.lhm.common.Result;
import uk.ac.uwl.lhm.domain.PatientDocument;
import uk.ac.uwl.lhm.domain.PatientId;

/** Red-phase stub. */
public final class EDMSDocumentSource implements PatientDocumentSource {
  public EDMSDocumentSource(EdmsClient c) {
  }

  @Override
  public Result<List<PatientDocument>> fetchDocuments(PatientId patientId) {
    throw new UnsupportedOperationException("not implemented");
  }
}
