package uk.ac.uwl.lhm.insurance;

import java.time.Instant;
import uk.ac.uwl.lhm.domain.DecisionStatus;
import uk.ac.uwl.lhm.domain.Money;

/** Red-phase stub. @param outcome o @param surcharge s @param reason r @param decidedAt d */
public record InsurerResponse(DecisionStatus outcome, Money surcharge, String reason, Instant decidedAt) {
}
