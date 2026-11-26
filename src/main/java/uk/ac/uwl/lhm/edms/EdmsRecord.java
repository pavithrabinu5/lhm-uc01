package uk.ac.uwl.lhm.edms;

import java.time.LocalDate;

/** Red-phase stub. @param documentId d @param patientReference p @param date t @param categoryCode c @param title x */
public record EdmsRecord(String documentId, String patientReference, LocalDate date, String categoryCode, String title) {
}
