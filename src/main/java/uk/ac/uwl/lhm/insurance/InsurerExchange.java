package uk.ac.uwl.lhm.insurance;

/** Red-phase stub. */
public interface InsurerExchange {
  InsurerResponse submitPreApproval(PreApprovalRequest request) throws InsurerTimeoutException;
}
