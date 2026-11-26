package uk.ac.uwl.lhm.staffaccess;

/** The staff role of whoever calls a system operation. */
public enum StaffRole {
  /** Front-desk staff: walk-in intake and practitioner allocation. */
  RECEPTIONIST,
  /** Clinical staff: the contact practitioner's steps. */
  PRACTITIONER,
  /** No staff account, for example a patient using the web form. */
  NONE
}
