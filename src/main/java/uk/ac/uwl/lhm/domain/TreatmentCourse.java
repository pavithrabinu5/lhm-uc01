package uk.ac.uwl.lhm.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import uk.ac.uwl.lhm.common.Contract;

/**
 * The arrangement that comes out of a new patient's request (A1 TreatmentCourse). It is the
 * aggregate root of the initiation: every change goes through its operations, which check the
 * OCL preconditions first, change the state, then check the postconditions and the course
 * invariants. There are no public setters, so a course cannot be pushed into a state the model
 * forbids.
 */
public final class TreatmentCourse {

  private final CourseId id;
  private final Instant begunAt;
  private final int revision;
  private final Patient patient;
  private final AppointmentRequest appointmentRequest;
  private Practitioner contactPractitioner;
  private HistoryReview review;
  private final List<CostEstimate> estimates = new ArrayList<>();
  private CostEstimate currentEstimate;

  /**
   * Creates a course for a new request at revision 0.
   *
   * @param id the course identifier
   * @param begunAt when the course began
   * @param patient the patient (multiplicity 1)
   * @param appointmentRequest the request that started the course (multiplicity 1)
   */
  public TreatmentCourse(CourseId id, Instant begunAt, Patient patient,
      AppointmentRequest appointmentRequest) {
    this(id, begunAt, 0, patient, appointmentRequest);
  }

  private TreatmentCourse(CourseId id, Instant begunAt, int revision, Patient patient,
      AppointmentRequest appointmentRequest) {
    this.id = Objects.requireNonNull(id, "id");
    this.begunAt = Objects.requireNonNull(begunAt, "begunAt");
    Contract.invariant(patient != null, "TreatmentCourse::M_course_patient");
    Contract.invariant(appointmentRequest != null, "TreatmentCourse::M_course_request");
    this.revision = revision;
    this.patient = patient;
    this.appointmentRequest = appointmentRequest;
    checkInvariants();
  }

  // ------------------------------------------------------------------ operations (A1)

  /**
   * Records the contact practitioner chosen through LHM's allocation process.
   *
   * <pre>
   * context TreatmentCourse::allocateContact(p : Practitioner)
   *   pre noContactYet: self.contactPractitioner-&gt;isEmpty()
   *   post contactSet: self.contactPractitioner = p
   * </pre>
   *
   * @param practitioner the practitioner to allocate
   */
  public void allocateContact(Practitioner practitioner) {
    Objects.requireNonNull(practitioner, "practitioner");
    Contract.require(contactPractitioner == null,
        "TreatmentCourse::allocateContact pre noContactYet");
    contactPractitioner = practitioner;
    Contract.ensure(practitioner.equals(contactPractitioner),
        "TreatmentCourse::allocateContact post contactSet");
    checkInvariants();
  }

  /**
   * Records the contact practitioner's review of the printed history.
   *
   * <pre>
   * context TreatmentCourse::recordReview(r : HistoryReview)
   *   pre contactAllocated: self.contactPractitioner-&gt;notEmpty()
   *   pre noReviewYet: self.review-&gt;isEmpty()
   *   pre reviewerIsContact: r.reviewedBy = self.contactPractitioner
   *   pre copyReceived: r.printedCopyReceived = true
   *   pre snapshotOfCoursePatient: r.reviewedSnapshot.patient = self.patient
   *   post reviewSet: self.review = r
   * </pre>
   *
   * @param newReview the review to record
   */
  public void recordReview(HistoryReview newReview) {
    Objects.requireNonNull(newReview, "review");
    Contract.require(contactPractitioner != null,
        "TreatmentCourse::recordReview pre contactAllocated");
    Contract.require(review == null, "TreatmentCourse::recordReview pre noReviewYet");
    Contract.require(newReview.reviewedBy().equals(contactPractitioner),
        "TreatmentCourse::recordReview pre reviewerIsContact");
    Contract.require(newReview.printedCopyReceived(),
        "TreatmentCourse::recordReview pre copyReceived");
    Contract.require(newReview.reviewedSnapshot().patientId().equals(patient.id()),
        "TreatmentCourse::recordReview pre snapshotOfCoursePatient");
    review = newReview;
    Contract.ensure(review == newReview, "TreatmentCourse::recordReview post reviewSet");
    checkInvariants();
  }

  /**
   * OCL query {@code isInitiationSatisfied()}: a contact is allocated, a review of a received
   * printout is saved, and the current estimate has been agreed.
   *
   * @return true when initiation can be confirmed
   */
  public boolean isInitiationSatisfied() {
    return contactPractitioner != null && review != null && review.printedCopyReceived()
        && currentEstimate != null && currentEstimate.agreement().isPresent();
  }

  /** Red-phase stub. @param e estimate */
  public void addEstimate(CostEstimate e) {
    throw new UnsupportedOperationException("not implemented");
  }

  /** Red-phase stub. @param d decision */
  public void recordInsuranceDecision(InsuranceDecision d) {
    throw new UnsupportedOperationException("not implemented");
  }

