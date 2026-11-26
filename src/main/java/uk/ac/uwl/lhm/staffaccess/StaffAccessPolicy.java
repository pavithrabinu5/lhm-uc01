package uk.ac.uwl.lhm.staffaccess;

import uk.ac.uwl.lhm.domain.CourseId;

/** Red-phase stub. */
public interface StaffAccessPolicy {
  void requirePermission(CallerContext caller, InitiationAction action, CourseId courseId);
}
