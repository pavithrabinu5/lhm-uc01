package uk.ac.uwl.lhm.insurance;

import java.time.Instant;
import uk.ac.uwl.lhm.domain.DecisionStatus;
import uk.ac.uwl.lhm.domain.Money;

/**
 * What an insurer sends back (A1 message 25). It is not trusted until it has been turned into
 * an {@link uk.ac.uwl.lhm.domain.InsuranceDecision}, whose invariants check it.
 *
 * @param outcome approved or denied
 * @param surcharge the surcharge on an approval, or null
 * @param reason the insurer's reason, or null
 * @param decidedAt when the insurer decided
 */
public record InsurerResponse(DecisionStatus outcome, Money surcharge, String reason,
    Instant decidedAt) {
}
