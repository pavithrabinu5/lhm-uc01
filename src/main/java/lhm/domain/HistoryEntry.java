package lhm.domain;

import java.time.LocalDate;
import java.util.Objects;

/**
 * One item of LHM's own treatment history for a patient.
 *
 * @param date when the treatment took place
 * @param category the treatment category used to group the printout
 * @param description what was done
 */
public record HistoryEntry(LocalDate date, TreatmentCategory category, String description) {

  /**
   * Requires every component.
   *
   * @param date when the treatment took place
   * @param category the treatment category used to group the printout
   * @param description what was done
   */
  public HistoryEntry {
    Objects.requireNonNull(date, "date");
    Objects.requireNonNull(category, "category");
    Objects.requireNonNull(description, "description");
  }
}
