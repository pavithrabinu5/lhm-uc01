package uk.ac.uwl.lhm.domain;

import java.time.Instant;
import java.util.Objects;
import uk.ac.uwl.lhm.common.Contract;

/**
 * What the practitioner concluded after reading the printed history (A1 steps 9-10). A review
 * points at the exact snapshot that was printed and records who reviewed it.
 */
public final class HistoryReview {

  private final ReviewId id;
  private final Instant recordedAt;
  private final String findings;
  private final String limitations;
  private final boolean printedCopyReceived;
  private final HistorySnapshot reviewedSnapshot;
  private final Practitioner reviewedBy;

  /**
   * Creates a review and checks its invariants.
   *
   * @param id the review identifier
   * @param recordedAt when the review was recorded
   * @param findings the practitioner's findings, such as allergies
   * @param limitations limitations the practitioner records, including any from the snapshot
   * @param printedCopyReceived whether the paper copy reached the practitioner
   * @param reviewedSnapshot the snapshot that was printed (multiplicity 1)
   * @param reviewedBy the practitioner who reviewed it (multiplicity 1)
   */
  public HistoryReview(ReviewId id, Instant recordedAt, String findings, String limitations,
      boolean printedCopyReceived, HistorySnapshot reviewedSnapshot, Practitioner reviewedBy) {
    this.id = Objects.requireNonNull(id, "id");
    this.recordedAt = Objects.requireNonNull(recordedAt, "recordedAt");
    this.findings = Objects.toString(findings, "");
    this.limitations = Objects.toString(limitations, "");
    Contract.invariant(reviewedSnapshot != null && reviewedBy != null,
        "HistoryReview::M_review_parts");
    this.printedCopyReceived = printedCopyReceived;
    this.reviewedSnapshot = reviewedSnapshot;
    this.reviewedBy = reviewedBy;
    Contract.invariant(printedCopyReceived, "HistoryReview::H_onlyAfterPrintedCopy");
    Contract.invariant(limitationsCarriedOver(reviewedSnapshot.limitations(), this.limitations),
        "HistoryReview::H_limitationsCarriedOver");
  }

  /**
   * OCL {@code context HistoryReview inv H_limitationsCarriedOver:
   * self.reviewedSnapshot.limitations.size() > 0 implies self.limitations.size() > 0}.
   *
   * @param snapshotLimitations the limitations printed with the snapshot
   * @param reviewLimitations the limitations recorded in the review
   * @return true when the invariant holds
   */
  static boolean limitationsCarriedOver(String snapshotLimitations, String reviewLimitations) {
    return snapshotLimitations.isBlank() || !reviewLimitations.isBlank();
  }

  /**
   * Returns the identifier.
   *
   * @return the review identifier
   */
  public ReviewId id() {
    return id;
  }

  /**
   * Returns when the review was recorded.
   *
   * @return the time recorded
   */
  public Instant recordedAt() {
    return recordedAt;
  }

  /**
   * Returns the findings.
   *
   * @return the findings text
   */
  public String findings() {
    return findings;
  }

  /**
   * Returns the recorded limitations.
   *
   * @return the limitations text
   */
  public String limitations() {
    return limitations;
  }

  /**
   * Returns whether the printed copy was received; always true for a stored review.
   *
   * @return true
   */
  public boolean printedCopyReceived() {
    return printedCopyReceived;
  }

  /**
   * Returns the snapshot that was reviewed.
   *
   * @return the snapshot
   */
  public HistorySnapshot reviewedSnapshot() {
    return reviewedSnapshot;
  }

  /**
   * Returns the reviewer.
   *
   * @return the practitioner who reviewed the printout
   */
  public Practitioner reviewedBy() {
    return reviewedBy;
  }
}
