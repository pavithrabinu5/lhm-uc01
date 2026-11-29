package lhm.common;

/**
 * Why a system operation failed. Each code matches an exception flow of the A1 use case
 * description (Table 1.4), so a caller can tell the cases apart instead of reading messages.
 */
public enum ErrorCode {
  /** Required input is missing or malformed (A1 flows 2.1 and 11.1). */
  INVALID_INPUT,
  /** The details may belong to an existing patient; nothing is merged automatically (A1 2.2). */
  POSSIBLE_DUPLICATE,
  /** The caller lacks authority for this action; nothing changes (A1 "Any" row). */
  NOT_AUTHORISED,
  /** A course, practitioner, estimate, snapshot or policy was not found (A1 5.1). */
  NOT_FOUND,
  /** An OCL precondition or invariant was broken; the detail names the constraint. */
  RULE_VIOLATED,
  /**
   * The EDMS or an LHM store could not be read; this is a failure, never "no history" or "not
   * found" (A1 5.1, 7.1 and 3.1).
   */
  RETRIEVAL_FAILED,
  /** The printout could not be submitted, or its outcome is unknown (A1 8.2). */
  PRINT_FAILED,
  /** The insurer gave no decision, which is never treated as approval or denial (A1 12.4). */
  INSURER_NO_RESPONSE,
  /** Another session changed the course since it was loaded, so the save was refused (A1 2.6). */
  CONFLICT,
  /** The save could not be confirmed; the outcome is unknown, not "nothing written" (A1 "Any"). */
  SAVE_UNCONFIRMED
}
