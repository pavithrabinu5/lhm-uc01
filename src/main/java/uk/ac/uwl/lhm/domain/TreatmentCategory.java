package uk.ac.uwl.lhm.domain;

/**
 * The categories of treatment the case study lists for a treatment course or service. The printed
 * history is organised by these categories and by time interval.
 */
public enum TreatmentCategory {
  /** Operations and vaccinations. */
  OPERATION_OR_VACCINATION("Operations and vaccinations"),
  /** Consultations and check-ups. */
  CONSULTATION_OR_CHECKUP("Consultations and check-ups"),
  /** Medicine and different types of tablets. */
  MEDICINE("Medicine and tablets"),
  /** Clinical reports, attached documents and history. */
  CLINICAL_REPORT("Clinical reports and documents"),
  /** Prescriptions and repeat prescriptions. */
  PRESCRIPTION("Prescriptions and repeat prescriptions");

  private final String label;

  TreatmentCategory(String label) {
    this.label = label;
  }

  /**
   * Returns the heading used on the printed history.
   *
   * @return the category heading
   */
  public String label() {
    return label;
  }
}
