package lhm.treatment;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import lhm.clinicaldata.ConcurrentUpdateException;
import lhm.clinicaldata.HistoryStore;
import lhm.clinicaldata.InitiationStore;
import lhm.clinicaldata.InitiationSummary;
import lhm.clinicaldata.PatientSummary;
import lhm.clinicaldata.StoreUnavailableException;
import lhm.common.Contract;
import lhm.common.ContractViolation;
import lhm.common.ErrorCode;
import lhm.common.IdSource;
import lhm.common.Result;
import lhm.domain.AgreementId;
import lhm.domain.AppointmentRequest;
import lhm.domain.CostEstimate;
import lhm.domain.CourseId;
import lhm.domain.DecisionStatus;
import lhm.domain.EstimateAgreement;
import lhm.domain.EstimateId;
import lhm.domain.FundingSource;
import lhm.domain.HistoryReview;
import lhm.domain.HistorySnapshot;
import lhm.domain.InsuranceDecision;
import lhm.domain.InsurancePolicy;
import lhm.domain.Money;
import lhm.domain.Patient;
import lhm.domain.PatientDetails;
import lhm.domain.PatientId;
import lhm.domain.PolicyId;
import lhm.domain.Practitioner;
import lhm.domain.PractitionerId;
import lhm.domain.RequestChannel;
import lhm.domain.RequestId;
import lhm.domain.ReviewId;
import lhm.domain.SnapshotId;
import lhm.domain.TreatmentCourse;
import lhm.history.HistoryOperations;
import lhm.insurance.InsuranceGateway;
import lhm.staffaccess.AccessDeniedException;
import lhm.staffaccess.CallerContext;
import lhm.staffaccess.InitiationAction;
import lhm.staffaccess.StaffAccessPolicy;
import lhm.staffaccess.StaffRole;

/**
 * The system class of UC01 (A1 LHMPracticeManagementSystem). It coordinates the use case: each
 * operation checks the caller's authority, loads the course, asks the domain objects to change
 * (they enforce the OCL preconditions and invariants), saves against the loaded revision and
 * then checks the OCL postconditions of the system operation.
 *
 * <p>It depends only on interfaces (A1 roles {@code -store}, {@code -historyStore},
 * {@code -history}, {@code -access}, {@code -insurance}), so storage, printing, document access
 * and insurers can be replaced without changing this class.
 */
public final class LHMPracticeManagementSystem implements InitiationOperations {

  private static final String SYSTEM = "LHMPracticeManagementSystem::";

  private final InitiationStore store;
  private final HistoryStore historyStore;
  private final HistoryOperations history;
  private final StaffAccessPolicy access;
  private final InsuranceGateway insurance;
  private final Clock clock;
  private final IdSource ids;

  /**
   * Creates the system with its five required interfaces.
   *
   * @param store initiation data (Clinical Data)
   * @param historyStore history data (Clinical Data)
   * @param history the history service (History Reporting)
   * @param access the staff access policy (Staff Access)
   * @param insurance the insurer gateway (Insurance Management)
   * @param clock the time source
   * @param ids the identifier source
   */
  public LHMPracticeManagementSystem(InitiationStore store, HistoryStore historyStore,
      HistoryOperations history, StaffAccessPolicy access, InsuranceGateway insurance,
      Clock clock, IdSource ids) {
    this.store = Objects.requireNonNull(store, "store");
    this.historyStore = Objects.requireNonNull(historyStore, "historyStore");
    this.history = Objects.requireNonNull(history, "history");
    this.access = Objects.requireNonNull(access, "access");
    this.insurance = Objects.requireNonNull(insurance, "insurance");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.ids = Objects.requireNonNull(ids, "ids");
  }

  // ------------------------------------------------------------------ intake (A1 1-4)

