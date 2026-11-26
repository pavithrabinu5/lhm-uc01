package uk.ac.uwl.lhm.print;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import uk.ac.uwl.lhm.domain.PatientId;
import uk.ac.uwl.lhm.domain.SnapshotId;

/**
 * The two concrete implementors of the Bridge. A printer reports accepted, rejected or
 * unconfirmed, and never claims the paper reached anyone (A1 5.7, risk R03).
 */
class PrintersTest {

  private static final PrintableHistoryDocument DOC = new PrintableHistoryDocument(
      "Patient history", new PatientId("P-1001"), new SnapshotId("S-0001"),
      List.of(new PrintableHistoryDocument.Section("Consultations", List.of("2021 Asthma review"))),
      "End of history");

  @Test
  @DisplayName("The local printer writes the document and reports it accepted")
  void localAccepted() {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    HistoryPrinter printer = new LocalHistoryPrinter(new PrintStream(bytes, true,
        StandardCharsets.UTF_8));
    PrintSubmission submission = printer.print(DOC);
    assertTrue(submission.isAccepted());
    assertEquals("LOCAL-0001", submission.jobReference());
    String printed = bytes.toString(StandardCharsets.UTF_8);
    assertTrue(printed.contains("Patient history"));
    assertTrue(printed.contains("  2021 Asthma review"));
  }

  @Test
  @DisplayName("The local printer reports a write error as rejected")
  void localRejected() {
    PrintStream broken = new PrintStream(new java.io.OutputStream() {
      @Override
      public void write(int b) throws java.io.IOException {
        throw new java.io.IOException("paper jam");
      }
    }, true, StandardCharsets.UTF_8);
    PrintSubmission submission = new LocalHistoryPrinter(broken).print(DOC);
    assertEquals(PrintStatus.REJECTED, submission.status());
    assertFalse(submission.isAccepted());
  }

  @Test
  @DisplayName("The network printer reports accepted, rejected or unconfirmed")
  void networkOutcomes() {
    assertEquals(PrintStatus.ACCEPTED,
        new NetworkHistoryPrinter("ward-2", (queue, job, text) -> true).print(DOC).status());
    assertEquals(PrintStatus.REJECTED,
        new NetworkHistoryPrinter("ward-2", (queue, job, text) -> false).print(DOC).status());
    PrintSubmission timeout = new NetworkHistoryPrinter("ward-2", (queue, job, text) -> {
      throw new TimeoutException("no reply from print server");
    }).print(DOC);
    assertEquals(PrintStatus.UNCONFIRMED, timeout.status());
    assertEquals("no reply from print server", timeout.message());
  }

  @Test
  @DisplayName("A document renders as plain text with its sections in order")
  void rendering() {
    String text = DOC.render();
    assertTrue(text.startsWith("Patient history"));
    assertTrue(text.indexOf("Consultations") < text.indexOf("End of history"));
    assertTrue(text.contains("Snapshot S-0001"));
  }
}
