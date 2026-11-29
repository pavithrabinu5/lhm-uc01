package lhm.domain;

import java.time.LocalDate;
import java.util.Objects;

/**
 * A document held for a patient in the Enterprise Document Management System (EDMS).
 *
 * @param documentId the EDMS document identifier
 * @param patientId the patient the EDMS says the document belongs to
 * @param date the document date, or null when the EDMS gives none (printed as a gap, A1 8.1)
 * @param category the treatment category the document belongs to
 * @param title a short title
 */
public record PatientDocument(String documentId, PatientId patientId, LocalDate date,
    TreatmentCategory category, String title) {

  /**
   * Requires every component except the date, which the EDMS may not supply.
   *
   * @param documentId the EDMS document identifier
   * @param patientId the patient the EDMS says the document belongs to
   * @param date the document date, or null when the EDMS gives none
   * @param category the treatment category the document belongs to
   * @param title a short title
   */
  public PatientDocument {
    Objects.requireNonNull(documentId, "documentId");
    Objects.requireNonNull(patientId, "patientId");
    Objects.requireNonNull(category, "category");
    Objects.requireNonNull(title, "title");
  }
}
