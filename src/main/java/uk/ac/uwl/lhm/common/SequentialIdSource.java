package uk.ac.uwl.lhm.common;

import java.util.HashMap;
import java.util.Map;

/** Numbers identifiers per prefix: C-0001, C-0002, E-0001 and so on. Thread-safe. */
public final class SequentialIdSource implements IdSource {

  private final Map<String, Integer> last = new HashMap<>();

  /** Creates a source whose sequences all start at 1. */
  public SequentialIdSource() {
    // nothing to initialise beyond the field defaults
  }

  @Override
  public synchronized String next(String prefix) {
    int value = last.merge(prefix, 1, Integer::sum);
    return String.format("%s-%04d", prefix, value);
  }

  /**
   * Continues a sequence after numbers already used by seed data.
   *
   * @param prefix the kind of identifier
   * @param lastUsed the highest number already used
   */
  public synchronized void startAfter(String prefix, int lastUsed) {
    last.put(prefix, lastUsed);
  }
}
