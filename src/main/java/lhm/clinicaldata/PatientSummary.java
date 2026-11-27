package lhm.clinicaldata;

import java.util.Objects;
import lhm.domain.PatientId;

/**
 * A minimal reference to a possible existing patient. It deliberately carries no clinical or
 * contact data, so a duplicate warning cannot expose another person's records (A1 2.2).
 *
 * @param patientId the existing patient's identifier
 */
public record PatientSummary(PatientId patientId) {

  /**
   * Requires the identifier.
   *
   * @param patientId the existing patient's identifier
   */
  public PatientSummary {
    Objects.requireNonNull(patientId, "patientId");
  }
}
