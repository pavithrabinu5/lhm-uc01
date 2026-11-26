package uk.ac.uwl.lhm.staffaccess;

/** Red-phase stub. @param staffId id @param role role */
public record CallerContext(String staffId, StaffRole role) {
  public static CallerContext onlinePatient() {
    throw new UnsupportedOperationException("not implemented");
  }
}
