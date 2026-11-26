package uk.ac.uwl.lhm.treatment;

import uk.ac.uwl.lhm.domain.CourseId;
import uk.ac.uwl.lhm.domain.PatientId;
import uk.ac.uwl.lhm.domain.RequestId;

/**
 * What a new request returns (A1 InitiationReference): the identifiers created for it.
 *
 * @param courseId the new treatment course
 * @param requestId the recorded request
 * @param patientId the new patient
 */
public record InitiationReference(CourseId courseId, RequestId requestId, PatientId patientId) {
}
