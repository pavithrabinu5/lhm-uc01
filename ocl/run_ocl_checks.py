"""Validates every OCL constraint in LHM_UC01.use with the USE tool.

For each constraint there is one script that starts from a stage of the seed
scenario and then breaks exactly that rule. The check passes when USE reports
the expected constraint as violated. The full seed must pass every constraint.
Writes ocl/results/ocl_check_results.csv and prints a summary.
"""
import csv
import os
import re
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
MODEL = os.path.join(HERE, "LHM_UC01.use")
SEED = open(os.path.join(HERE, "seed_main_scenario.cmd")).read()
# Path to a script that runs USE headless on (model, command file); see ocl/README.md.
RUNNER = os.environ.get("OCL_RUNNER", os.path.join(HERE, "..", "..", "tools", "ocl.sh"))
OUT = os.path.join(HERE, "results")

STAGES = {
    "no_contact": "@-- steps 4-5",
    "no_review": "@-- steps 9-10",
    "no_estimate": "@-- steps 11-12",
    "no_decision": "@-- 12.1-12.2",
    "no_agreement": "@-- steps 13-14",
}


def stage(name):
    """Seed commands up to (not including) the given stage marker."""
    if name == "full":
        return SEED.split("@== checks on the seed state ==")[0]
    return SEED.split(STAGES[name])[0]


DANIEL = """
!create daniel : Patient
!set daniel.patientId := 'P-1002'
!set daniel.details := Tuple{familyName = 'Okoye', givenName = 'Daniel', dateOfBirth = 19750203, contact = '07700 900123'}
"""

SYS_AGREE = """
!create sys : LHMPracticeManagementSystem
!openter sys recordEstimateAgreement('C-0001', 'E-0001', FundingSource::{f}, 'PR-01', StaffRole::PRACTITIONER)
"""
NEW_AGR = """
!create agr : EstimateAgreement
!set agr.agreementId := 'A-0001'
!set agr.recordedAt := 20261122
!set agr.funding := FundingSource::{f}
!insert (amira, agr) into AgreedBy
!insert (sarah, agr) into RecordedBy
"""
EXIT = ("\n!create res : Result\n!set res.ok := {ok}\n"
        "!set res.error := (if {ok} then '' else 'RULE_VIOLATED' endif)\n!opexit res\n")

DAN_T = ("Tuple{familyName = 'Okoye', givenName = 'Daniel', dateOfBirth = 19750203, "
         "contact = '07700 900123'}")
AMIRA_T = ("Tuple{familyName = 'Hassan', givenName = 'Amira', dateOfBirth = 19880412, "
           "contact = 'amira.hassan@example.com'}")
NEW_DANIEL_COURSE = (
    "!create daniel : Patient\n!set daniel.patientId := 'P-1002'\n!set daniel.details := " + DAN_T + "\n"
    "!create req2 : AppointmentRequest\n!set req2.channel := RequestChannel::WALK_IN\n"
    "!insert (daniel, req2) into Identifies\n!create course2 : TreatmentCourse\n!set course2.courseId := 'C-0002'\n"
    "!set course2.revision := 0\n!insert (daniel, course2) into Receives\n!insert (req2, course2) into Initiates")
REVIEW_CMDS = (
    "!create rv : HistoryReview\n!set rv.findings := 'Penicillin allergy'\n"
    "!set rv.limitations := 'Before 2019 missing'\n!set rv.printedCopyReceived := true\n"
    "!insert (rv, snap) into ReviewedSnapshot\n!insert (rv, sarah) into ReviewedBy\n"
    "!insert (course, rv) into CourseReview")

