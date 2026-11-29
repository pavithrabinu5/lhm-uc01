package lhm.treatment;

import static lhm.treatment.World.ONLINE;
import static lhm.treatment.World.RECEPTION;
import static lhm.treatment.World.SARAH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import lhm.app.SeedData;
import lhm.clinicaldata.InitiationStore;
import lhm.clinicaldata.InitiationSummary;
import lhm.clinicaldata.PatientSummary;
import lhm.clinicaldata.StoreUnavailableException;
import lhm.common.ErrorCode;
import lhm.common.Result;
import lhm.domain.AppointmentRequest;
import lhm.domain.CostEstimate;
import lhm.domain.CourseId;
import lhm.domain.FundingSource;
import lhm.domain.InsurancePolicy;
import lhm.domain.Money;
import lhm.domain.Patient;
import lhm.domain.PatientDetails;
import lhm.domain.PolicyId;
import lhm.domain.Practitioner;
import lhm.domain.PractitionerId;
import lhm.domain.RequestChannel;
import lhm.domain.TreatmentCourse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The A1 "Any" rows and risk R02 through the system: a concurrent change is refused, and a save
 * whose outcome is unknown is never reported as success or as "nothing written".
 */
class RobustnessTest {

  /** Passes every call to the real store; subclasses interfere with saves. */
  abstract static class StoreDecorator implements InitiationStore {
    final InitiationStore real;
    boolean active;

    StoreDecorator(InitiationStore real) {
      this.real = real;
    }

    @Override
    public List<PatientSummary> findPossiblePatients(PatientDetails details) {
      return real.findPossiblePatients(details);
    }

    @Override
    public void createInitiation(Patient p, AppointmentRequest r, TreatmentCourse c) {
      real.createInitiation(p, r, c);
    }

    @Override
    public List<InitiationSummary> listUnallocatedRequests() {
      return real.listUnallocatedRequests();
    }

    @Override
    public Optional<TreatmentCourse> loadCourse(CourseId courseId) {
      return real.loadCourse(courseId);
    }

    @Override
    public List<Practitioner> listPractitioners() {
      return real.listPractitioners();
    }

    @Override
    public Optional<Practitioner> loadPractitioner(PractitionerId id) {
      return real.loadPractitioner(id);
    }

    @Override
    public Optional<InsurancePolicy> loadPolicy(PolicyId id) {
      return real.loadPolicy(id);
    }

    @Override
    public void saveCourse(TreatmentCourse course, int expectedRevision) {
      real.saveCourse(course, expectedRevision);
    }
  }

  /** Lets "another session" save the course just before this session's save. */
  static final class InterferingStore extends StoreDecorator {
    InterferingStore(InitiationStore real) {
      super(real);
    }

    @Override
    public void saveCourse(TreatmentCourse course, int expectedRevision) {
      if (active) {
        active = false;
        TreatmentCourse other = real.loadCourse(course.id()).orElseThrow();
        real.saveCourse(other, other.revision());
      }
      real.saveCourse(course, expectedRevision);
    }
  }

  /** Writes, then loses the connection before confirming. */
  static final class UnconfirmedStore extends StoreDecorator {
    UnconfirmedStore(InitiationStore real) {
      super(real);
    }

    @Override
    public void createInitiation(Patient p, AppointmentRequest r, TreatmentCourse c) {
      if (active) {
        throw new StoreUnavailableException("connection lost before the write was confirmed");
      }
      real.createInitiation(p, r, c);
    }

    @Override
    public void saveCourse(TreatmentCourse course, int expectedRevision) {
      real.saveCourse(course, expectedRevision);
      if (active) {
        throw new StoreUnavailableException("connection lost before the save was confirmed");
      }
    }
  }

  /** Every read throws while active, as a store that cannot be reached would. */
  static class UnreadableStore extends StoreDecorator {
    UnreadableStore(InitiationStore real) {
      super(real);
    }

    private void check() {
      if (active) {
        throw new StoreUnavailableException("store unreachable");
      }
    }

    @Override
    public List<PatientSummary> findPossiblePatients(PatientDetails details) {
      check();
      return real.findPossiblePatients(details);
    }

    @Override
    public List<InitiationSummary> listUnallocatedRequests() {
      check();
      return real.listUnallocatedRequests();
    }

    @Override
    public Optional<TreatmentCourse> loadCourse(CourseId courseId) {
      check();
      return real.loadCourse(courseId);
    }

    @Override
    public List<Practitioner> listPractitioners() {
      check();
      return real.listPractitioners();
    }

    @Override
    public Optional<Practitioner> loadPractitioner(PractitionerId id) {
      check();
      return real.loadPractitioner(id);
    }
  }

