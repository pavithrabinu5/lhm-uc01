package uk.ac.uwl.lhm.print;

/** Red-phase stub. @param status s @param jobReference j @param message m */
public record PrintSubmission(PrintStatus status, String jobReference, String message) {
  public boolean isAccepted() {
    throw new UnsupportedOperationException("not implemented");
  }
}
