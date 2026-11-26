package uk.ac.uwl.lhm.edms;

import java.time.LocalDate;

/**
 * A document record as the external EDMS sends it. Its patient reference and category code are
 * the EDMS's own, so the adapter must check and translate them.
 *
 * @param documentId the EDMS document identifier
 * @param patientReference the EDMS's patient reference
 * @param date the document date
 * @param categoryCode the EDMS category code
 * @param title the document title
 */
public record EdmsRecord(String documentId, String patientReference, LocalDate date,
    String categoryCode, String title) {
}
