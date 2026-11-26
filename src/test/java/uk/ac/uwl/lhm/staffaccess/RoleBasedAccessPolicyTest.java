package uk.ac.uwl.lhm.staffaccess;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import uk.ac.uwl.lhm.domain.CourseId;
import uk.ac.uwl.lhm.domain.PractitionerId;

/** Who may do what during initiation (A1 actors table; "Any: lacking authority" row). */
class RoleBasedAccessPolicyTest {

  private static final CourseId COURSE = new CourseId("C-0001");
  private static final CallerContext RECEPTIONIST =
      new CallerContext("RC-01", StaffRole.RECEPTIONIST);
  private static final CallerContext CONTACT = new CallerContext("PR-01", StaffRole.PRACTITIONER);
  private static final CallerContext OTHER_PRACTITIONER =
      new CallerContext("PR-02", StaffRole.PRACTITIONER);

  private final StaffAccessPolicy policy = new RoleBasedAccessPolicy(
      course -> course.equals(COURSE) ? Optional.of(new PractitionerId("PR-01")) : Optional.empty());

  @ParameterizedTest
  @EnumSource(value = InitiationAction.class, names = {"REQUEST_WALK_IN", "LIST_REQUESTS",
      "VIEW_COURSE", "LIST_PRACTITIONERS", "ALLOCATE_PRACTITIONER"})
  @DisplayName("A receptionist may handle intake and allocation")
  void receptionistIntake(InitiationAction action) {
    assertDoesNotThrow(() -> policy.requirePermission(RECEPTIONIST, action, COURSE));
  }

  @ParameterizedTest
  @EnumSource(value = InitiationAction.class, names = {"PRINT_HISTORY", "RECORD_REVIEW",
      "RECORD_ESTIMATE", "REQUEST_APPROVAL", "RECORD_AGREEMENT"})
  @DisplayName("A receptionist may not do the practitioner's steps")
  void receptionistNotClinical(InitiationAction action) {
    assertThrows(AccessDeniedException.class,
        () -> policy.requirePermission(RECEPTIONIST, action, COURSE));
  }

  @ParameterizedTest
  @EnumSource(value = InitiationAction.class, names = {"VIEW_COURSE", "PRINT_HISTORY",
      "RECORD_REVIEW", "RECORD_ESTIMATE", "REQUEST_APPROVAL", "RECORD_AGREEMENT"})
  @DisplayName("The contact practitioner may do the clinical steps on their own course")
  void contactPractitioner(InitiationAction action) {
    assertDoesNotThrow(() -> policy.requirePermission(CONTACT, action, COURSE));
  }

  @ParameterizedTest
  @EnumSource(value = InitiationAction.class, names = {"VIEW_COURSE", "PRINT_HISTORY",
      "RECORD_REVIEW", "RECORD_ESTIMATE", "REQUEST_APPROVAL", "RECORD_AGREEMENT"})
  @DisplayName("Another practitioner may not act on someone else's course")
  void otherPractitioner(InitiationAction action) {
    AccessDeniedException e = assertThrows(AccessDeniedException.class,
        () -> policy.requirePermission(OTHER_PRACTITIONER, action, COURSE));
    assertEquals("PR-02 is not the contact practitioner of C-0001", e.getMessage());
  }

  @Test
  @DisplayName("Practitioner actions need a course, and a course without a contact allows none")
  void practitionerNeedsCourse() {
    assertThrows(AccessDeniedException.class,
        () -> policy.requirePermission(CONTACT, InitiationAction.PRINT_HISTORY, null));
    assertThrows(AccessDeniedException.class, () -> policy.requirePermission(CONTACT,
        InitiationAction.PRINT_HISTORY, new CourseId("C-0002")));
  }

  @Test
  @DisplayName("A practitioner may not allocate, and an online patient may do no staff action")
  void otherDenials() {
    assertThrows(AccessDeniedException.class, () -> policy.requirePermission(CONTACT,
        InitiationAction.ALLOCATE_PRACTITIONER, COURSE));
    for (InitiationAction action : InitiationAction.values()) {
      assertThrows(AccessDeniedException.class,
          () -> policy.requirePermission(CallerContext.onlinePatient(), action, COURSE));
    }
  }

  @Test
  @DisplayName("A caller context needs a staff identifier and a role")
  void callerContextValidated() {
    assertThrows(NullPointerException.class, () -> new CallerContext(null, StaffRole.NONE));
    assertThrows(NullPointerException.class, () -> new CallerContext("x", null));
    assertEquals(StaffRole.NONE, CallerContext.onlinePatient().role());
  }
}