  @Override
  public Result<InitiationReference> requestInitialTreatment(PatientDetails details,
      RequestChannel channel, CallerContext caller) {
    Objects.requireNonNull(details, "details");
    Objects.requireNonNull(channel, "channel");
    Objects.requireNonNull(caller, "caller");
    if (channel == RequestChannel.WALK_IN) {
      Optional<Result<InitiationReference>> denied =
          checkPermission(caller, InitiationAction.REQUEST_WALK_IN, null);
      if (denied.isPresent()) {
        return denied.get();
      }
    }
    if (!details.isComplete()) {
      return Result.failure(ErrorCode.INVALID_INPUT,
          SYSTEM + "requestInitialTreatment pre detailsComplete");
    }
    if (details.dateOfBirth().isAfter(LocalDate.now(clock))) {
      return Result.failure(ErrorCode.INVALID_INPUT, "date of birth is in the future");
    }
    Result<List<PatientSummary>> matches = read(() -> store.findPossiblePatients(details));
    if (matches.isFailure()) {
      return Result.failure(matches.error(), matches.detail());
    }
    if (!matches.value().isEmpty()) {
      return Result.failure(ErrorCode.POSSIBLE_DUPLICATE,
          "possible existing patient: an identity check is needed before continuing");
    }
    Patient patient = new Patient(new PatientId(ids.next("P")), details);
    AppointmentRequest request = new AppointmentRequest(new RequestId(ids.next("REQ")),
        clock.instant(), channel, patient);
    TreatmentCourse course =
        new TreatmentCourse(new CourseId(ids.next("C")), clock.instant(), patient, request);
    try {
      store.createInitiation(patient, request, course);
    } catch (ContractViolation v) {
      Contract.ensure(store.loadCourse(course.id()).isEmpty(),
          SYSTEM + "requestInitialTreatment post failureCreatesNothing");
      return Result.failure(v);
    } catch (StoreUnavailableException e) {
      return Result.failure(ErrorCode.SAVE_UNCONFIRMED, e.getMessage());
    }
    Contract.ensure(channel != RequestChannel.WALK_IN
        || caller.role() == StaffRole.RECEPTIONIST,
        SYSTEM + "requestInitialTreatment post walkInByReceptionist");
    Contract.ensure(store.findPossiblePatients(details).size() == 1,
        SYSTEM + "requestInitialTreatment post newPatientNoDuplicate");
    Contract.ensure(store.loadCourse(course.id()).isPresent(),
        SYSTEM + "requestInitialTreatment post courseCreated");
    return Result.success(new InitiationReference(course.id(), request.id(), patient.id()));
  }

  // ------------------------------------------------------------------ allocation (A1 4-5)

  @Override
  public Result<List<InitiationSummary>> listRequestsForAllocation(CallerContext caller) {
    Optional<Result<List<InitiationSummary>>> denied =
        checkPermission(caller, InitiationAction.LIST_REQUESTS, null);
    return denied.orElseGet(() -> read(store::listUnallocatedRequests));
  }

  @Override
  public Result<InitiationView> getInitiationDetails(CourseId courseId, CallerContext caller) {
    Optional<Result<InitiationView>> denied =
        checkPermission(caller, InitiationAction.VIEW_COURSE, courseId);
    if (denied.isPresent()) {
      return denied.get();
    }
    Result<Optional<TreatmentCourse>> loaded = read(() -> store.loadCourse(courseId));
    if (loaded.isFailure()) {
      return Result.failure(loaded.error(), loaded.detail());
    }
    return loaded.value().map(c -> Result.success(InitiationView.of(c)))
        .orElseGet(() -> notFound("course " + courseId));
  }

  @Override
  public Result<List<PractitionerSummary>> listPractitioners(CallerContext caller) {
    Optional<Result<List<PractitionerSummary>>> denied =
        checkPermission(caller, InitiationAction.LIST_PRACTITIONERS, null);
    return denied.orElseGet(() -> read(() -> store.listPractitioners().stream()
        .map(p -> new PractitionerSummary(p.id(), p.displayName())).toList()));
  }

  @Override
  public Result<InitiationView> allocatePractitioner(CourseId courseId,
      PractitionerId practitionerId, CallerContext caller) {
    Result<TreatmentCourse> result = change(courseId, caller,
        InitiationAction.ALLOCATE_PRACTITIONER, "allocatePractitioner",
        "failureChangesNothing", course -> {
          Optional<Practitioner> practitioner = store.loadPractitioner(practitionerId);
          if (practitioner.isEmpty()) {
            return Result.failure(ErrorCode.NOT_FOUND,
                SYSTEM + "allocatePractitioner pre practitionerExists");
          }
          course.allocateContact(practitioner.get());
          return Result.success(course);
        });
    if (result.isFailure()) {
      return Result.failure(result.error(), result.detail());
    }
    TreatmentCourse saved = reload(courseId);
    Contract.ensure(saved.contactPractitioner().map(p -> p.id().equals(practitionerId))
        .orElse(false), SYSTEM + "allocatePractitioner post allocatedOnSuccess");
    Contract.ensure(caller.role() == StaffRole.RECEPTIONIST,
        SYSTEM + "allocatePractitioner post onlyReceptionistSucceeds");
    return Result.success(InitiationView.of(saved));
  }