  @Test
  @DisplayName("A failed read is a RETRIEVAL_FAILED result, never an exception (A1 5.1, 3.1)")
  void failedReadsAreFailureResults() {
    UnreadableStore[] store = new UnreadableStore[1];
    World w = new World(real -> store[0] = new UnreadableStore(real));
    CourseId course = w.amiraRequests();
    // Sarah is contact here; her permission check itself reads the store
    CourseId sarahs = w.allocated(SeedData.DANIEL);
    store[0].active = true;
    List<Result<?>> results = List.of(
        w.ops.requestInitialTreatment(SeedData.DANIEL, RequestChannel.ONLINE, ONLINE),
        w.ops.listRequestsForAllocation(RECEPTION),
        w.ops.getInitiationDetails(course, RECEPTION),
        w.ops.listPractitioners(RECEPTION),
        w.ops.allocatePractitioner(course, new PractitionerId("PR-01"), RECEPTION),
        w.ops.printPatientHistory(sarahs, SARAH));
    for (Result<?> result : results) {
      assertEquals(ErrorCode.RETRIEVAL_FAILED, result.error());
      assertEquals("store unreachable", result.detail());
    }
    store[0].active = false;
    assertNull(w.view(course).contactPractitioner());
  }

  @Test
  @DisplayName("A lookup that fails inside a change is RETRIEVAL_FAILED; nothing is saved")
  void failedLookupInsideChange() {
    UnreadableStore[] store = new UnreadableStore[1];
    World w = new World(real -> store[0] = new UnreadableStore(real) {
      @Override
      public Optional<TreatmentCourse> loadCourse(CourseId courseId) {
        return real.loadCourse(courseId);
      }
    });
    CourseId course = w.amiraRequests();
    store[0].active = true;
    Result<InitiationView> result =
        w.ops.allocatePractitioner(course, new PractitionerId("PR-01"), RECEPTION);
    assertEquals(ErrorCode.RETRIEVAL_FAILED, result.error());
    assertNull(w.view(course).contactPractitioner());
  }

  @Test
  @DisplayName("Another session saved first: CONFLICT, and this session's change is not written")
  void concurrentChangeRefused() {
    InterferingStore[] store = new InterferingStore[1];
    World w = new World(real -> store[0] = new InterferingStore(real));
    CourseId course = w.amiraRequests();
    store[0].active = true;
    Result<InitiationView> result =
        w.ops.allocatePractitioner(course, new PractitionerId("PR-01"), RECEPTION);
    assertEquals(ErrorCode.CONFLICT, result.error());
    InitiationView view = w.view(course);
    assertEquals(1, view.revision());
    assertNull(view.contactPractitioner());
    assertTrue(w.ops.allocatePractitioner(course, new PractitionerId("PR-01"), RECEPTION)
        .isSuccess());
  }

  @Test
  @DisplayName("Risk R02: an agreement racing a revision is refused, never saved on the old one")
  void agreementRacingRevision() {
    InterferingStore[] store = new InterferingStore[1];
    World w = new World(real -> store[0] = new InterferingStore(real));
    CourseId course = w.amiraEstimated();
    store[0].active = true;
    assertEquals(ErrorCode.CONFLICT,
        w.agree(course, FundingSource.SELF_PAY).error());
    assertNull(w.view(course).agreedFunding());
  }

  @Test
  @DisplayName("Save not confirmed: SAVE_UNCONFIRMED, not success; the outcome is unknown")
  void unconfirmedSave() {
    UnconfirmedStore[] store = new UnconfirmedStore[1];
    World w = new World(real -> store[0] = new UnconfirmedStore(real));
    CourseId course = w.amiraReviewed();
    store[0].active = true;
    Result<CostEstimate> result =
        w.ops.recordInitialEstimate(course, "Consultation", Money.gbp("100.00"), SARAH);
    assertEquals(ErrorCode.SAVE_UNCONFIRMED, result.error());
    store[0].active = false;
    // here the write did happen, which is why the system may not claim "nothing written"
    assertEquals(1, w.view(course).estimateCount());
  }

  @Test
  @DisplayName("Intake not confirmed: SAVE_UNCONFIRMED")
  void unconfirmedIntake() {
    UnconfirmedStore[] store = new UnconfirmedStore[1];
    World w = new World(real -> store[0] = new UnconfirmedStore(real));
    store[0].active = true;
    assertEquals(ErrorCode.SAVE_UNCONFIRMED, w.ops.requestInitialTreatment(SeedData.DANIEL,
        RequestChannel.ONLINE, ONLINE).error());
  }
}
