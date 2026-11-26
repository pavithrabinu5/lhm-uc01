"""Developer tool: reverse-engineers the compiled code and checks it against the A1 design.

It reads the compiled classes with the JDK's javap, then
  1. writes a PlantUML class diagram of the domain classes
     (docs/reverse/reverse-engineered.puml, rendered to PNG and SVG if PlantUML is installed), and
  2. checks every class, attribute and operation of the A1 class diagram against the code
     (docs/reverse/a1-conformance.csv), printing a summary.
Run from the project root after compiling: python3 tools/reverse_engineer.py
"""
import csv
import os
import re
import shutil
import subprocess
import sys

CLASSES = "target/classes"
OUT = "docs/reverse"
ROOT = "uk.ac.uwl.lhm"

# The A1 class diagram (A1 Figure 2): class -> (attributes, operations)
A1 = {
    "domain.Patient": (["patientId", "details"], []),
    "domain.AppointmentRequest": (["requestId", "receivedAt", "channel"], []),
    "domain.TreatmentCourse": (["courseId", "begunAt", "revision"],
                               ["allocateContact", "recordReview", "addEstimate",
                                "recordInsuranceDecision", "recordAgreement",
                                "isInitiationSatisfied"]),
    "domain.HistorySnapshot": (["snapshotId", "assembledAt", "limitations", "entries",
                                "documents"], []),
    "domain.HistoryReview": (["reviewId", "recordedAt", "findings", "limitations",
                              "printedCopyReceived"], []),
    "domain.CostEstimate": (["estimateId", "recordedAt", "proposedServices", "amount"], []),
    "domain.EstimateAgreement": (["agreementId", "recordedAt", "funding"], []),
    "domain.Practitioner": (["practitionerId", "displayName"], []),
    "domain.InsuranceDecision": (["decisionId", "status", "surcharge", "reason", "decidedAt"],
                                 []),
    "domain.InsurancePolicy": (["policyId", "policyNumber", "validUntil"], []),
    "domain.Insurer": (["insurerId", "name"], []),
    "domain.DecisionStatus": (["APPROVED", "DENIED"], []),
    "domain.FundingSource": (["SELF_PAY", "INSURED"], []),
    "treatment.InitiationOperations": ([], ["requestInitialTreatment",
                                            "listRequestsForAllocation",
                                            "getInitiationDetails", "listPractitioners",
                                            "allocatePractitioner", "printPatientHistory",
                                            "recordHistoryReview", "recordInitialEstimate",
                                            "requestInsuranceApproval",
                                            "recordEstimateAgreement"]),
    "treatment.LHMPracticeManagementSystem": (["store", "historyStore", "history", "access",
                                               "insurance"], []),
    "staffaccess.StaffAccessPolicy": ([], ["requirePermission"]),
    "clinicaldata.InitiationStore": ([], ["findPossiblePatients", "createInitiation",
                                          "listUnallocatedRequests", "loadCourse",
                                          "listPractitioners", "loadPractitioner",
                                          "loadPolicy", "saveCourse"]),
    "clinicaldata.HistoryStore": ([], ["loadEntries", "saveSnapshot", "loadSnapshot"]),
    "history.HistoryOperations": ([], ["printPatientHistory"]),
    "insurance.InsuranceGateway": ([], ["requestApproval"]),
    "edms.PatientDocumentSource": ([], ["fetchDocuments"]),
    "history.HistoryService": (["store", "documents", "report"], ["printPatientHistory"]),
    "edms.EDMSDocumentSource": ([], ["fetchDocuments"]),
    "history.PatientHistoryReport": (["printer"], ["print", "buildDocument"]),
    "history.CategoryIntervalHistoryReport": ([], ["buildDocument"]),
    "print.HistoryPrinter": ([], ["print"]),
    "print.LocalHistoryPrinter": ([], ["print"]),
    "print.NetworkHistoryPrinter": ([], ["print"]),
}
# A1 names an identifier attribute "<class>Id"; the code calls it "id" (with type <Class>Id).
ID_ALIASES = {f"{c[0].lower()}{c[1:]}Id": "id" for c in
              ["patient", "request", "course", "snapshot", "review", "estimate", "agreement",
               "practitioner", "decision", "policy", "insurer"]}

DIAGRAM = ["domain"]


def javap(class_names):
    out = subprocess.run(["javap", "-p", "-cp", CLASSES] + class_names, capture_output=True,
                         text=True, check=True).stdout
    members, current = {}, None
    for line in out.splitlines():
        head = re.match(r"^(?:public |final |abstract |\w+ )*(class|interface|enum) "
                        r"([\w.$]+)(?:<[^{]*?>)?(?: extends ([\w.$<>, ]+?))?"
                        r"(?: implements ([\w.$<>, ]+))? \{", line)
        if head:
            current = head.group(2)
            kind = head.group(1)
            if (head.group(3) or "").startswith("java.lang.Enum"):
                kind = "enum"
            if (head.group(3) or "").startswith("java.lang.Record"):
                kind = "record"
            members[current] = {"kind": kind, "extends": head.group(3) or "",
                                "implements": head.group(4) or "", "fields": [],
                                "methods": [], "abstract": " abstract " in f" {line}"}
            continue
        if current is None or not line.strip().endswith(";"):
            continue
        body = line.strip().rstrip(";")
        if "(" in body:
            name = re.search(r"([\w$]+)\(", body).group(1)
            members[current]["methods"].append((name, body))
        else:
            name = body.split()[-1]
            members[current]["fields"].append((name, body))
    return members


