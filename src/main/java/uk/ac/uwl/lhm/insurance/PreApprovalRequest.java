package uk.ac.uwl.lhm.insurance;

import uk.ac.uwl.lhm.domain.Money;

/** Red-phase stub. @param policyNumber p @param estimateReference e @param amount a @param services s */
public record PreApprovalRequest(String policyNumber, String estimateReference, Money amount, String services) {
}
