package uk.ac.uwl.lhm.clinicaldata;

import java.util.List;
import java.util.Optional;
import uk.ac.uwl.lhm.domain.AppointmentRequest;
import uk.ac.uwl.lhm.domain.CourseId;
import uk.ac.uwl.lhm.domain.InsurancePolicy;
import uk.ac.uwl.lhm.domain.Patient;
import uk.ac.uwl.lhm.domain.PatientDetails;
import uk.ac.uwl.lhm.domain.PolicyId;
import uk.ac.uwl.lhm.domain.Practitioner;
import uk.ac.uwl.lhm.domain.PractitionerId;
import uk.ac.uwl.lhm.domain.TreatmentCourse;

/** Red-phase stub. */
public interface InitiationStore {
  List<PatientSummary> findPossiblePatients(PatientDetails details);

  void createInitiation(Patient patient, AppointmentRequest request, TreatmentCourse course);

  List<InitiationSummary> listUnallocatedRequests();

  Optional<TreatmentCourse> loadCourse(CourseId courseId);

  List<Practitioner> listPractitioners();

  Optional<Practitioner> loadPractitioner(PractitionerId id);

  Optional<InsurancePolicy> loadPolicy(PolicyId id);

  void saveCourse(TreatmentCourse course, int expectedRevision);
}
