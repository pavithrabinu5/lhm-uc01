package uk.ac.uwl.lhm.domain;

import java.time.Instant;

/** Red-phase stub. */
public final class HistoryReview {
  private final Practitioner reviewedBy;

  public HistoryReview(ReviewId id, Instant at, String findings, String limitations, boolean received, HistorySnapshot snapshot, Practitioner reviewedBy) {
    this.reviewedBy = reviewedBy;
  }

  static boolean limitationsCarriedOver(String snapshotLimitations, String reviewLimitations) {
    throw new UnsupportedOperationException("not implemented");
  }

  public Practitioner reviewedBy() {
    return reviewedBy;
  }
}
