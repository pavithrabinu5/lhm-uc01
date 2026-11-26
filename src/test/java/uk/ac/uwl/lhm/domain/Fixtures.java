package uk.ac.uwl.lhm.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Small, readable test data for the domain tests (the same people as the seed data). */
final class Fixtures {

  static final Instant T0 = Instant.parse("2026-11-20T09:00:00Z");
  static final Instant T1 = Instant.parse("2026-11-21T10:30:00Z");
  static final Instant T2 = Instant.parse("2026-11-22T14:00:00Z");

  private Fixtures() {
  }

  static Patient amira() {
    return new Patient(new PatientId("P-1001"),
        new PatientDetails("Hassan", "Amira", LocalDate.of(1988, 4, 12), "amira@example.com"));
  }

  static Patient daniel() {
    return new Patient(new PatientId("P-1002"),
        new PatientDetails("Okoye", "Daniel", LocalDate.of(1975, 2, 3), "07700 900123"));
  }

  static Practitioner sarah() {
    return new Practitioner(new PractitionerId("PR-01"), "Dr Sarah Patel");
  }

  static Practitioner james() {
    return new Practitioner(new PractitionerId("PR-02"), "Dr James Lee");
  }

  static AppointmentRequest request(Patient patient) {
    return new AppointmentRequest(new RequestId("REQ-0001"), T0, RequestChannel.ONLINE, patient);
  }

  static TreatmentCourse course(Patient patient) {
    return new TreatmentCourse(new CourseId("C-0001"), T0, patient, request(patient));
  }

  static TreatmentCourse allocatedCourse() {
    TreatmentCourse course = course(amira());
    course.allocateContact(sarah());
    return course;
  }

  static HistorySnapshot snapshot(Patient patient, String limitations) {
    return new HistorySnapshot(new SnapshotId("S-0001"), T1, patient.id(), limitations,
        List.of(new HistoryEntry(LocalDate.of(2021, 3, 2),
            TreatmentCategory.CONSULTATION_OR_CHECKUP, "Asthma review")),
        List.of(new PatientDocument("DOC-77", patient.id(), LocalDate.of(2022, 6, 1),
            TreatmentCategory.CLINICAL_REPORT, "Clinic letter")));
  }

  static HistoryReview review(HistorySnapshot snapshot, Practitioner by, String limitations) {
    return new HistoryReview(new ReviewId("R-0001"), T1, "Penicillin allergy noted", limitations,
        true, snapshot, by);
  }

  static Insurer thames() {
    return new Insurer(new InsurerId("INS-1"), "Thames Health Insurance");
  }

  static InsurancePolicy policy(Patient holder) {
    return new InsurancePolicy(new PolicyId("POL-5001"), "THI-778812", LocalDate.of(2027, 12, 31),
        thames(), holder.id());
  }

  static InsuranceDecision approved(InsurancePolicy policy, String surcharge) {
    return new InsuranceDecision(new DecisionId("D-0001"), DecisionStatus.APPROVED,
        surcharge == null ? null : Money.gbp(surcharge), null, T2, policy);
  }

  static InsuranceDecision denied(InsurancePolicy policy) {
    return new InsuranceDecision(new DecisionId("D-0002"), DecisionStatus.DENIED, null,
        "Allergy testing not covered", T2, policy);
  }

  static CostEstimate estimate(String id, Practitioner by, String amount) {
    return new CostEstimate(new EstimateId(id), T2, "Consultation, allergy panel",
        Money.gbp(amount), by);
  }

  static EstimateAgreement agreement(CostEstimate estimate, Patient patient,
      FundingSource funding) {
    return new EstimateAgreement(new AgreementId("A-0001"), T2, estimate, patient, sarah(),
        funding);
  }

  /** A reviewed course with one saved estimate E-0001 of 1250.00 by Dr Patel. */
  static TreatmentCourse estimatedCourse() {
    TreatmentCourse course = reviewedCourse();
    course.addEstimate(estimate("E-0001", sarah(), "1250.00"));
    return course;
  }

  static TreatmentCourse reviewedCourse() {
    TreatmentCourse course = allocatedCourse();
    course.recordReview(review(snapshot(course.patient(), ""), sarah(), ""));
    return course;
  }
}