# (constraint, kind, start stage, commands that break it)
CASES = [
    # ---- multiplicities
    ("M_course_patient", "inv", "full", "!delete (amira, course) from Receives"),
    ("M_course_request", "inv", "full", "!delete (req, course) from Initiates"),
    ("M_course_contact", "inv", "full", "!insert (course, james) into ContactPractitioner"),
    ("M_course_review", "inv", "full",
     "!create rev2 : HistoryReview\n!insert (course, rev2) into CourseReview"),
    ("M_course_current", "inv", "full",
     "!create est2 : CostEstimate\n!insert (course, est2) into CurrentEstimate"),
    ("M_request_course", "inv", "full",
     "!create course2 : TreatmentCourse\n!insert (req, course2) into Initiates"),
    ("M_request_patient", "inv", "full", "!delete (amira, req) from Identifies"),
    ("M_snapshot_patient", "inv", "full", "!delete (amira, snap) from Concerns"),
    ("M_review_parts", "inv", "full", "!delete (rev, sarah) from ReviewedBy"),
    ("M_estimate_parts", "inv", "full", "!delete (sarah, est1) from PreparedBy"),
    ("M_agreement_parts", "inv", "full", "!delete (sarah, agr) from RecordedBy"),
    ("M_decision_parts", "inv", "full", "!delete (dec1, pol) from MadeUnder"),
    ("M_policy_parts", "inv", "full", "!delete (pol, thames) from Provides"),
    # ---- identity
    ("I_uniquePatientId", "inv", "full",
     "!create twin : Patient\n!set twin.patientId := 'P-1001'"),
    ("I_uniqueCourseId", "inv", "full",
     "!create course2 : TreatmentCourse\n!set course2.courseId := 'C-0001'"),
    ("I_uniqueEstimateId", "inv", "full",
     "!create est2 : CostEstimate\n!set est2.estimateId := 'E-0001'"),
    ("I_revisionNotNegative", "inv", "full", "!set course.revision := -1"),
    # ---- navigation / patient linkage
    ("N_requestSamePatient", "inv", "full",
     DANIEL + "!delete (amira, req) from Identifies\n!insert (daniel, req) into Identifies"),
    ("N_reviewedSnapshotSamePatient", "inv", "full",
     DANIEL + "!delete (amira, snap) from Concerns\n!insert (daniel, snap) into Concerns"),
    ("N_agreedByCoursePatient", "inv", "full",
     DANIEL + "!delete (amira, agr) from AgreedBy\n!insert (daniel, agr) into AgreedBy"),
    ("N_policyHeldByCoursePatient", "inv", "full",
     DANIEL + "!delete (amira, pol) from Holds\n!insert (daniel, pol) into Holds"),
    # ---- estimates and agreement
    ("E_currentSubsetsEstimates", "inv", "full",
     "!create est2 : CostEstimate\n!delete (course, est1) from CurrentEstimate\n"
     "!insert (course, est2) into CurrentEstimate"),
    ("E_atMostOneAgreedEstimate", "inv", "full",
     "!create est2 : CostEstimate\n!set est2.amount := 900.0\n!set est2.proposedServices := 'Consultation'\n"
     "!insert (course, est2) into CourseEstimates\n!insert (sarah, est2) into PreparedBy\n"
     "!create agr2 : EstimateAgreement\n!insert (est2, agr2) into Agreement"),
    ("E_agreementOnlyOnCurrent", "inv", "full",
     "!create est2 : CostEstimate\n!set est2.amount := 900.0\n!set est2.proposedServices := 'Consultation'\n"
     "!insert (course, est2) into CourseEstimates\n!insert (sarah, est2) into PreparedBy\n"
     "!delete (course, est1) from CurrentEstimate\n!insert (course, est2) into CurrentEstimate"),
    ("E_positiveAmount", "inv", "full", "!set est1.amount := 0.0"),
    ("E_servicesStated", "inv", "full", "!set est1.proposedServices := ''"),
    ("E_estimatesByContact", "inv", "full",
     "!delete (sarah, est1) from PreparedBy\n!insert (james, est1) into PreparedBy"),
    # ---- insurance
    ("F_insuredNeedsApproval", "inv", "full",
     "!set dec1.status := DecisionStatus::DENIED\n!set dec1.surcharge := null"),
    ("F_surchargeOnlyOnApproval", "inv", "full", "!set dec1.surcharge := -5.0"),
    ("F_policyValidWhenDecided", "inv", "full", "!set pol.validUntil := 20261101"),
    # ---- history review
    ("H_onlyAfterPrintedCopy", "inv", "full", "!set rev.printedCopyReceived := false"),
    ("H_limitationsCarriedOver", "inv", "full", "!set rev.limitations := ''"),
    ("H_absenceIsStated", "inv", "full",
     "!set snap.entries := oclEmpty(Sequence(String))\n"
     "!set snap.documents := oclEmpty(Sequence(String))\n!set snap.limitations := ''"),
    ("H_reviewByContact", "inv", "full",
     "!delete (rev, sarah) from ReviewedBy\n!insert (rev, james) into ReviewedBy"),
    # ---- preconditions of the TreatmentCourse operations
    ("noContactYet", "pre", "full", "!course.allocateContact(james)"),
    ("contactAllocated", "pre", "no_contact",
     "!create rx : HistoryReview\n!set rx.printedCopyReceived := true\n!course.recordReview(rx)"),
    ("noReviewYet", "pre", "full",
     "!create rx : HistoryReview\n!set rx.printedCopyReceived := true\n!insert (rx, snap) into ReviewedSnapshot\n"
     "!insert (rx, sarah) into ReviewedBy\n!course.recordReview(rx)"),
    ("reviewerIsContact", "pre", "no_review",
     "!create rx : HistoryReview\n!set rx.printedCopyReceived := true\n!insert (rx, snap) into ReviewedSnapshot\n"
     "!insert (rx, james) into ReviewedBy\n!course.recordReview(rx)"),
    ("snapshotOfCoursePatient", "pre", "no_review",
     DANIEL + "!create s2 : HistorySnapshot\n!insert (daniel, s2) into Concerns\n"
     "!create rx : HistoryReview\n!set rx.printedCopyReceived := true\n!insert (rx, s2) into ReviewedSnapshot\n"
     "!insert (rx, sarah) into ReviewedBy\n!course.recordReview(rx)"),
    ("reviewRecorded", "pre", "no_review",
     "!create ex : CostEstimate\n!set ex.amount := 100.0\n!insert (sarah, ex) into PreparedBy\n!course.addEstimate(ex)"),
    ("preparedByContact", "pre", "no_estimate",
     "!create ex : CostEstimate\n!set ex.amount := 100.0\n!insert (james, ex) into PreparedBy\n!course.addEstimate(ex)"),
    ("newEstimate", "pre", "no_decision", "!course.addEstimate(est1)"),
    ("noAgreementYet", "pre", "full",
     "!create ex : CostEstimate\n!set ex.estimateId := 'E-0009'\n!set ex.amount := 50.0\n"
     "!set ex.proposedServices := 'Extra check-up'\n!insert (sarah, ex) into PreparedBy\n"
     "!course.addEstimate(ex)"),
    ("hasCurrentEstimate", "pre", "no_estimate",
     "!create dx : InsuranceDecision\n!insert (dx, pol) into MadeUnder\n!course.recordInsuranceDecision(dx)"),
    ("noDecisionYet", "pre", "no_agreement",
     "!create dx : InsuranceDecision\n!insert (dx, pol) into MadeUnder\n!course.recordInsuranceDecision(dx)"),
    ("policyOfCoursePatient", "pre", "no_decision",
     DANIEL + "!create pol2 : InsurancePolicy\n!insert (daniel, pol2) into Holds\n!insert (pol2, thames) into Provides\n"
     "!create dx : InsuranceDecision\n!insert (dx, pol2) into MadeUnder\n!course.recordInsuranceDecision(dx)"),
    ("readyForAgreement", "pre", "no_review",
     "!create ax : EstimateAgreement\n!insert (amira, ax) into AgreedBy\n!course.recordAgreement(ax)"),
    ("agreesCurrentEstimate", "pre", "full",
     "!create ax : EstimateAgreement\n!insert (amira, ax) into AgreedBy\n!course.recordAgreement(ax)"),
    ("agreedByCoursePatient", "pre", "no_agreement",
     DANIEL + "!create ax : EstimateAgreement\n!set ax.funding := FundingSource::SELF_PAY\n"
     "!insert (daniel, ax) into AgreedBy\n!course.recordAgreement(ax)"),
    ("insuredNeedsApproval", "pre", "no_agreement",
     "!set dec1.status := DecisionStatus::DENIED\n!set dec1.surcharge := null\n"
     "!create ax : EstimateAgreement\n!set ax.funding := FundingSource::INSURED\n"
     "!insert (amira, ax) into AgreedBy\n!course.recordAgreement(ax)"),
    # ---- postconditions of system operations, against deliberately wrong behaviour
    ("insuredOnlyIfApproved", "post", "no_agreement",
     "!set dec1.status := DecisionStatus::DENIED\n!set dec1.surcharge := null\n"
     + SYS_AGREE.format(f="INSURED") + NEW_AGR.format(f="INSURED")
     + "!insert (est1, agr) into Agreement" + EXIT.format(ok="true")),
    ("confirmedOnlyWhenSatisfied", "post", "no_agreement",
     SYS_AGREE.format(f="SELF_PAY") + EXIT.format(ok="true")),
    ("failureChangesNothing", "post", "no_agreement",
     SYS_AGREE.format(f="SELF_PAY") + NEW_AGR.format(f="SELF_PAY")
     + "!insert (est1, agr) into Agreement" + EXIT.format(ok="false")),
    ("addedOnSuccess", "post", "no_decision",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys recordInitialEstimate('C-0001', 'Consultation', 900.0, 'PR-01', StaffRole::PRACTITIONER)"
     + EXIT.format(ok="true")),
    ("contactOnly", "post", "no_decision",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys recordInitialEstimate('C-0001', 'Consultation', 900.0, 'PR-02', StaffRole::PRACTITIONER)\n"
     "!create ex : CostEstimate\n!set ex.amount := 900.0\n!set ex.proposedServices := 'Consultation'\n"
     "!insert (sarah, ex) into PreparedBy\n!insert (course, ex) into CourseEstimates\n"
     "!delete (course, est1) from CurrentEstimate\n!insert (course, ex) into CurrentEstimate"
     + EXIT.format(ok="true")),
    ("onlyReceptionistSucceeds", "post", "no_contact",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys allocatePractitioner('C-0001', 'PR-01', 'PR-02', StaffRole::PRACTITIONER)\n"
     "!insert (course, sarah) into ContactPractitioner" + EXIT.format(ok="true")),
    ("allocatedOnSuccess", "post", "no_contact",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys allocatePractitioner('C-0001', 'PR-01', 'RC-01', StaffRole::RECEPTIONIST)"
     + EXIT.format(ok="true")),
    ("failureChangesNothing", "post", "no_contact",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys allocatePractitioner('C-0001', 'PR-01', 'RC-01', StaffRole::RECEPTIONIST)\n"
     "!insert (course, sarah) into ContactPractitioner" + EXIT.format(ok="false")),
    ("validAmount", "post", "no_decision",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys recordInitialEstimate('C-0001', 'Consultation', -5.0, 'PR-01', StaffRole::PRACTITIONER)\n"
     "!create ex : CostEstimate\n!set ex.amount := -5.0\n!set ex.proposedServices := 'Consultation'\n"
     "!insert (sarah, ex) into PreparedBy\n!insert (course, ex) into CourseEstimates\n"
     "!delete (course, est1) from CurrentEstimate\n!insert (course, ex) into CurrentEstimate"
     + EXIT.format(ok="true")),
    ("failureRecordsNoDecision", "post", "no_decision",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys requestInsuranceApproval('C-0001', 'E-0001', 'POL-5001', 'PR-01', StaffRole::PRACTITIONER)\n"
     "!create dx : InsuranceDecision\n!set dx.status := DecisionStatus::DENIED\n!set dx.decidedAt := 20261122\n"
     "!insert (dx, pol) into MadeUnder\n!insert (est1, dx) into Decision" + EXIT.format(ok="false")),
    ("courseExists", "pre", "full",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys recordEstimateAgreement('C-9999', 'E-0001', FundingSource::SELF_PAY, 'PR-01', StaffRole::PRACTITIONER)"),
    ("practitionerExists", "pre", "no_contact",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys allocatePractitioner('C-0001', 'PR-99', 'RC-01', StaffRole::RECEPTIONIST)"),
    ("detailsComplete", "pre", "full",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys requestInitialTreatment(" + DAN_T.replace("'Okoye'", "''") + ", RequestChannel::ONLINE, 'web', StaffRole::NONE)"),
    ("walkInByReceptionist", "post", "full",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys requestInitialTreatment(" + DAN_T + ", RequestChannel::WALK_IN, 'PR-02', StaffRole::PRACTITIONER)\n"
     + NEW_DANIEL_COURSE + EXIT.format(ok="true")),
    ("newPatientNoDuplicate", "post", "full",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys requestInitialTreatment(" + AMIRA_T + ", RequestChannel::ONLINE, 'web', StaffRole::NONE)\n"
     "!create twin : Patient\n!set twin.patientId := 'P-1003'\n!set twin.details := " + AMIRA_T + "\n"
     + EXIT.format(ok="true")),
    ("courseCreated", "post", "full",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys requestInitialTreatment(" + DAN_T + ", RequestChannel::ONLINE, 'web', StaffRole::NONE)\n"
     "!create daniel : Patient\n!set daniel.patientId := 'P-1002'\n!set daniel.details := " + DAN_T + "\n"
     + EXIT.format(ok="true")),
    ("failureCreatesNothing", "post", "full",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys requestInitialTreatment(" + DAN_T + ", RequestChannel::ONLINE, 'web', StaffRole::NONE)\n"
     + NEW_DANIEL_COURSE + EXIT.format(ok="false")),
    ("snapshotSavedOnSuccess", "post", "no_review",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys printPatientHistory('C-0001', 'PR-01', StaffRole::PRACTITIONER)" + EXIT.format(ok="true")),
    ("failureSavesNoSnapshot", "post", "no_review",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys printPatientHistory('C-0001', 'PR-01', StaffRole::PRACTITIONER)\n"
     "!create s2 : HistorySnapshot\n!set s2.limitations := 'none'\n!insert (amira, s2) into Concerns"
     + EXIT.format(ok="false")),
    ("reviewOfThatSnapshot", "post", "no_review",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys recordHistoryReview('C-0001', 'S-0001', 'Penicillin allergy', 'Before 2019 missing', true, 'PR-01', StaffRole::PRACTITIONER)"
     + EXIT.format(ok="true")),
    ("receivedCopyOnly", "post", "no_review",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys recordHistoryReview('C-0001', 'S-0001', 'Penicillin allergy', 'Before 2019 missing', false, 'PR-01', StaffRole::PRACTITIONER)\n"
     + REVIEW_CMDS + EXIT.format(ok="true")),
    ("failureChangesNothing", "post", "no_review",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys recordHistoryReview('C-0001', 'S-0001', 'Penicillin allergy', 'Before 2019 missing', true, 'PR-01', StaffRole::PRACTITIONER)\n"
     + REVIEW_CMDS + EXIT.format(ok="false")),
    ("revisionMatches", "pre", "full",
     "!create store : InitiationStore\n!store.saveCourse(course, 0)\n!store.saveCourse(course, 0)"),
    ("decisionForThatEstimate", "post", "no_decision",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys requestInsuranceApproval('C-0001', 'E-0001', 'POL-5001', 'PR-01', StaffRole::PRACTITIONER)"
     + EXIT.format(ok="true")),
]

# The same system operations behaving correctly: no postcondition may fail.
GOOD = [
    ("recordEstimateAgreement (insured, approved)", "no_agreement",
     SYS_AGREE.format(f="INSURED") + NEW_AGR.format(f="INSURED")
     + "!insert (est1, agr) into Agreement" + EXIT.format(ok="true")),
    ("recordEstimateAgreement (refused, nothing written)", "no_agreement",
     SYS_AGREE.format(f="SELF_PAY") + EXIT.format(ok="false")),
    ("allocatePractitioner (receptionist)", "no_contact",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys allocatePractitioner('C-0001', 'PR-01', 'RC-01', StaffRole::RECEPTIONIST)\n"
     "!insert (course, sarah) into ContactPractitioner" + EXIT.format(ok="true")),
    ("requestInsuranceApproval (decision recorded)", "no_decision",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys requestInsuranceApproval('C-0001', 'E-0001', 'POL-5001', 'PR-01', StaffRole::PRACTITIONER)\n"
     "!create dec1 : InsuranceDecision\n!set dec1.status := DecisionStatus::APPROVED\n!set dec1.decidedAt := 20261122\n"
     "!insert (dec1, pol) into MadeUnder\n!insert (est1, dec1) into Decision" + EXIT.format(ok="true")),
    ("requestInitialTreatment (walk-in by receptionist)", "full",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys requestInitialTreatment(" + DAN_T + ", RequestChannel::WALK_IN, 'RC-01', StaffRole::RECEPTIONIST)\n"
     + NEW_DANIEL_COURSE + EXIT.format(ok="true")),
    ("printPatientHistory (snapshot saved)", "no_review",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys printPatientHistory('C-0001', 'PR-01', StaffRole::PRACTITIONER)\n"
     "!create s2 : HistorySnapshot\n!set s2.limitations := 'none'\n!insert (amira, s2) into Concerns"
     + EXIT.format(ok="true")),
    ("recordHistoryReview (received copy)", "no_review",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys recordHistoryReview('C-0001', 'S-0001', 'Penicillin allergy', 'Before 2019 missing', true, 'PR-01', StaffRole::PRACTITIONER)\n"
     + REVIEW_CMDS + EXIT.format(ok="true")),
    ("saveCourse (expected revision matches)", "full",
     "!create store : InitiationStore\n!store.saveCourse(course, 0)\n!store.saveCourse(course, 1)\n?course.revision"),
    ("allocatePractitioner (save unconfirmed, outcome unknown)", "no_contact",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys allocatePractitioner('C-0001', 'PR-01', 'RC-01', StaffRole::RECEPTIONIST)\n"
     "!insert (course, sarah) into ContactPractitioner\n"
     "!create res : Result\n!set res.ok := false\n!set res.error := 'SAVE_UNCONFIRMED'\n!opexit res\n"),
    ("allocatePractitioner (conflict: another session allocated first)", "no_contact",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys allocatePractitioner('C-0001', 'PR-01', 'RC-01', StaffRole::RECEPTIONIST)\n"
     "!insert (course, james) into ContactPractitioner\n"
     "!create res : Result\n!set res.ok := false\n!set res.error := 'CONFLICT'\n!opexit res\n"),
    ("recordInitialEstimate (revision added)", "no_decision",
     "!create sys : LHMPracticeManagementSystem\n"
     "!openter sys recordInitialEstimate('C-0001', 'Consultation only', 900.0, 'PR-01', StaffRole::PRACTITIONER)\n"
     "!create ex : CostEstimate\n!set ex.estimateId := 'E-0002'\n!set ex.amount := 900.0\n"
     "!set ex.proposedServices := 'Consultation only'\n!insert (sarah, ex) into PreparedBy\n"
     "!insert (course, ex) into CourseEstimates\n!delete (course, est1) from CurrentEstimate\n"
     "!insert (course, ex) into CurrentEstimate" + EXIT.format(ok="true")),
]


def run(script):
    path = os.path.join(OUT, "case.cmd")
    with open(path, "w") as f:
        f.write(script + "\ncheck\n")
    return subprocess.run([RUNNER, MODEL, path], capture_output=True, text=True).stdout


def violated(out, name, kind):
    if kind == "inv":
        return re.search(r"checking invariant \(\d+\) `\w+::" + name + r"': FAILED", out) is not None
    if kind == "pre":
        listed = re.search(r"^\s+" + name + r":", out, re.M) is not None and (
            "does not hold" in out or "do not hold" in out)
        return listed or f"precondition `{name}' is false" in out
    return f"postcondition `{name}' is false" in out


def main():
    if not os.access(RUNNER, os.X_OK):
        print(f"OCL runner not found: {RUNNER}\nSet OCL_RUNNER to a script that runs "
              "tools/OclCheck.java with the USE libraries (see ocl/README.md).")
        sys.exit(2)
    os.makedirs(OUT, exist_ok=True)
    rows, ok_all = [], True
    full = run(stage("full"))
    seed_ok = "invariants=OK" in full and "structure=OK" in full and "does not hold" not in full \
        and "is false" not in full and "do not hold" not in full
    rows.append(["SEED", "all", "main scenario", "all satisfied", "PASS" if seed_ok else "FAIL"])
    ok_all &= seed_ok
    for name, kind, st, cmds in CASES:
        out = run(stage(st) + "\n@-- break the rule\n" + cmds)
        hit = violated(out, name, kind)
        ok_all &= hit
        rows.append([name, kind, st, "violation detected", "PASS" if hit else "FAIL"])
        if not hit:
            print(out[-2500:])
    for label, st, cmds in GOOD:
        out = run(stage(st) + "\n" + cmds)
        clean = ("is false" not in out and "does not hold" not in out and "do not hold" not in out
                 and "structure=OK invariants=OK" in out)
        ok_all &= clean
        rows.append([label, "post", st, "no violation", "PASS" if clean else "FAIL"])
        if not clean:
            print(out[-2500:])
    with open(os.path.join(OUT, "ocl_check_results.csv"), "w", newline="") as f:
        w = csv.writer(f)
        w.writerow(["constraint", "kind", "start state", "expected", "result"])
        w.writerows(rows)
    passed = sum(r[-1] == "PASS" for r in rows)
    print(f"{passed}/{len(rows)} OCL checks passed")
    sys.exit(0 if ok_all else 1)


if __name__ == "__main__":
    main()
