package uk.ac.uwl.lhm.edms;

import java.util.List;

/**
 * The exchange with the external Enterprise Document Management System (A1 "EDMS exchange"
 * interface between EDMS Access and External EDMS). The real protocol is not given in the case
 * study, so this interface states only what the adapter needs.
 */
public interface EdmsClient {

  /**
   * Finds the document records the EDMS holds for a patient reference.
   *
   * @param patientReference the patient reference
   * @return the records, empty when the EDMS holds none
   * @throws EdmsUnavailableException if the EDMS cannot answer
   */
  List<EdmsRecord> findByPatientReference(String patientReference)
      throws EdmsUnavailableException;
}
