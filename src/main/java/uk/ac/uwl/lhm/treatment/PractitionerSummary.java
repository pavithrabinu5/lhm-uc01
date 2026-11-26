package uk.ac.uwl.lhm.treatment;

import uk.ac.uwl.lhm.domain.PractitionerId;

/**
 * One entry of the practitioner directory shown to the receptionist (A1 PractitionerSummary).
 *
 * @param practitionerId the practitioner
 * @param displayName the name shown
 */
public record PractitionerSummary(PractitionerId practitionerId, String displayName) {
}
