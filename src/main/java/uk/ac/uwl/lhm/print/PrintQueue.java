package uk.ac.uwl.lhm.print;

import java.util.concurrent.TimeoutException;

/** Red-phase stub. */
public interface PrintQueue {
  boolean submit(String queue, String jobReference, String content) throws TimeoutException;
}
