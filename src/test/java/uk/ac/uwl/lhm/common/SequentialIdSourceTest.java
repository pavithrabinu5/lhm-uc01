package uk.ac.uwl.lhm.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Identifiers are generated per prefix, padded to four digits. */
class SequentialIdSourceTest {

  @Test
  @DisplayName("Each prefix has its own sequence")
  void sequencesPerPrefix() {
    IdSource ids = new SequentialIdSource();
    assertEquals("C-0001", ids.next("C"));
    assertEquals("C-0002", ids.next("C"));
    assertEquals("E-0001", ids.next("E"));
  }

  @Test
  @DisplayName("A sequence can start after existing seed identifiers")
  void startAfter() {
    SequentialIdSource ids = new SequentialIdSource();
    ids.startAfter("P", 1003);
    assertEquals("P-1004", ids.next("P"));
  }
}
