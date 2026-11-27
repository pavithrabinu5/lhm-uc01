package lhm.staffaccess;

import java.util.Optional;
import lhm.domain.CourseId;
import lhm.domain.PractitionerId;

/**
 * Finds a course's contact practitioner for the access policy. Defined here and supplied by the
 * application, so Staff Access does not depend on the Clinical Data store.
 */
@FunctionalInterface
public interface ContactLookup {

  /**
   * Returns the contact practitioner of a course.
   *
   * @param courseId the course
   * @return the contact's identifier, or empty if the course is unknown or unallocated
   */
  Optional<PractitionerId> contactOf(CourseId courseId);
}