  // ------------------------------------------------------------------ history (A1 6-10)

  @Override
  public Result<HistorySnapshot> printPatientHistory(CourseId courseId, CallerContext caller) {
    Optional<Result<HistorySnapshot>> denied =
        checkPermission(caller, InitiationAction.PRINT_HISTORY, courseId);
    if (denied.isPresent()) {
      return denied.get();
    }
    Result<Optional<TreatmentCourse>> loaded = read(() -> store.loadCourse(courseId));
    if (loaded.isFailure()) {
      return Result.failure(loaded.error(), loaded.detail());
    }
    Optional<TreatmentCourse> course = loaded.value();
    if (course.isEmpty()) {
      return Result.failure(ErrorCode.NOT_FOUND, SYSTEM + "printPatientHistory pre courseExists");
    }
    Result<HistorySnapshot> printed = history.printPatientHistory(course.get().patient().id());
    if (printed.isSuccess()) {
      Contract.ensure(historyStore.loadSnapshot(printed.value().id()).isPresent(),
          SYSTEM + "printPatientHistory post snapshotSavedOnSuccess");
    }
    return printed;
  }

  @Override
  public Result<HistoryReview> recordHistoryReview(CourseId courseId, SnapshotId snapshotId,
      String findings, String limitations, boolean printedCopyReceived, CallerContext caller) {
    Result<HistoryReview> result = change(courseId, caller, InitiationAction.RECORD_REVIEW,
        "recordHistoryReview", "failureChangesNothing", course -> {
          Optional<HistorySnapshot> snapshot = historyStore.loadSnapshot(snapshotId);
          if (snapshot.isEmpty()) {
            return notFound("snapshot " + snapshotId);
          }
          HistoryReview review = new HistoryReview(new ReviewId(ids.next("R")), clock.instant(),
              findings, limitations, printedCopyReceived, snapshot.get(),
              course.contactPractitioner().orElseThrow());
          course.recordReview(review);
          return Result.success(review);
        });
    if (result.isSuccess()) {
      HistoryReview saved = reload(courseId).review().orElseThrow();
      Contract.ensure(saved.reviewedSnapshot().id().equals(snapshotId)
          && saved.findings().equals(result.value().findings()),
          SYSTEM + "recordHistoryReview post reviewOfThatSnapshot");
      Contract.ensure(printedCopyReceived, SYSTEM + "recordHistoryReview post receivedCopyOnly");
    }
    return result;
  }

  // ------------------------------------------------------------------ estimate (A1 11-12)

  @Override
  public Result<CostEstimate> recordInitialEstimate(CourseId courseId, String proposedServices,
      Money amount, CallerContext caller) {
    if (amount == null || !amount.isPositive()) {
      return Result.failure(ErrorCode.INVALID_INPUT, "the amount must be above zero");
    }
    if (proposedServices == null || proposedServices.isBlank()) {
      return Result.failure(ErrorCode.INVALID_INPUT, "the proposed services must be described");
    }
    Result<CostEstimate> result = change(courseId, caller, InitiationAction.RECORD_ESTIMATE,
        "recordInitialEstimate", "failureChangesNothing", course -> {
          CostEstimate estimate = new CostEstimate(new EstimateId(ids.next("E")),
              clock.instant(), proposedServices, amount,
              course.contactPractitioner().orElseThrow());
          course.addEstimate(estimate);
          return Result.success(estimate);
        });
    if (result.isSuccess()) {
      TreatmentCourse saved = reload(courseId);
      CostEstimate current = saved.currentEstimate().orElseThrow();
      Contract.ensure(current.id().equals(result.value().id())
          && current.amount().equals(amount)
          && current.proposedServices().equals(proposedServices),
          SYSTEM + "recordInitialEstimate post addedOnSuccess");
      Contract.ensure(current.preparedBy().id().value().equals(caller.staffId()),
          SYSTEM + "recordInitialEstimate post contactOnly");
      Contract.ensure(amount.isPositive(), SYSTEM + "recordInitialEstimate post validAmount");
    }
    return result;
  }

  // ------------------------------------------------------------------ insurance (A1 12.1-12.4)

