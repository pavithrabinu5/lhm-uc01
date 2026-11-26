package uk.ac.uwl.lhm.staffaccess;

import uk.ac.uwl.lhm.domain.CourseId;

/** Red-phase stub. */
public final class RoleBasedAccessPolicy implements StaffAccessPolicy {
  public RoleBasedAccessPolicy(ContactLookup lookup) {
  }

  @Override
  public void requirePermission(CallerContext caller, InitiationAction action, CourseId courseId) {
    throw new UnsupportedOperationException("not implemented");
  }
}
