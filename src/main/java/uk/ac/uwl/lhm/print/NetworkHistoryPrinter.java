package uk.ac.uwl.lhm.print;

import java.util.Objects;
import java.util.concurrent.TimeoutException;

/**
 * Concrete Implementor B of the Bridge (A1 NetworkHistoryPrinter, component Network Print):
 * sends the document to a named queue on a network print server.
 */
public final class NetworkHistoryPrinter implements HistoryPrinter {

  private final String queue;
  private final PrintQueue printQueue;
  private int jobs;

  /**
   * Creates the printer.
   *
   * @param queue the print queue name, for example "ward-2"
   * @param printQueue the print server's queue
   */
  public NetworkHistoryPrinter(String queue, PrintQueue printQueue) {
    this.queue = Objects.requireNonNull(queue, "queue");
    this.printQueue = Objects.requireNonNull(printQueue, "printQueue");
  }

  @Override
  public synchronized PrintSubmission print(PrintableHistoryDocument document) {
    String job = String.format("NET-%s-%04d", queue, ++jobs);
    try {
      boolean accepted = printQueue.submit(queue, job, document.render());
      return accepted
          ? new PrintSubmission(PrintStatus.ACCEPTED, job, "queued on " + queue)
          : new PrintSubmission(PrintStatus.REJECTED, job, "refused by " + queue);
    } catch (TimeoutException e) {
      return new PrintSubmission(PrintStatus.UNCONFIRMED, job, e.getMessage());
    }
  }
}