  @Override
  public Result<InsuranceDecision> requestInsuranceApproval(CourseId courseId,
      EstimateId estimateId, PolicyId policyId, CallerContext caller) {
    Result<InsuranceDecision> result = change(courseId, caller,
        InitiationAction.REQUEST_APPROVAL, "requestInsuranceApproval",
        "failureRecordsNoDecision", course -> {
          Optional<CostEstimate> estimate = course.estimate(estimateId);
          if (estimate.isEmpty()) {
            return notFound("estimate " + estimateId);
          }
          if (course.currentEstimate().orElseThrow() != estimate.get()) {
            return Result.failure(ErrorCode.RULE_VIOLATED,
                "estimate " + estimateId + " is not the current version");
          }
          if (estimate.get().agreement().isPresent()) {
            // initiation ended with the agreement; the insurer is asked only before it (A1 12.1)
            return Result.failure(ErrorCode.RULE_VIOLATED,
                "estimate " + estimateId + " is already agreed");
          }
          Optional<InsurancePolicy> policy = store.loadPolicy(policyId);
          if (policy.isEmpty()) {
            return notFound("policy " + policyId);
          }
          if (!policy.get().holderId().equals(course.patient().id())) {
            return Result.failure(ErrorCode.RULE_VIOLATED,
                "TreatmentCourse::recordInsuranceDecision pre policyOfCoursePatient");
          }
          if (estimate.get().decision().isPresent()) {
            return Result.failure(ErrorCode.RULE_VIOLATED,
                "TreatmentCourse::recordInsuranceDecision pre noDecisionYet");
          }
          Result<InsuranceDecision> decision =
              insurance.requestApproval(policy.get(), estimate.get());
          if (decision.isSuccess()) {
            course.recordInsuranceDecision(decision.value());
          }
          return decision;
        });
    if (result.isSuccess()) {
      CostEstimate current = reload(courseId).currentEstimate().orElseThrow();
      Contract.ensure(current.id().equals(estimateId)
          && current.decision().map(d -> d.madeUnder().id().equals(policyId)).orElse(false),
          SYSTEM + "requestInsuranceApproval post decisionForThatEstimate");
    }
    return result;
  }

  // ------------------------------------------------------------------ agreement (A1 13-14)

  @Override
  public Result<InitiationConfirmation> recordEstimateAgreement(CourseId courseId,
      EstimateId estimateId, FundingSource funding, CallerContext caller) {
    Objects.requireNonNull(funding, "funding");
    Result<CostEstimate> agreed = change(courseId, caller, InitiationAction.RECORD_AGREEMENT,
        "recordEstimateAgreement", "failureChangesNothing", course -> {
          Optional<CostEstimate> estimate = course.estimate(estimateId);
          if (estimate.isEmpty()) {
            return notFound("estimate " + estimateId);
          }
          EstimateAgreement agreement = new EstimateAgreement(new AgreementId(ids.next("A")),
              clock.instant(), estimate.get(), course.patient(),
              course.contactPractitioner().orElseThrow(), funding);
          course.recordAgreement(agreement);
          return Result.success(estimate.get());
        });
    if (agreed.isFailure()) {
      return Result.failure(agreed.error(), agreed.detail());
    }
    TreatmentCourse saved = reload(courseId);
    CostEstimate current = saved.currentEstimate().orElseThrow();
    Contract.ensure(saved.isInitiationSatisfied(),
        SYSTEM + "recordEstimateAgreement post confirmedOnlyWhenSatisfied");
    Contract.ensure(current.id().equals(estimateId)
        && current.agreement().map(a -> a.funding() == funding).orElse(false),
        SYSTEM + "recordEstimateAgreement post agreedTheCurrentEstimate");
    Contract.ensure(funding != FundingSource.INSURED
        || current.decision().map(d -> d.status() == DecisionStatus.APPROVED).orElse(false),
        SYSTEM + "recordEstimateAgreement post insuredOnlyIfApproved");
    EstimateAgreement agreement = current.agreement().orElseThrow();
    // A surcharge belongs to the insurer's approval, so it applies only to an insured agreement.
    Money surcharge = funding == FundingSource.INSURED
        ? current.decision().flatMap(InsuranceDecision::surcharge).orElse(null) : null;
    return Result.success(new InitiationConfirmation(courseId, current.id(), funding,
        current.amount(), surcharge, agreement.recordedAt(), saved.revision()));
  }

  // ------------------------------------------------------------------ shared steps

  /**
   * One change to a course, run inside {@link #change}.
   */
  @FunctionalInterface
  private interface CourseChange<T> {
    Result<T> apply(TreatmentCourse course);
  }

