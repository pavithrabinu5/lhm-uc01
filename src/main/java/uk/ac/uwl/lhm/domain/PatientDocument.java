package uk.ac.uwl.lhm.domain;

import java.time.LocalDate;

/** Red-phase stub. @param documentId i @param patientId p @param date d @param category c @param title t */
public record PatientDocument(String documentId, PatientId patientId, LocalDate date, TreatmentCategory category, String title) {
}