def all_classes():
    names = []
    for dirpath, _, files in os.walk(CLASSES):
        for f in files:
            if f.endswith(".class"):
                rel = os.path.relpath(os.path.join(dirpath, f), CLASSES)
                names.append(rel[:-6].replace(os.sep, "."))
    return sorted(names)


def short(t):
    t = re.sub(r"[\w.]+\.(\w+)", r"\1", t)
    return t.replace("$", ".")


def plantuml(members):
    lines = ["@startuml", "' Reverse-engineered from target/classes by tools/reverse_engineer.py",
             "hide empty members", "skinparam classAttributeIconSize 0",
             "skinparam monochrome true", "skinparam shadowing false",
             "skinparam defaultFontName Helvetica", "skinparam defaultFontSize 13",
             "skinparam nodesep 18", "skinparam ranksep 40"]
    shown = {n: m for n, m in members.items()
             if any(n == f"{ROOT}.{d}" or n.startswith(f"{ROOT}.{d}.") for d in DIAGRAM)
             and "$" not in n and not n.endswith("Id") and "Identifiers" not in n}
    simple = {n: n.split(".")[-1] for n in shown}
    for name, m in shown.items():
        kind = {"interface": "interface", "enum": "enum"}.get(m["kind"], "class")
        if m["kind"] == "class" and m["abstract"]:
            kind = "abstract class"
        lines.append(f"{kind} {simple[name]} {{")
        if m["kind"] == "enum":
            for f, body in m["fields"]:
                if "static final" in body and simple[name] in body and f.isupper() \
                        and not f.startswith("$"):
                    lines.append(f"  {f}")
        else:
            for f, body in m["fields"]:
                if "static" in body:
                    continue
                vis = "-" if "private" in body else "+"
                ftype = short(body.split()[-2])
                lines.append(f"  {vis}{f} : {ftype}")
            field_names = {f for f, _ in m["fields"]}
            for meth, body in m["methods"]:
                if "static" in body or meth in ("equals", "hashCode", "toString") \
                        or meth.startswith("lambda$") or meth in field_names \
                        or meth == simple[name]:
                    continue
                vis = "+" if body.startswith("public") else (
                    "#" if body.startswith("protected") else "~")
                lines.append(f"  {vis}{meth}()")
        lines.append("}")
    for name, m in shown.items():
        for f, body in m["fields"]:
            if "static" in body:
                continue
            for target, label in simple.items():
                if re.search(r"\b" + re.escape(target) + r"\b", body) and target != name:
                    many = "java.util.List" in body
                    lines.append(f"{simple[name]} --> \"{'0..*' if many else '1'}\" "
                                 f"{label} : {f}")
        parent = m["extends"].strip()
        if parent in simple:
            lines.append(f"{simple[parent]} <|-- {simple[name]}")
        for iface in [i.strip() for i in m["implements"].split(",") if i.strip()]:
            if iface in simple:
                lines.append(f"{simple[iface]} <|.. {simple[name]}")
    lines.append("@enduml")
    return "\n".join(lines) + "\n"


def conformance(members):
    rows, missing = [], 0
    for a1_class, (attrs, ops) in A1.items():
        full = f"{ROOT}.{a1_class}"
        m = members.get(full)
        if m is None:
            rows.append([a1_class, "class", a1_class, "MISSING"])
            missing += 1
            continue
        rows.append([a1_class, "class", a1_class, "present"])
        fields = {f for f, _ in m["fields"]}
        methods = {meth for meth, _ in m["methods"]}
        for a in attrs:
            found = a in fields or ID_ALIASES.get(a) in fields or a in methods
            rows.append([a1_class, "attribute", a, "present" if found else "MISSING"])
            missing += 0 if found else 1
        for o in ops:
            found = o in methods
            rows.append([a1_class, "operation", o, "present" if found else "MISSING"])
            missing += 0 if found else 1
    return rows, missing


def main():
    os.makedirs(OUT, exist_ok=True)
    members = javap(all_classes())
    with open(f"{OUT}/reverse-engineered.puml", "w") as f:
        f.write(plantuml(members))
    if shutil.which("plantuml"):
        for fmt in ("-tpng", "-tsvg"):
            subprocess.run(["plantuml", fmt, f"{OUT}/reverse-engineered.puml"], check=False,
                           capture_output=True)
    rows, missing = conformance(members)
    with open(f"{OUT}/a1-conformance.csv", "w", newline="") as f:
        w = csv.writer(f)
        w.writerow(["A1 class", "element", "name", "in code"])
        w.writerows(rows)
    kinds = {}
    for r in rows:
        kinds.setdefault(r[1], [0, 0])
        kinds[r[1]][0] += 1
        kinds[r[1]][1] += r[3] != "MISSING"
    for k, (total, ok) in kinds.items():
        print(f"A1 {k} elements found in code: {ok}/{total}")
    print(f"classes compiled: {len(members)}")
    sys.exit(1 if missing else 0)


if __name__ == "__main__":
    main()
