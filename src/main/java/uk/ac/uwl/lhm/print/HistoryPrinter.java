package uk.ac.uwl.lhm.print;

/**
 * The Implementor of the Bridge (A1 HistoryPrinter): how a prepared history document is output.
 * It is also the interface between History Reporting and the print components (A1 Figure 8).
 */
public interface HistoryPrinter {

  /**
   * Outputs a document.
   *
   * @param document the laid-out history
   * @return what the printer reported; never a promise of delivery
   */
  PrintSubmission print(PrintableHistoryDocument document);
}