  /** Red-phase stub. @param a agreement */
  public void recordAgreement(EstimateAgreement a) {
    throw new UnsupportedOperationException("not implemented");
  }

  /** Red-phase stub. @param id id @return estimate */
  public Optional<CostEstimate> estimate(EstimateId id) {
    throw new UnsupportedOperationException("not implemented");
  }

  static boolean currentSubsetsEstimates(List<CostEstimate> all, CostEstimate current) {
    throw new UnsupportedOperationException("not implemented");
  }

  static boolean estimatesByContact(List<CostEstimate> all, Practitioner contact) {
    throw new UnsupportedOperationException("not implemented");
  }

  static boolean atMostOneAgreedEstimate(List<CostEstimate> all) {
    throw new UnsupportedOperationException("not implemented");
  }

  static boolean agreementOnlyOnCurrent(List<CostEstimate> all, CostEstimate current) {
    throw new UnsupportedOperationException("not implemented");
  }

  // ------------------------------------------------------------------ copies and revisions

  /**
   * Returns an independent copy, so that a store can hand out a course without sharing state.
   *
   * @return a copy at the same revision
   */
  public TreatmentCourse copy() {
    return withRevision(revision);
  }

  /**
   * Returns a copy at another revision. Used by the store when a save is accepted.
   *
   * @param newRevision the revision of the copy
   * @return the copy
   */
  public TreatmentCourse withRevision(int newRevision) {
    Contract.invariant(newRevision >= 0, "TreatmentCourse::I_revisionNotNegative");
    TreatmentCourse copy =
        new TreatmentCourse(id, begunAt, newRevision, patient, appointmentRequest);
    copy.contactPractitioner = contactPractitioner;
    copy.review = review;
    copy.estimates.addAll(estimates);
    copy.currentEstimate = currentEstimate;
    copy.checkInvariants();
    return copy;
  }

  // ------------------------------------------------------------------ invariants

  /**
   * Checks every invariant whose context is TreatmentCourse and that can be decided from the
   * course alone. Invariants that count over all courses (allInstances) are checked by the
   * store's model audit.
   */
  public void checkInvariants() {
    Contract.invariant(revision >= 0, "TreatmentCourse::I_revisionNotNegative");
    Contract.invariant(appointmentRequest.patient().equals(patient),
        "TreatmentCourse::N_requestSamePatient");
    Contract.invariant(reviewedSnapshotSamePatient(review, patient),
        "TreatmentCourse::N_reviewedSnapshotSamePatient");
    Contract.invariant(reviewByContact(review, contactPractitioner),
        "TreatmentCourse::H_reviewByContact");
  }

  /**
   * OCL {@code inv N_reviewedSnapshotSamePatient:
   * self.review->notEmpty() implies self.review.reviewedSnapshot.patient = self.patient}.
   *
   * @param review the course's review, or null
   * @param patient the course's patient
   * @return true when the invariant holds
   */
  static boolean reviewedSnapshotSamePatient(HistoryReview review, Patient patient) {
    return review == null || review.reviewedSnapshot().patientId().equals(patient.id());
  }

  /**
   * OCL {@code inv H_reviewByContact:
   * self.review->notEmpty() implies self.review.reviewedBy = self.contactPractitioner}.
   *
   * @param review the course's review, or null
   * @param contact the course's contact practitioner, or null
   * @return true when the invariant holds
   */
  static boolean reviewByContact(HistoryReview review, Practitioner contact) {
    return review == null || review.reviewedBy().equals(contact);
  }

  // ------------------------------------------------------------------ queries

  /**
   * Returns the course identifier.
   *
   * @return the identifier
   */
  public CourseId id() {
    return id;
  }

  /**
   * Returns when the course began.
   *
   * @return the start time
   */
  public Instant begunAt() {
    return begunAt;
  }

  /**
   * Returns the revision the course was loaded at; a save must quote it.
   *
   * @return the revision number
   */
  public int revision() {
    return revision;
  }

  /**
   * Returns the patient.
   *
   * @return the patient
   */
  public Patient patient() {
    return patient;
  }

  /**
   * Returns the request that started the course.
   *
   * @return the request
   */
  public AppointmentRequest appointmentRequest() {
    return appointmentRequest;
  }

  /**
   * Returns the contact practitioner (multiplicity 0..1).
   *
   * @return the contact, if allocated
   */
  public Optional<Practitioner> contactPractitioner() {
    return Optional.ofNullable(contactPractitioner);
  }

  /**
   * Returns the history review (multiplicity 0..1).
   *
   * @return the review, if recorded
   */
  public Optional<HistoryReview> review() {
    return Optional.ofNullable(review);
  }

  /**
   * Returns every estimate version, oldest first (multiplicity 0..*, read-only).
   *
   * @return the estimates
   */
  public List<CostEstimate> estimates() {
    return List.copyOf(estimates);
  }

  /**
   * Returns the current estimate (multiplicity 0..1).
   *
   * @return the current estimate, if any
   */
  public Optional<CostEstimate> currentEstimate() {
    return Optional.ofNullable(currentEstimate);
  }
}
