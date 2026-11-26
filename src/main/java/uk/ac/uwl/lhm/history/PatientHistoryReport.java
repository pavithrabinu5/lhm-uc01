package uk.ac.uwl.lhm.history;

import uk.ac.uwl.lhm.domain.HistorySnapshot;
import uk.ac.uwl.lhm.print.HistoryPrinter;
import uk.ac.uwl.lhm.print.PrintSubmission;
import uk.ac.uwl.lhm.print.PrintableHistoryDocument;

/** Red-phase stub. */
public abstract class PatientHistoryReport {
  protected PatientHistoryReport(HistoryPrinter printer) {
  }

  public final PrintSubmission print(HistorySnapshot snapshot) {
    throw new UnsupportedOperationException("not implemented");
  }

  protected abstract PrintableHistoryDocument buildDocument(HistorySnapshot snapshot);
}
