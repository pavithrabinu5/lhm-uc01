package uk.ac.uwl.lhm.treatment;

import java.time.Instant;
import uk.ac.uwl.lhm.domain.CourseId;
import uk.ac.uwl.lhm.domain.EstimateId;
import uk.ac.uwl.lhm.domain.FundingSource;
import uk.ac.uwl.lhm.domain.Money;

/**
 * Returned only when initiation is complete and saved (A1 InitiationConfirmation, message 28).
 *
 * @param courseId the course
 * @param estimateId the agreed estimate version
 * @param funding self-pay or insured
 * @param amount the agreed amount
 * @param surcharge the insurer's surcharge, or null
 * @param confirmedAt when the agreement was recorded
 * @param revision the saved revision of the course
 */
public record InitiationConfirmation(CourseId courseId, EstimateId estimateId,
    FundingSource funding, Money amount, Money surcharge, Instant confirmedAt, int revision) {
}
