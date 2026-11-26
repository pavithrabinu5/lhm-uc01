package uk.ac.uwl.lhm.treatment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static uk.ac.uwl.lhm.treatment.World.ONLINE;
import static uk.ac.uwl.lhm.treatment.World.RECEPTION;
import static uk.ac.uwl.lhm.treatment.World.SARAH;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import uk.ac.uwl.lhm.app.SeedData;
import uk.ac.uwl.lhm.clinicaldata.InitiationStore;
import uk.ac.uwl.lhm.clinicaldata.InitiationSummary;
import uk.ac.uwl.lhm.clinicaldata.PatientSummary;
import uk.ac.uwl.lhm.clinicaldata.StoreUnavailableException;
import uk.ac.uwl.lhm.common.ErrorCode;
import uk.ac.uwl.lhm.common.Result;
import uk.ac.uwl.lhm.domain.AppointmentRequest;
import uk.ac.uwl.lhm.domain.CostEstimate;
import uk.ac.uwl.lhm.domain.CourseId;
import uk.ac.uwl.lhm.domain.FundingSource;
import uk.ac.uwl.lhm.domain.InsurancePolicy;
import uk.ac.uwl.lhm.domain.Money;
import uk.ac.uwl.lhm.domain.Patient;
import uk.ac.uwl.lhm.domain.PatientDetails;
import uk.ac.uwl.lhm.domain.PolicyId;
import uk.ac.uwl.lhm.domain.Practitioner;
import uk.ac.uwl.lhm.domain.PractitionerId;
import uk.ac.uwl.lhm.domain.RequestChannel;
import uk.ac.uwl.lhm.domain.TreatmentCourse;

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
