package uk.ac.uwl.lhm.treatment;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeoutException;
import java.util.function.UnaryOperator;
import uk.ac.uwl.lhm.app.Assembly;
import uk.ac.uwl.lhm.app.LhmSystemFactory;
import uk.ac.uwl.lhm.app.SeedData;
import uk.ac.uwl.lhm.clinicaldata.InitiationStore;
import uk.ac.uwl.lhm.common.Result;
import uk.ac.uwl.lhm.domain.CourseId;
import uk.ac.uwl.lhm.domain.FundingSource;
import uk.ac.uwl.lhm.domain.HistorySnapshot;
import uk.ac.uwl.lhm.domain.Money;
import uk.ac.uwl.lhm.domain.PatientDetails;
import uk.ac.uwl.lhm.domain.PractitionerId;
import uk.ac.uwl.lhm.domain.RequestChannel;
import uk.ac.uwl.lhm.print.NetworkHistoryPrinter;
import uk.ac.uwl.lhm.staffaccess.CallerContext;
import uk.ac.uwl.lhm.staffaccess.StaffRole;

/**
 * The whole UC01 system wired as A1 Composition A, with the seed data, a fixed clock and a
 * controllable network print queue. Each test gets a fresh world.
 */
final class World {

  static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-20T09:00:00Z"), ZoneOffset.UTC);
  static final CallerContext RECEPTION = new CallerContext("RC-01", StaffRole.RECEPTIONIST);
  static final CallerContext SARAH = new CallerContext("PR-01", StaffRole.PRACTITIONER);
  static final CallerContext JAMES = new CallerContext("PR-02", StaffRole.PRACTITIONER);
  static final CallerContext ONLINE = CallerContext.onlinePatient();

  /** What the print server does with the next jobs. */
  enum PrintMode {
    ACCEPT, REJECT, TIMEOUT
  }

  PrintMode printMode = PrintMode.ACCEPT;
  final List<String> printed = new ArrayList<>();
  final Assembly lhm;
  final InitiationOperations ops;

  World() {
    this(UnaryOperator.identity());
  }

  World(UnaryOperator<InitiationStore> storeWrapper) {
    NetworkHistoryPrinter printer = new NetworkHistoryPrinter("ward-2", (queue, job, text) -> {
      if (printMode == PrintMode.TIMEOUT) {
        throw new TimeoutException("print server did not answer");
      }
      printed.add(text);
      return printMode == PrintMode.ACCEPT;
    });
    lhm = LhmSystemFactory.compositionA(CLOCK, printer, storeWrapper);
    SeedData.load(lhm);
    ops = lhm.operations();
  }

  /** Steps 1-3: Amira's online request; returns her course. */
  CourseId amiraRequests() {
    return request(SeedData.AMIRA);
  }

  /** Steps 1-3 for any details; Amira's referral records are filed under her new reference. */
  CourseId request(PatientDetails details) {
    InitiationReference ref =
        ops.requestInitialTreatment(details, RequestChannel.ONLINE, ONLINE).value();
    if (details.equals(SeedData.AMIRA)) {
      SeedData.fileRecordsForAmira(lhm, ref.patientId());
    }
    return ref.courseId();
  }

  /** Steps 1-5 for any details. */
  CourseId allocated(PatientDetails details) {
    CourseId course = request(details);
    ops.allocatePractitioner(course, new PractitionerId("PR-01"), RECEPTION).value();
    return course;
  }

  /** Steps 1-10 for Amira: allocated, printed, reviewed. */
  CourseId amiraReviewed() {
    CourseId course = allocated(SeedData.AMIRA);
    HistorySnapshot snapshot = ops.printPatientHistory(course, SARAH).value();
    ops.recordHistoryReview(course, snapshot.id(), "Penicillin allergy in 2022 referral letter",
        "", true, SARAH).value();
    return course;
  }

  /** Steps 1-12 for Amira with one saved estimate of 1250.00. */
  CourseId amiraEstimated() {
    CourseId course = amiraReviewed();
    ops.recordInitialEstimate(course, "Consultation, allergy panel, 2 follow-up check-ups",
        Money.gbp("1250.00"), SARAH).value();
    return course;
  }

  InitiationView view(CourseId course) {
    return ops.getInitiationDetails(course, RECEPTION).value();
  }

  Result<InitiationConfirmation> agree(CourseId course, FundingSource funding) {
    InitiationView view = view(course);
    return ops.recordEstimateAgreement(course, view.currentEstimateId(), funding, SARAH);
  }
}
