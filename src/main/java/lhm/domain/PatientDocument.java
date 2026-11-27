package lhm.domain;

import java.time.LocalDate;
import java.util.Objects;

/**
 * A document held for a patient in the Enterprise Document Management System (EDMS).
 *
 * @param documentId the EDMS document identifier
 * @param patientId the patient the EDMS says the document belongs to
 * @param date the document date
 * @param category the treatment category the document belongs to
 * @param title a short title
 */
public record PatientDocument(String documentId, PatientId patientId, LocalDate date,
    TreatmentCategory category, String title) {

  /**
   * Requires every component.
   *
   * @param documentId the EDMS document identifier
   * @param patientId the patient the EDMS says the document belongs to
   * @param date the document date
   * @param category the treatment category the document belongs to
   * @param title a short title
   */
  public PatientDocument {
    Objects.requireNonNull(documentId, "documentId");
    Objects.requireNonNull(patientId, "patientId");
    Objects.requireNonNull(date, "date");
    Objects.requireNonNull(category, "category");
    Objects.requireNonNull(title, "title");
  }
}
