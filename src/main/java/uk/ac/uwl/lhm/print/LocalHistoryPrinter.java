package uk.ac.uwl.lhm.print;

import java.io.PrintStream;
import java.util.Objects;

/**
 * Concrete Implementor A of the Bridge (A1 LocalHistoryPrinter, component Local Print): prints
 * to a printer attached to the practitioner's workstation, represented here by a stream.
 */
public final class LocalHistoryPrinter implements HistoryPrinter {

  private final PrintStream device;
  private int jobs;

  /**
   * Creates the printer.
   *
   * @param device the output device
   */
  public LocalHistoryPrinter(PrintStream device) {
    this.device = Objects.requireNonNull(device, "device");
  }

  @Override
  public synchronized PrintSubmission print(PrintableHistoryDocument document) {
    String job = String.format("LOCAL-%04d", ++jobs);
    device.print(document.render());
    device.flush();
    if (device.checkError()) {
      return new PrintSubmission(PrintStatus.REJECTED, job, "local printer reported an error");
    }
    return new PrintSubmission(PrintStatus.ACCEPTED, job, "sent to local printer");
  }
}
