package lhm.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lhm.common.Contract;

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
  // Multiplicities 0..1 are single fields, so the upper bounds of inv M_course_contact,
  // M_course_review and M_course_current cannot be exceeded; 0..* is a list.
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
   *   pre snapshotOfCoursePatient: r.reviewedSnapshot.patient = self.patient
   *   post reviewSet: self.review = r
   * </pre>
   *
   * <p>A received printed copy is not re-checked here: the review's own invariant
   * {@code H_onlyAfterPrintedCopy} already refuses to create a review without one.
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

  /**
   * Adds a new estimate version and makes it the current one; earlier versions are kept.
   *
   * <pre>
   * context TreatmentCourse::addEstimate(e : CostEstimate)
   *   pre reviewRecorded: self.review-&gt;notEmpty()
   *   pre noAgreementYet: self.estimates-&gt;forAll(x | x.agreement-&gt;isEmpty())
   *   pre preparedByContact: e.preparedBy = self.contactPractitioner
   *   pre newEstimate: not self.estimates-&gt;includes(e)
   *   post estimateAdded: self.estimates = self.estimates@pre-&gt;including(e)
   *   post becomesCurrent: self.currentEstimate = e
   *   post olderKept: self.estimates@pre-&gt;forAll(old | self.estimates-&gt;includes(old))
   * </pre>
   *
   * <p>Initiation ends with the agreement, so no estimate can be added after one: the agreed
   * estimate must stay current (inv E_agreementOnlyOnCurrent). Every precondition is checked
   * before the course changes, so a refused call leaves the course as it was.
   *
   * @param estimate the new estimate version
   */
  public void addEstimate(CostEstimate estimate) {
    Objects.requireNonNull(estimate, "estimate");
    Contract.require(review != null, "TreatmentCourse::addEstimate pre reviewRecorded");
    Contract.require(estimates.stream().allMatch(e -> e.agreement().isEmpty()),
        "TreatmentCourse::addEstimate pre noAgreementYet");
    Contract.require(estimate.preparedBy().equals(contactPractitioner),
        "TreatmentCourse::addEstimate pre preparedByContact");
    Contract.require(estimate(estimate.id()).isEmpty(),
        "TreatmentCourse::addEstimate pre newEstimate");
    List<CostEstimate> before = List.copyOf(estimates);
    estimates.add(estimate);
    currentEstimate = estimate;
    Contract.ensure(estimates.size() == before.size() + 1 && estimates.contains(estimate),
        "TreatmentCourse::addEstimate post estimateAdded");
    Contract.ensure(currentEstimate == estimate,
        "TreatmentCourse::addEstimate post becomesCurrent");
    Contract.ensure(estimates.containsAll(before), "TreatmentCourse::addEstimate post olderKept");
    checkInvariants();
  }

  /**
   * Records the insurer's decision against the current estimate version.
   *
   * <pre>
   * context TreatmentCourse::recordInsuranceDecision(d : InsuranceDecision)
   *   pre hasCurrentEstimate: self.currentEstimate-&gt;notEmpty()
   *   pre noDecisionYet: self.currentEstimate.decision-&gt;isEmpty()
   *   pre policyOfCoursePatient: d.madeUnder.patient = self.patient
   *   post decisionOnCurrent: self.currentEstimate.decision = d
   *   post estimateUnchanged: self.currentEstimate = self.currentEstimate@pre
   * </pre>
   *
   * @param decision the insurer's decision
   */
  public void recordInsuranceDecision(InsuranceDecision decision) {
    Objects.requireNonNull(decision, "decision");
    Contract.require(currentEstimate != null,
        "TreatmentCourse::recordInsuranceDecision pre hasCurrentEstimate");
    Contract.require(currentEstimate.decision().isEmpty(),
        "TreatmentCourse::recordInsuranceDecision pre noDecisionYet");
    Contract.require(decision.madeUnder().holderId().equals(patient.id()),
        "TreatmentCourse::recordInsuranceDecision pre policyOfCoursePatient");
    CostEstimate currentBefore = currentEstimate;
    currentEstimate.attachDecision(decision);
    Contract.ensure(currentEstimate.decision().orElseThrow() == decision,
        "TreatmentCourse::recordInsuranceDecision post decisionOnCurrent");
    Contract.ensure(currentEstimate == currentBefore,
        "TreatmentCourse::recordInsuranceDecision post estimateUnchanged");
    checkInvariants();
  }

  /**
   * Records the patient's agreement to the current estimate, completing initiation.
   *
   * <pre>
   * context TreatmentCourse::recordAgreement(a : EstimateAgreement)
   *   pre readyForAgreement: self.contactPractitioner-&gt;notEmpty() and self.review-&gt;notEmpty()
   *   pre agreesCurrentEstimate: self.currentEstimate-&gt;notEmpty()
   *                              and self.currentEstimate.agreement-&gt;isEmpty()
   *   pre agreedByCoursePatient: a.agreedBy = self.patient
   *   pre insuredNeedsApproval: a.funding = FundingSource::INSURED implies
   *       (self.currentEstimate.decision-&gt;notEmpty()
   *        and self.currentEstimate.decision.status = DecisionStatus::APPROVED)
   *   post agreementOnCurrent: self.currentEstimate.agreement = a
   *   post initiationSatisfied: self.isInitiationSatisfied()
   * </pre>
   *
   * <p>In Java the agreement names its estimate, so agreesCurrentEstimate also checks that the
   * named estimate is the current one.
   *
   * @param agreement the patient's agreement
   */
  public void recordAgreement(EstimateAgreement agreement) {
    Objects.requireNonNull(agreement, "agreement");
    Contract.require(contactPractitioner != null && review != null,
        "TreatmentCourse::recordAgreement pre readyForAgreement");
    Contract.require(currentEstimate != null && currentEstimate.agreement().isEmpty()
        && currentEstimate.id().equals(agreement.estimateId()),
        "TreatmentCourse::recordAgreement pre agreesCurrentEstimate");
    Contract.require(agreement.agreedBy().equals(patient),
        "TreatmentCourse::recordAgreement pre agreedByCoursePatient");
    Contract.require(EstimateAgreement.insuredNeedsApproval(agreement.funding(),
        currentEstimate.decision().orElse(null)),
        "TreatmentCourse::recordAgreement pre insuredNeedsApproval");
    currentEstimate.attachAgreement(agreement);
    Contract.ensure(currentEstimate.agreement().orElseThrow() == agreement,
        "TreatmentCourse::recordAgreement post agreementOnCurrent");
    Contract.ensure(isInitiationSatisfied(),
        "TreatmentCourse::recordAgreement post initiationSatisfied");
    checkInvariants();
  }

  /**
   * Finds an estimate version of this course.
   *
   * @param estimateId the estimate identifier
   * @return the estimate, if it belongs to this course
   */
  public Optional<CostEstimate> estimate(EstimateId estimateId) {
    return estimates.stream().filter(e -> e.id().equals(estimateId)).findFirst();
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
    for (CostEstimate estimate : estimates) {
      CostEstimate estimateCopy = estimate.copy();
      copy.estimates.add(estimateCopy);
      if (estimate == currentEstimate) {
        copy.currentEstimate = estimateCopy;
      }
    }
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
    Contract.invariant(currentSubsetsEstimates(estimates, currentEstimate),
        "TreatmentCourse::E_currentSubsetsEstimates");
    Contract.invariant(atMostOneAgreedEstimate(estimates),
        "TreatmentCourse::E_atMostOneAgreedEstimate");
    Contract.invariant(agreementOnlyOnCurrent(estimates, currentEstimate),
        "TreatmentCourse::E_agreementOnlyOnCurrent");
    Contract.invariant(estimatesByContact(estimates, contactPractitioner),
        "TreatmentCourse::E_estimatesByContact");
    for (CostEstimate estimate : estimates) {
      estimate.decision().ifPresent(d -> Contract.invariant(
          InsuranceDecision.policyHeldByCoursePatient(d, patient),
          "InsuranceDecision::N_policyHeldByCoursePatient"));
      estimate.agreement().ifPresent(a -> {
        Contract.invariant(EstimateAgreement.agreedByCoursePatient(a, patient),
            "EstimateAgreement::N_agreedByCoursePatient");
        Contract.invariant(EstimateAgreement.insuredNeedsApproval(a.funding(),
            estimate.decision().orElse(null)), "EstimateAgreement::F_insuredNeedsApproval");
      });
    }
  }

  /**
   * OCL {@code inv E_currentSubsetsEstimates:
   * self.currentEstimate->notEmpty() implies self.estimates->includes(self.currentEstimate)}.
   *
   * @param estimates the course's estimates
   * @param current the current estimate, or null
   * @return true when the invariant holds
   */
  static boolean currentSubsetsEstimates(List<CostEstimate> estimates, CostEstimate current) {
    return current == null || estimates.contains(current);
  }

  /**
   * OCL {@code inv E_atMostOneAgreedEstimate:
   * self.estimates->select(e | e.agreement->notEmpty())->size() <= 1}.
   *
   * @param estimates the course's estimates
   * @return true when the invariant holds
   */
  static boolean atMostOneAgreedEstimate(List<CostEstimate> estimates) {
    return estimates.stream().filter(e -> e.agreement().isPresent()).count() <= 1;
  }

  /**
   * OCL {@code inv E_agreementOnlyOnCurrent:
   * self.estimates->forAll(e | e.agreement->notEmpty() implies e = self.currentEstimate)}.
   *
   * @param estimates the course's estimates
   * @param current the current estimate, or null
   * @return true when the invariant holds
   */
  static boolean agreementOnlyOnCurrent(List<CostEstimate> estimates, CostEstimate current) {
    return estimates.stream().allMatch(e -> e.agreement().isEmpty() || e == current);
  }

  /**
   * OCL {@code inv E_estimatesByContact:
   * self.estimates->forAll(e | e.preparedBy = self.contactPractitioner)}.
   *
   * @param estimates the course's estimates
   * @param contact the contact practitioner, or null
   * @return true when the invariant holds
   */
  static boolean estimatesByContact(List<CostEstimate> estimates, Practitioner contact) {
    return estimates.stream().allMatch(e -> e.preparedBy().equals(contact));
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
