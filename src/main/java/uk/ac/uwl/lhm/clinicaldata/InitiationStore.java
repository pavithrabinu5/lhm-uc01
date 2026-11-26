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

/**
 * Provided interface of the Clinical Data component for initiation data (A1 InitiationStore).
 * It hides the storage technology. Look-ups return {@link Optional} so that "not found" is
 * explicit, a refinement of the A1 signatures recorded in the design-to-code log.
 */
public interface InitiationStore {

  /**
   * Finds registered patients who may be the person described (A1 2.2).
   *
   * @param details the details given with a new request
   * @return minimal references to possible matches, empty when none
   */
  List<PatientSummary> findPossiblePatients(PatientDetails details);

  /**
   * Stores a new patient, request and course together, all or nothing.
   *
   * @param patient the new patient
   * @param request the request
   * @param course the course created for it
   * @throws uk.ac.uwl.lhm.common.ContractViolation if an identity or multiplicity invariant would
   *     break
   * @throws StoreUnavailableException if the write cannot be confirmed
   */
  void createInitiation(Patient patient, AppointmentRequest request, TreatmentCourse course);

  /**
   * Lists courses still waiting for a contact practitioner, oldest request first.
   *
   * @return the waiting requests
   */
  List<InitiationSummary> listUnallocatedRequests();

  /**
   * Loads a course for change. The caller receives its own copy at the stored revision.
   *
   * @param courseId the course
   * @return a copy of the course, or empty if it does not exist
   */
  Optional<TreatmentCourse> loadCourse(CourseId courseId);

  /**
   * Lists the practitioner directory.
   *
   * @return all practitioners
   */
  List<Practitioner> listPractitioners();

  /**
   * Loads one practitioner.
   *
   * @param practitionerId the practitioner
   * @return the practitioner, or empty if unknown
   */
  Optional<Practitioner> loadPractitioner(PractitionerId practitionerId);

  /**
   * Loads an insurance policy (policy records are kept with clinical data, A1 5.3).
   *
   * @param policyId the policy
   * @return the policy, or empty if unknown
   */
  Optional<InsurancePolicy> loadPolicy(PolicyId policyId);

  /**
   * Saves a changed course only if nobody has saved it since it was loaded.
   *
   * <pre>
   * context InitiationStore::saveCourse(course : TreatmentCourse, expectedRevision : Integer)
   *   pre revisionMatches: course.revision = expectedRevision
   *   post revisionAdvanced: course.revision = expectedRevision + 1
   * </pre>
   *
   * @param course the changed course
   * @param expectedRevision the revision the course was loaded at
   * @throws ConcurrentUpdateException if the stored revision differs
   * @throws uk.ac.uwl.lhm.common.ContractViolation if the new state breaks an invariant
   * @throws StoreUnavailableException if the write cannot be confirmed
   */
  void saveCourse(TreatmentCourse course, int expectedRevision);
}
