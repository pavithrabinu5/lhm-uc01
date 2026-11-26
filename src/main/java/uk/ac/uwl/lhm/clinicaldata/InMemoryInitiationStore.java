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
public final class InMemoryInitiationStore implements InitiationStore {
  public void addPatient(Patient p) {
    throw new UnsupportedOperationException("not implemented");
  }

  public void addPractitioner(Practitioner p) {
    throw new UnsupportedOperationException("not implemented");
  }

  public void addPolicy(InsurancePolicy p) {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public List<PatientSummary> findPossiblePatients(PatientDetails details) {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public void createInitiation(Patient patient, AppointmentRequest request, TreatmentCourse course) {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public List<InitiationSummary> listUnallocatedRequests() {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public Optional<TreatmentCourse> loadCourse(CourseId courseId) {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public List<Practitioner> listPractitioners() {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public Optional<Practitioner> loadPractitioner(PractitionerId id) {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public Optional<InsurancePolicy> loadPolicy(PolicyId id) {
    throw new UnsupportedOperationException("not implemented");
  }

  @Override
  public void saveCourse(TreatmentCourse course, int expectedRevision) {
    throw new UnsupportedOperationException("not implemented");
  }
}
