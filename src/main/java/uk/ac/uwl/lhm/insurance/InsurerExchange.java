package uk.ac.uwl.lhm.insurance;

/**
 * The exchange with an external insurer (A1 "Insurer exchange" between Insurance Management and
 * External Insurer). The case study does not describe insurers' systems, so this states only
 * what LHM needs.
 */
public interface InsurerExchange {

  /**
   * Submits a pre-approval request and waits for the insurer's answer.
   *
   * @param request the request
   * @return the insurer's response
   * @throws InsurerTimeoutException if no answer arrives
   */
  InsurerResponse submitPreApproval(PreApprovalRequest request) throws InsurerTimeoutException;
}
