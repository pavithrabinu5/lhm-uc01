package uk.ac.uwl.lhm.external;

import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import uk.ac.uwl.lhm.domain.DecisionStatus;
import uk.ac.uwl.lhm.domain.Money;
import uk.ac.uwl.lhm.insurance.InsurerExchange;
import uk.ac.uwl.lhm.insurance.InsurerResponse;
import uk.ac.uwl.lhm.insurance.InsurerTimeoutException;
import uk.ac.uwl.lhm.insurance.PreApprovalRequest;

/**
 * A stand-in for an external insurer (A1 component External Insurer). Each policy number can be
 * scripted to approve, deny or stay silent, to exercise A1 flows 12.2 to 12.4. An unscripted
 * policy number gets no answer, as an insurer that does not recognise it would.
 */
public final class SimulatedInsurer implements InsurerExchange {

  private final Clock clock;
  private final Map<String, InsurerResponse> script = new HashMap<>();
  private PreApprovalRequest lastRequest;

  /**
   * Creates the simulator.
   *
   * @param clock the time stamped on decisions
   */
  public SimulatedInsurer(Clock clock) {
    this.clock = clock;
  }

  /**
   * Scripts an approval.
   *
   * @param policyNumber the policy number
   * @param surcharge the surcharge, or null for none
   */
  public synchronized void willApprove(String policyNumber, Money surcharge) {
    script.put(policyNumber,
        new InsurerResponse(DecisionStatus.APPROVED, surcharge, null, clock.instant()));
  }

  /**
   * Scripts a denial.
   *
   * @param policyNumber the policy number
   * @param reason the insurer's reason
   */
  public synchronized void willDeny(String policyNumber, String reason) {
    script.put(policyNumber,
        new InsurerResponse(DecisionStatus.DENIED, null, reason, clock.instant()));
  }

  /**
   * Scripts silence: the request times out.
   *
   * @param policyNumber the policy number
   */
  public synchronized void willNotRespond(String policyNumber) {
    script.remove(policyNumber);
  }

  /**
   * Scripts an exact reply, including a malformed one.
   *
   * @param policyNumber the policy number
   * @param response the reply
   */
  public synchronized void willReply(String policyNumber, InsurerResponse response) {
    script.put(policyNumber, response);
  }

  /**
   * Returns the last request received.
   *
   * @return the last request, if any
   */
  public synchronized Optional<PreApprovalRequest> lastRequest() {
    return Optional.ofNullable(lastRequest);
  }

  @Override
  public synchronized InsurerResponse submitPreApproval(PreApprovalRequest request)
      throws InsurerTimeoutException {
    lastRequest = request;
    InsurerResponse response = script.get(request.policyNumber());
    if (response == null) {
      throw new InsurerTimeoutException("no reply from insurer for policy "
          + request.policyNumber());
    }
    return response;
  }
}
