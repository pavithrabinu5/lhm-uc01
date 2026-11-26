package uk.ac.uwl.lhm.staffaccess;

import uk.ac.uwl.lhm.domain.CourseId;

/**
 * Provided interface of the Staff Access component (A1 Figure 6). It hides how permissions are
 * worked out, so the identity infrastructure can change without touching Treatment Management.
 */
public interface StaffAccessPolicy {

  /**
   * Checks that the caller may perform an action, optionally on one course.
   *
   * @param caller who is acting
   * @param action what they want to do
   * @param courseId the course concerned, or null when the action is not about one course
   * @throws AccessDeniedException if the caller lacks authority
   */
  void requirePermission(CallerContext caller, InitiationAction action, CourseId courseId);
}
