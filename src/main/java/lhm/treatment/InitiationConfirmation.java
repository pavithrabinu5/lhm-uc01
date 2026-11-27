package lhm.treatment;

import java.time.Instant;
import lhm.domain.CourseId;
import lhm.domain.EstimateId;
import lhm.domain.FundingSource;
import lhm.domain.Money;

/**
 * Returned only when initiation is complete and saved (A1 InitiationConfirmation, message 28).
 *
 * @param courseId the course
 * @param estimateId the agreed estimate version
 * @param funding self-pay or insured
 * @param amount the agreed amount
 * @param surcharge the surcharge of the insurer's approval for an insured agreement; null for a
 *     self-pay agreement or when the approval has none
 * @param confirmedAt when the agreement was recorded
 * @param revision the saved revision of the course
 */
public record InitiationConfirmation(CourseId courseId, EstimateId estimateId,
    FundingSource funding, Money amount, Money surcharge, Instant confirmedAt, int revision) {
}
