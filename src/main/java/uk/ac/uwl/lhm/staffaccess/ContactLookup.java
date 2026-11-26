package uk.ac.uwl.lhm.staffaccess;

import java.util.Optional;
import uk.ac.uwl.lhm.domain.CourseId;
import uk.ac.uwl.lhm.domain.PractitionerId;

/** Red-phase stub. */
public interface ContactLookup {
  Optional<PractitionerId> contactOf(CourseId courseId);
}
