package uk.ac.uwl.lhm.external;

import java.util.List;
import uk.ac.uwl.lhm.domain.PatientId;
import uk.ac.uwl.lhm.edms.EdmsClient;
import uk.ac.uwl.lhm.edms.EdmsRecord;

/** Red-phase stub. */
public final class SimulatedEdms implements EdmsClient {
  public void addRecord(EdmsRecord r) {
    throw new UnsupportedOperationException("not implemented");
  }

  public void injectMisdirectedRecord(PatientId p, EdmsRecord r) {
    throw new UnsupportedOperationException("not implemented");
  }

  public void setAvailable(boolean a) {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public List<EdmsRecord> findByPatientReference(String ref) {
    throw new UnsupportedOperationException("not implemented");
  }
}
