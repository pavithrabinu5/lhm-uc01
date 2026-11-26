package uk.ac.uwl.lhm.external;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import uk.ac.uwl.lhm.domain.PatientId;
import uk.ac.uwl.lhm.edms.EdmsClient;
import uk.ac.uwl.lhm.edms.EdmsRecord;
import uk.ac.uwl.lhm.edms.EdmsUnavailableException;

/**
 * A stand-in for the external EDMS (A1 component External EDMS), used by the demonstration and
 * the tests. Faults can be switched on to exercise A1 flow 7.1 and risk R01.
 */
public final class SimulatedEdms implements EdmsClient {

  private final Map<String, List<EdmsRecord>> byPatient = new HashMap<>();
  private boolean available = true;

  /** Creates an available EDMS holding no records. */
  public SimulatedEdms() {
    // nothing to initialise beyond the field defaults
  }

  /**
   * Stores a document record under its own patient reference.
   *
   * @param record the record
   */
  public synchronized void addRecord(EdmsRecord record) {
    byPatient.computeIfAbsent(record.patientReference(), k -> new ArrayList<>()).add(record);
  }

  /**
   * Makes the EDMS wrongly return a record when another patient is queried (risk R01).
   *
   * @param queriedPatient the patient whose query will receive the record
   * @param record the misdirected record
   */
  public synchronized void injectMisdirectedRecord(PatientId queriedPatient, EdmsRecord record) {
    byPatient.computeIfAbsent(queriedPatient.value(), k -> new ArrayList<>()).add(record);
  }

  /**
   * Switches a simulated outage on or off.
   *
   * @param isAvailable false to make every query fail
   */
  public synchronized void setAvailable(boolean isAvailable) {
    available = isAvailable;
  }

  @Override
  public synchronized List<EdmsRecord> findByPatientReference(String patientReference)
      throws EdmsUnavailableException {
    if (!available) {
      throw new EdmsUnavailableException("simulated outage");
    }
    return List.copyOf(byPatient.getOrDefault(patientReference, List.of()));
  }
}
