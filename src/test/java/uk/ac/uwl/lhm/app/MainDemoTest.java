package uk.ac.uwl.lhm.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Smoke test of the console demonstration: it runs end to end with the expected outcomes. */
class MainDemoTest {

  @Test
  @DisplayName("The demonstration completes the insured scenario and shows each alternative flow")
  void demonstrationRuns() {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    Main.run(new PrintStream(bytes, true, StandardCharsets.UTF_8));
    String text = bytes.toString(StandardCharsets.UTF_8);
    assertTrue(text.contains("initiation satisfied = true, revision 5"));
    assertTrue(text.contains("APPROVED, surcharge GBP 75.00"));
    assertTrue(text.contains("FAIL  POSSIBLE_DUPLICATE"));
    assertTrue(text.contains("No previous history is held for this patient by LHM or the EDMS."));
    assertTrue(text.contains("HistoryReview::H_onlyAfterPrintedCopy"));
    assertTrue(text.contains("TreatmentCourse::recordAgreement pre insuredNeedsApproval"));
    assertTrue(text.contains("NOT_AUTHORISED - PR-02 is not the contact practitioner of C-0002"));
    assertEquals(2, text.split("LHM patient history by treatment category and year").length - 1);
  }
}
