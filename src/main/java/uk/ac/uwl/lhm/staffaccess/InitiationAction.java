package uk.ac.uwl.lhm.staffaccess;

/** The protected actions of UC01, one per staff step of the A1 use case. */
public enum InitiationAction {
  /** Enter a walk-in request (A1 1.1). */
  REQUEST_WALK_IN,
  /** List requests that still need a practitioner (A1 step 4). */
  LIST_REQUESTS,
  /** Open a course's details (A1 steps 4 and 6). */
  VIEW_COURSE,
  /** Read the practitioner directory (A1 step 4). */
  LIST_PRACTITIONERS,
  /** Record the allocated contact practitioner (A1 step 5). */
  ALLOCATE_PRACTITIONER,
  /** Ask for the printed history (A1 step 6). */
  PRINT_HISTORY,
  /** Record the history review (A1 step 9). */
  RECORD_REVIEW,
  /** Enter a cost estimate (A1 step 11). */
  RECORD_ESTIMATE,
  /** Ask the insurer for approval (A1 12.1). */
  REQUEST_APPROVAL,
  /** Record the patient's agreement (A1 step 13). */
  RECORD_AGREEMENT
}
