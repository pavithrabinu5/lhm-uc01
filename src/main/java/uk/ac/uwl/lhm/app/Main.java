package uk.ac.uwl.lhm.app;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import uk.ac.uwl.lhm.common.Result;
import uk.ac.uwl.lhm.domain.CostEstimate;
import uk.ac.uwl.lhm.domain.CourseId;
import uk.ac.uwl.lhm.domain.FundingSource;
import uk.ac.uwl.lhm.domain.HistoryReview;
import uk.ac.uwl.lhm.domain.HistorySnapshot;
import uk.ac.uwl.lhm.domain.InsuranceDecision;
import uk.ac.uwl.lhm.domain.Money;
import uk.ac.uwl.lhm.domain.PolicyId;
import uk.ac.uwl.lhm.domain.PractitionerId;
import uk.ac.uwl.lhm.domain.RequestChannel;
import uk.ac.uwl.lhm.history.CategoryIntervalHistoryReport;
import uk.ac.uwl.lhm.print.LocalHistoryPrinter;
import uk.ac.uwl.lhm.print.NetworkHistoryPrinter;
import uk.ac.uwl.lhm.print.PrintSubmission;
import uk.ac.uwl.lhm.staffaccess.CallerContext;
import uk.ac.uwl.lhm.staffaccess.StaffRole;
import uk.ac.uwl.lhm.treatment.InitiationConfirmation;
import uk.ac.uwl.lhm.treatment.InitiationOperations;
import uk.ac.uwl.lhm.treatment.InitiationReference;
import uk.ac.uwl.lhm.treatment.InitiationView;

/**
 * Console demonstration of UC01 (no GUI is required by the brief). It runs the main success
 * scenario for an insured patient, following the A1 sequence diagram message by message, then
 * several alternative flows. The clock is fixed, so the output is the same on every run.
 */
public final class Main {

  private static final CallerContext RECEPTION =
      new CallerContext("RC-01", StaffRole.RECEPTIONIST);
  private static final CallerContext SARAH = new CallerContext("PR-01", StaffRole.PRACTITIONER);

  private final PrintStream out;
  private final InitiationOperations ops;
  private final Assembly lhm;

  private Main(PrintStream out) {
    this.out = out;
    Clock clock = Clock.fixed(Instant.parse("2026-11-20T09:00:00Z"), ZoneOffset.UTC);
    this.lhm = LhmSystemFactory.compositionA(clock, new LocalHistoryPrinter(out));
    SeedData.load(lhm);
    this.ops = lhm.operations();
  }

  /**
   * Runs the demonstration.
   *
   * @param args not used
   */
  public static void main(String[] args) {
    run(new PrintStream(System.out, true, StandardCharsets.UTF_8));
  }

  /**
   * Runs the demonstration, writing to the given stream (used by the smoke test).
   *
   * @param out where to write the output
   */
  static void run(PrintStream out) {
    new Main(out).runScenario();
  }

