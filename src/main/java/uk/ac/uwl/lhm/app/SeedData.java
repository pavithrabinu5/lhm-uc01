package uk.ac.uwl.lhm.app;

import java.time.LocalDate;
import uk.ac.uwl.lhm.domain.InsurancePolicy;
import uk.ac.uwl.lhm.domain.Insurer;
import uk.ac.uwl.lhm.domain.InsurerId;
import uk.ac.uwl.lhm.domain.Money;
import uk.ac.uwl.lhm.domain.Patient;
import uk.ac.uwl.lhm.domain.PatientDetails;
import uk.ac.uwl.lhm.domain.PatientId;
import uk.ac.uwl.lhm.domain.PolicyId;
import uk.ac.uwl.lhm.domain.Practitioner;
import uk.ac.uwl.lhm.domain.PractitionerId;
import uk.ac.uwl.lhm.edms.EdmsRecord;

/**
 * Test and demonstration data. Every person, insurer and document is invented for this
 * assignment. The same people appear in the OCL seed scenario (ocl/seed_main_scenario.cmd).
 */
public final class SeedData {

  /** A new patient with referral documents and an insurance policy. */
  public static final PatientDetails AMIRA = new PatientDetails("Hassan", "Amira",
      LocalDate.of(1988, 4, 12), "amira.hassan@example.com");

  /** A new walk-in or online patient with no history anywhere. */
  public static final PatientDetails DANIEL = new PatientDetails("Okoye", "Daniel",
      LocalDate.of(1975, 2, 3), "07700 900123");

  /** Details matching an existing patient, used to show duplicate detection (A1 2.2). */
  public static final PatientDetails GRACE = new PatientDetails("Smith", "Grace",
      LocalDate.of(1969, 8, 30), "grace.smith@example.com");

  /** Insurers used by the policies below. */
  static final Insurer THAMES = new Insurer(new InsurerId("INS-1"), "Thames Health Insurance");
  static final Insurer MERIDIAN = new Insurer(new InsurerId("INS-2"), "Meridian Cover");

  private SeedData() {
  }

  /**
   * Loads the reference data: practitioners, one existing patient with a policy, and how the
   * simulated insurers will answer.
   *
   * @param lhm the assembled system
   */
  public static void load(Assembly lhm) {
    lhm.store().addPractitioner(new Practitioner(new PractitionerId("PR-01"), "Dr Sarah Patel"));
    lhm.store().addPractitioner(new Practitioner(new PractitionerId("PR-02"), "Dr James Lee"));
    lhm.store().addPractitioner(new Practitioner(new PractitionerId("PR-03"), "Dr Priya Nair"));
    PatientId grace = new PatientId("P-0900");
    lhm.store().addPatient(new Patient(grace, GRACE));
    lhm.store().addPolicy(new InsurancePolicy(new PolicyId("POL-6001"), "MC-100200",
        LocalDate.of(2027, 6, 30), MERIDIAN, grace));
    lhm.insurer().willApprove("THI-778812", Money.gbp("75.00"));
    lhm.insurer().willApprove("MC-100200", null);
  }

  /**
   * Files Amira's referral documents in the EDMS and her insurance policy under the patient
   * reference she was given at registration. In a live system the referring hospital and the
   * online form would supply these; identifiers are deterministic here, so she is P-1001 when
   * she is the first new patient.
   *
   * @param lhm the assembled system
   * @param amira Amira's new patient identifier
   */
  public static void fileRecordsForAmira(Assembly lhm, PatientId amira) {
    lhm.store().addPolicy(new InsurancePolicy(new PolicyId("POL-5001"), "THI-778812",
        LocalDate.of(2027, 12, 31), THAMES, amira));
    lhm.edms().addRecord(new EdmsRecord("DOC-0077", amira.value(), LocalDate.of(2022, 6, 1),
        "CLINICAL_REPORT", "Referral letter: penicillin allergy noted"));
    lhm.edms().addRecord(new EdmsRecord("DOC-0081", amira.value(), LocalDate.of(2023, 1, 5),
        "OPERATION_OR_VACCINATION", "Influenza vaccination record"));
  }
}
