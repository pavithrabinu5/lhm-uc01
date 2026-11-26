package uk.ac.uwl.lhm.staffaccess;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import uk.ac.uwl.lhm.domain.CourseId;

/**
 * Role-based access for UC01. Receptionists handle intake and allocation; a practitioner may act
 * only on courses where they are the contact practitioner (A1 actors table). Staff authority is
 * checked at each protected action rather than as a precondition on the patient's own request,
 * because an online request comes from someone with no staff account (A1 assumptions).
 */
public final class RoleBasedAccessPolicy implements StaffAccessPolicy {

  private static final Set<InitiationAction> RECEPTIONIST_ACTIONS = EnumSet.of(
      InitiationAction.REQUEST_WALK_IN, InitiationAction.LIST_REQUESTS,
      InitiationAction.VIEW_COURSE, InitiationAction.LIST_PRACTITIONERS,
      InitiationAction.ALLOCATE_PRACTITIONER);

  private static final Set<InitiationAction> CONTACT_ACTIONS = EnumSet.of(
      InitiationAction.VIEW_COURSE, InitiationAction.PRINT_HISTORY,
      InitiationAction.RECORD_REVIEW, InitiationAction.RECORD_ESTIMATE,
      InitiationAction.REQUEST_APPROVAL, InitiationAction.RECORD_AGREEMENT);

  private final ContactLookup contacts;

  /**
   * Creates the policy.
   *
   * @param contacts how to find a course's contact practitioner
   */
  public RoleBasedAccessPolicy(ContactLookup contacts) {
    this.contacts = Objects.requireNonNull(contacts, "contacts");
  }

  @Override
  public void requirePermission(CallerContext caller, InitiationAction action, CourseId courseId) {
    Objects.requireNonNull(caller, "caller");
    Objects.requireNonNull(action, "action");
    switch (caller.role()) {
      case RECEPTIONIST:
        if (!RECEPTIONIST_ACTIONS.contains(action)) {
          throw denied(caller, action);
        }
        return;
      case PRACTITIONER:
        if (!CONTACT_ACTIONS.contains(action)) {
          throw denied(caller, action);
        }
        boolean isContact = courseId != null && contacts.contactOf(courseId)
            .map(contact -> contact.value().equals(caller.staffId())).orElse(false);
        if (!isContact) {
          throw new AccessDeniedException(
              caller.staffId() + " is not the contact practitioner of " + courseId);
        }
        return;
      default:
        throw denied(caller, action);
    }
  }

  private static AccessDeniedException denied(CallerContext caller, InitiationAction action) {
    return new AccessDeniedException(caller.role() + " may not " + action);
  }
}
