package uk.ac.uwl.lhm.print;

import java.util.concurrent.TimeoutException;

/** The network print server's queue, as the network printer sees it. */
@FunctionalInterface
public interface PrintQueue {

  /**
   * Submits a job.
   *
   * @param queue the queue name
   * @param jobReference the job reference
   * @param content the text to print
   * @return true if the server accepted the job, false if it refused it
   * @throws TimeoutException if the server did not answer
   */
  boolean submit(String queue, String jobReference, String content) throws TimeoutException;
}
