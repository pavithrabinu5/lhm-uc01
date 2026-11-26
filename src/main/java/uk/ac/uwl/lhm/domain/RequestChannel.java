package uk.ac.uwl.lhm.domain;

/** How a new-patient request reached LHM (A1 flows 1 and 1.1). */
public enum RequestChannel {
  /** Submitted by the patient through the web. */
  ONLINE,
  /** Entered by a receptionist for a patient at the front desk. */
  WALK_IN
}