  private void runScenario() {
    heading("UC01 Initiate Treatment Course for a New Patient - main scenario (insured)");
    Result<InitiationReference> intake = ops.requestInitialTreatment(SeedData.AMIRA,
        RequestChannel.ONLINE, CallerContext.onlinePatient());
    show("1-2   requestInitialTreatment (online, Amira)", intake);
    final CourseId course = intake.value().courseId();
    SeedData.fileRecordsForAmira(lhm, intake.value().patientId());

    show("5-6   listRequestsForAllocation (receptionist)", ops.listRequestsForAllocation(RECEPTION)
        .map(list -> list.size() + " waiting: " + list.get(0).patientName()));
    show("9-10  listPractitioners", ops.listPractitioners(RECEPTION)
        .map(list -> list.stream().map(p -> p.displayName()).toList()));
    show("11-12 allocatePractitioner PR-01", ops.allocatePractitioner(course,
        new PractitionerId("PR-01"), RECEPTION).map(InitiationView::contactPractitioner));
    show("13-14 getInitiationDetails (contact practitioner)",
        ops.getInitiationDetails(course, SARAH).map(v -> "revision " + v.revision()));

    out.println("15-18 printPatientHistory: EDMS documents fetched, printout follows");
    Result<HistorySnapshot> printed = ops.printPatientHistory(course, SARAH);
    show("      historyResult", printed.map(s -> s.id() + ", " + s.documents().size()
        + " EDMS documents, " + s.entries().size() + " LHM entries"));
    out.println("      (human) practitioner collects and reads the printout");

    Result<HistoryReview> review = ops.recordHistoryReview(course, printed.value().id(),
        "Penicillin allergy recorded in 2022 referral letter", "", true, SARAH);
    show("19-20 recordHistoryReview (printed copy received)", review.map(r -> r.id()));
    Result<CostEstimate> estimate = ops.recordInitialEstimate(course,
        "Consultation, allergy panel, 2 follow-up check-ups", Money.gbp("1250.00"), SARAH);
    show("21-22 recordInitialEstimate", estimate.map(e -> e.id() + " " + e.amount()));
    Result<InsuranceDecision> decision = ops.requestInsuranceApproval(course,
        estimate.value().id(), new PolicyId("POL-5001"), SARAH);
    show("23-26 requestInsuranceApproval (Thames)", decision.map(d ->
        d.status() + d.surcharge().map(s -> ", surcharge " + s).orElse("")));
    Result<InitiationConfirmation> confirmation = ops.recordEstimateAgreement(course,
        estimate.value().id(), FundingSource.INSURED, SARAH);
    show("27-28 recordEstimateAgreement (INSURED)", confirmation.map(c -> "confirmed "
        + c.estimateId() + " " + c.amount() + " + surcharge " + c.surcharge()));
    show("      course state", ops.getInitiationDetails(course, RECEPTION)
        .map(v -> "initiation satisfied = " + v.initiationSatisfied() + ", revision "
            + v.revision()));

    heading("Bridge: the same snapshot through the network printer (no report change)");
    List<String> serverLog = new ArrayList<>();
    NetworkHistoryPrinter network = new NetworkHistoryPrinter("ward-2", (queue, job, text) -> {
      serverLog.add(job + " queued on " + queue + " (" + text.lines().count() + " lines)");
      return true;
    });
    PrintSubmission submission =
        new CategoryIntervalHistoryReport(network).print(printed.value());
    out.println("      " + submission.status() + " " + submission.jobReference() + ": "
        + serverLog.get(0));

    heading("Alternative flows");
    show("2.2   possible existing patient (Grace Smith)", ops.requestInitialTreatment(
        SeedData.GRACE, RequestChannel.ONLINE, CallerContext.onlinePatient()));
    Result<InitiationReference> walkIn =
        ops.requestInitialTreatment(SeedData.DANIEL, RequestChannel.WALK_IN, RECEPTION);
    show("1.1   walk-in entered by receptionist (Daniel)", walkIn.map(r -> r.courseId()));
    CourseId daniel = walkIn.value().courseId();
    ops.allocatePractitioner(daniel, new PractitionerId("PR-01"), RECEPTION);
    out.println("8.1   no history held: the absence statement is printed");
    Result<HistorySnapshot> none = ops.printPatientHistory(daniel, SARAH);
    show("8.2   review without the printed copy", ops.recordHistoryReview(daniel,
        none.value().id(), "None", "No previous history held", false, SARAH));
    show("8.1   review that drops the stated limitation", ops.recordHistoryReview(daniel,
        none.value().id(), "None", "", true, SARAH));
    ops.recordHistoryReview(daniel, none.value().id(), "No known allergies",
        "No previous history held", true, SARAH);
    show("11.1  estimate of zero", ops.recordInitialEstimate(daniel, "Consultation",
        Money.gbp("0.00"), SARAH));
    Result<CostEstimate> danielEstimate = ops.recordInitialEstimate(daniel, "Consultation",
        Money.gbp("180.00"), SARAH);
    show("12.3  insured agreement without an approval", ops.recordEstimateAgreement(daniel,
        danielEstimate.value().id(), FundingSource.INSURED, SARAH));
    show("13    self-pay agreement", ops.recordEstimateAgreement(daniel,
        danielEstimate.value().id(), FundingSource.SELF_PAY, SARAH).map(c -> "confirmed "
            + c.amount()));
    show("Any   another practitioner tries to act",
        ops.recordInitialEstimate(daniel, "x", Money.gbp("1.00"),
            new CallerContext("PR-02", StaffRole.PRACTITIONER)));
  }

  private void heading(String text) {
    out.println();
    out.println("== " + text + " ==");
  }

  private void show(String step, Result<?> result) {
    out.println(String.format("%-52s %s", step, result.isSuccess()
        ? "OK    " + result.value() : "FAIL  " + result.error() + " - " + result.detail()));
  }
}