  /**
   * The common shape of every operation that changes a course: authority, load, change, save
   * against the loaded revision. A broken OCL precondition or invariant becomes a RULE_VIOLATED
   * failure. On any failure other than an unconfirmed save, the stored course must be unchanged
   * (the system operation's failure postcondition), and this is checked.
   */
  private <T> Result<T> change(CourseId courseId, CallerContext caller, InitiationAction action,
      String operation, String failurePost, CourseChange<T> change) {
    Objects.requireNonNull(courseId, "courseId");
    Optional<Result<T>> denied = checkPermission(caller, action, courseId);
    if (denied.isPresent()) {
      return denied.get();
    }
    Result<TreatmentCourse> loaded = loadExisting(courseId, operation);
    if (loaded.isFailure()) {
      return Result.failure(loaded.error(), loaded.detail());
    }
    TreatmentCourse course = loaded.value();
    int loadedRevision = course.revision();
    Result<T> outcome;
    try {
      outcome = change.apply(course);
    } catch (ContractViolation v) {
      outcome = Result.failure(v);
    } catch (StoreUnavailableException e) {
      // a lookup inside the change failed before anything was saved (A1 5.1)
      return Result.failure(ErrorCode.RETRIEVAL_FAILED, e.getMessage());
    }
    if (outcome.isSuccess()) {
      outcome = save(course, loadedRevision, outcome);
      if (outcome.isSuccess() || outcome.error() == ErrorCode.SAVE_UNCONFIRMED) {
        return outcome;
      }
    }
    if (outcome.error() != ErrorCode.CONFLICT) {
      Contract.ensure(reload(courseId).revision() == loadedRevision,
          SYSTEM + operation + " post " + failurePost);
    }
    return outcome;
  }

  /**
   * Loads the course a change applies to: a failed read is RETRIEVAL_FAILED and a missing course
   * is NOT_FOUND under the operation's {@code pre courseExists}.
   */
  private Result<TreatmentCourse> loadExisting(CourseId courseId, String operation) {
    Result<Optional<TreatmentCourse>> found = read(() -> store.loadCourse(courseId));
    if (found.isFailure()) {
      return Result.failure(found.error(), found.detail());
    }
    return found.value().map(Result::success).orElseGet(() ->
        Result.failure(ErrorCode.NOT_FOUND, SYSTEM + operation + " pre courseExists"));
  }

  /**
   * Saves a changed course against the revision it was loaded at. Returns the outcome
   * unchanged on success, CONFLICT if another session saved first, RULE_VIOLATED if the store's
   * audit refuses the course, or SAVE_UNCONFIRMED if the outcome of the write is unknown.
   */
  private <T> Result<T> save(TreatmentCourse course, int loadedRevision, Result<T> outcome) {
    try {
      store.saveCourse(course, loadedRevision);
      return outcome;
    } catch (ConcurrentUpdateException e) {
      return Result.failure(ErrorCode.CONFLICT,
          "the course was changed by another session; reload and try again");
    } catch (ContractViolation v) {
      return Result.failure(v);
    } catch (StoreUnavailableException e) {
      return Result.failure(ErrorCode.SAVE_UNCONFIRMED, e.getMessage());
    }
  }

  private <T> Optional<Result<T>> checkPermission(CallerContext caller, InitiationAction action,
      CourseId courseId) {
    try {
      access.requirePermission(Objects.requireNonNull(caller, "caller"), action, courseId);
      return Optional.empty();
    } catch (AccessDeniedException e) {
      return Optional.of(Result.failure(ErrorCode.NOT_AUTHORISED, e.getMessage()));
    } catch (StoreUnavailableException e) {
      // the contact-practitioner check reads the course from the store
      return Optional.of(Result.failure(ErrorCode.RETRIEVAL_FAILED, e.getMessage()));
    }
  }

  /**
   * Runs one store read. A store that cannot be reached gives a RETRIEVAL_FAILED result rather
   * than an exception, so a failed lookup ends the attempt with a failure (A1 5.1 and 3.1).
   */
  private static <T> Result<T> read(Supplier<T> lookup) {
    try {
      return Result.success(lookup.get());
    } catch (StoreUnavailableException e) {
      return Result.failure(ErrorCode.RETRIEVAL_FAILED, e.getMessage());
    }
  }

  private TreatmentCourse reload(CourseId courseId) {
    return store.loadCourse(courseId).orElseThrow();
  }

  private static <T> Result<T> notFound(String what) {
    return Result.failure(ErrorCode.NOT_FOUND, what + " not found");
  }
}