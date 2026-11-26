package uk.ac.uwl.lhm.history;

import java.util.Objects;
import uk.ac.uwl.lhm.domain.HistorySnapshot;
import uk.ac.uwl.lhm.print.HistoryPrinter;
import uk.ac.uwl.lhm.print.PrintSubmission;
import uk.ac.uwl.lhm.print.PrintableHistoryDocument;

/**
 * The Abstraction of the Bridge (A1 PatientHistoryReport). It decides what is printed and holds
 * a {@link HistoryPrinter} that decides how. The link to the printer is the "bridge
 * connection": an aggregation, because one printer can serve several reports.
 *
 * <p>{@link #print} is a template method: the layout step is left to subclasses (refined
 * abstractions), the output step is delegated to the printer (implementor).
 */
public abstract class PatientHistoryReport {

  private final HistoryPrinter printer;

  /**
   * Creates the report with the printer it will delegate to.
   *
   * @param printer the implementor (A1 role {@code -printer}, multiplicity 1)
   */
  protected PatientHistoryReport(HistoryPrinter printer) {
    this.printer = Objects.requireNonNull(printer, "printer");
  }

  /**
   * Lays out the snapshot and hands it to the printer.
   *
   * @param snapshot the history to print
   * @return what the printer reported
   */
  public final PrintSubmission print(HistorySnapshot snapshot) {
    return printer.print(buildDocument(Objects.requireNonNull(snapshot, "snapshot")));
  }

  /**
   * Lays out a snapshot for printing. Each refined abstraction gives its own layout.
   *
   * @param snapshot the history
   * @return the printable document
   */
  protected abstract PrintableHistoryDocument buildDocument(HistorySnapshot snapshot);
}
