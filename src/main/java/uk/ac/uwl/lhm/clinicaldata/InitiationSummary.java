package uk.ac.uwl.lhm.clinicaldata;

import java.time.Instant;
import uk.ac.uwl.lhm.domain.CourseId;
import uk.ac.uwl.lhm.domain.RequestChannel;
import uk.ac.uwl.lhm.domain.RequestId;

/**
 * One line of the receptionist's list of requests that still need a practitioner.
 *
 * @param courseId the course created for the request
 * @param requestId the request
 * @param channel online or walk-in
 * @param receivedAt when the request arrived
 * @param patientName the patient's name for display
 */
public record InitiationSummary(CourseId courseId, RequestId requestId, RequestChannel channel,
    Instant receivedAt, String patientName) {
}
