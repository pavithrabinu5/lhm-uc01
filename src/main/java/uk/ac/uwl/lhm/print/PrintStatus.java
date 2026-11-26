package uk.ac.uwl.lhm.print;

/** What a printer can honestly report about a job. None of them means "the paper arrived". */
public enum PrintStatus {
  /** The printer or print server accepted the job. */
  ACCEPTED,
  /** The job was refused. */
  REJECTED,
  /** No answer came back, so the outcome is unknown. */
  UNCONFIRMED
}
