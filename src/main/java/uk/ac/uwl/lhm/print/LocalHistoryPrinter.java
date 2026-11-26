package uk.ac.uwl.lhm.print;

import java.io.PrintStream;

/** Red-phase stub. */
public final class LocalHistoryPrinter implements HistoryPrinter {
  public LocalHistoryPrinter(PrintStream out) {
  }

  @Override
  public PrintSubmission print(PrintableHistoryDocument document) {
    throw new UnsupportedOperationException("not implemented");
  }
}
