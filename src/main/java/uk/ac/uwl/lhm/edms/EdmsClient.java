package uk.ac.uwl.lhm.edms;

import java.util.List;

/** Red-phase stub. */
public interface EdmsClient {
  List<EdmsRecord> findByPatientReference(String patientReference) throws EdmsUnavailableException;
}
