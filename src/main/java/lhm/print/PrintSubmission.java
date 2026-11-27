package lhm.print;

import java.util.Objects;

/**
 * The result of handing a document to a printer (A1 PrintSubmission). It records acceptance,
 * never physical delivery: only the practitioner can confirm the paper copy (risk R03).
 *
 * @param status accepted, rejected or unconfirmed
 * @param jobReference the printer's job reference, or empty
 * @param message a short explanation
 */
public record PrintSubmission(PrintStatus status, String jobReference, String message) {

  /**
   * Requires the status and replaces missing text with empty strings.
   *
   * @param status accepted, rejected or unconfirmed
   * @param jobReference the printer's job reference, or empty
   * @param message a short explanation
   */
  public PrintSubmission {
    Objects.requireNonNull(status, "status");
    jobReference = Objects.toString(jobReference, "");
    message = Objects.toString(message, "");
  }

  /**
   * Tells whether the job was accepted.
   *
   * @return true for ACCEPTED
   */
  public boolean isAccepted() {
    return status == PrintStatus.ACCEPTED;
  }
}
