package uk.ac.uwl.lhm.domain;

import java.time.LocalDate;

/** Red-phase stub. @param date d @param category c @param description t */
public record HistoryEntry(LocalDate date, TreatmentCategory category, String description) {
}
