package uk.ac.uwl.lhm.external;

import java.time.Clock;
import java.util.Optional;
import uk.ac.uwl.lhm.domain.Money;
import uk.ac.uwl.lhm.insurance.InsurerExchange;
import uk.ac.uwl.lhm.insurance.InsurerResponse;
import uk.ac.uwl.lhm.insurance.PreApprovalRequest;

/** Red-phase stub. */
public final class SimulatedInsurer implements InsurerExchange {
  public SimulatedInsurer(Clock clock) {
  }

  public void willApprove(String policyNumber, Money surcharge) {
    throw new UnsupportedOperationException("not implemented");
  }

  public void willDeny(String policyNumber, String reason) {
    throw new UnsupportedOperationException("not implemented");
  }

  public void willNotRespond(String policyNumber) {
    throw new UnsupportedOperationException("not implemented");
  }

  public void willReply(String policyNumber, InsurerResponse response) {
    throw new UnsupportedOperationException("not implemented");
  }

  public Optional<PreApprovalRequest> lastRequest() {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public InsurerResponse submitPreApproval(PreApprovalRequest request) {
    throw new UnsupportedOperationException("not implemented");
  }
}
