package uk.ac.uwl.lhm.clinicaldata;

import java.time.Instant;
import uk.ac.uwl.lhm.domain.CourseId;
import uk.ac.uwl.lhm.domain.RequestChannel;
import uk.ac.uwl.lhm.domain.RequestId;

/** Red-phase stub. @param courseId c @param requestId r @param channel ch @param receivedAt t @param patientName n */
public record InitiationSummary(CourseId courseId, RequestId requestId, RequestChannel channel, Instant receivedAt, String patientName) {
}
