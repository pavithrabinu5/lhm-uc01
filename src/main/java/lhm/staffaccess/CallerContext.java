package lhm.staffaccess;

import java.util.Objects;

/**
 * Who is calling a system operation (A1 parameter {@code caller : CallerContext}).
 *
 * @param staffId the staff identifier; for a practitioner this is the practitioner identifier
 * @param role the caller's role
 */
public record CallerContext(String staffId, StaffRole role) {

  /**
   * Requires both components.
   *
   * @param staffId the staff identifier; for a practitioner this is the practitioner identifier
   * @param role the caller's role
   */
  public CallerContext {
    Objects.requireNonNull(staffId, "staffId");
    Objects.requireNonNull(role, "role");
  }

  /**
   * The caller for an online request: a patient with no staff account.
   *
   * @return a caller with role NONE
   */
  public static CallerContext onlinePatient() {
    return new CallerContext("online-patient", StaffRole.NONE);
  }
}
