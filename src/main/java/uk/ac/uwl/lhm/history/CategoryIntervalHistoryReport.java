package uk.ac.uwl.lhm.history;

import uk.ac.uwl.lhm.domain.HistorySnapshot;
import uk.ac.uwl.lhm.print.HistoryPrinter;
import uk.ac.uwl.lhm.print.PrintableHistoryDocument;

/** Red-phase stub. */
public final class CategoryIntervalHistoryReport extends PatientHistoryReport {
  public CategoryIntervalHistoryReport(HistoryPrinter printer) {
    super(printer);
  }

  @Override
  protected PrintableHistoryDocument buildDocument(HistorySnapshot snapshot) {
    throw new UnsupportedOperationException("not implemented");
  }
}
