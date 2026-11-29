# LHM UC01: Initiate Treatment Course for a New Patient

CP6UA19O Applied Software Engineering, Assignment 2 (Component Software Development).
Java 17 implementation of the use case designed in Assignment 1, with its OCL specification
and tests. There is no GUI (the brief does not require one); a console demonstration runs the
use case.

## Requirements

* JDK 17 or newer (`java -version`, `javac -version`).
* Either Maven 3.8+ (Option A), or the JUnit console jar (Option B). The application itself
  has no third-party dependencies; JUnit 5 is used only by the tests.

## Option A: with Maven

```
mvn test                    # compile and run all the tests
mvn -q compile exec:java    # run the console demonstration
mvn -Pcoverage verify       # tests plus a JaCoCo coverage report in target/site/jacoco
```

## Option B: with the JDK only

1. Download `junit-platform-console-standalone-1.10.1.jar` from Maven Central
   (https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.10.1/)
   into a folder named `lib` in this project.
2. Run the tests: `scripts/run-tests.sh` (macOS, Linux) or `scripts\run-tests.bat` (Windows).
3. Run the demonstration: `scripts/run-demo.sh` or `scripts\run-demo.bat`.

Each script compiles with `-Xlint:all -Werror`, so a compiler warning fails the build.

## Structure: packages follow the A1 component model (Composition A)

| Package | A1 component | Contents |
|---|---|---|
| `treatment` | Treatment Management | `InitiationOperations` (10 system operations), `LHMPracticeManagementSystem`, views |
| `domain` | domain classes of the A1 class diagram | `TreatmentCourse` and the other 10 domain classes, value types, OCL invariant checks |
| `clinicaldata` | Clinical Data | `InitiationStore`, `HistoryStore`, in-memory stores, `ModelAudit` |
| `staffaccess` | Staff Access | `StaffAccessPolicy`, `RoleBasedAccessPolicy` |
| `history` | History Reporting | `HistoryOperations`, `HistoryService`, Bridge abstraction and refined abstraction |
| `print` | Local Print, Network Print | `HistoryPrinter` (Bridge implementor) and the two concrete printers |
| `edms` | EDMS Access | `PatientDocumentSource`, `EDMSDocumentSource` adapter |
| `insurance` | Insurance Management | `InsuranceGateway`, `InsuranceManagement` |
| `external` | External EDMS, External Insurer | simulators used by the demonstration and tests |
| `common` | (shared) | `Result`, `ErrorCode`, `Contract` (OCL runtime checks), identifier source |
| `app` | composition root | `LhmSystemFactory`, `SeedData`, `Main` |

`ArchitectureTest` fails the build if a package depends on a component it does not require in A1.

## Test data

`app/SeedData.java` (all invented): practitioners Dr Sarah Patel (PR-01), Dr James Lee (PR-02)
and Dr Priya Nair (PR-03); Amira Hassan (new, insured with Thames Health Insurance; two EDMS
documents: a referral letter and a vaccination record); Daniel Okoye (new, no history anywhere);
Grace Smith (an existing patient, used to show duplicate detection). The clock is fixed, so
identifiers and output are repeatable.

## OCL

`ocl/LHM_UC01.use` is the OCL specification (34 invariants, 25 preconditions, 32
postconditions), checked with the USE tool; see `ocl/README.md`. Every constraint is
implemented under its OCL name and named by a test (`OclTraceabilityTest`).

## Development records

* `docs/tdd-log.md`: test counts at every red and green step (the git history has the commits).
* `docs/demo-output.txt`: output of the demonstration.
* `docs/reverse/`: class diagram reverse-engineered from the compiled code, and the check of
  the code against every A1 class, attribute and operation.
* `scripts/quality.sh`: optional developer quality report (Checkstyle, coverage, Javadoc, complexity,
  OCL); it exits with status 1 if any stage fails or a tool is missing;
  it needs locally installed tools and is not needed to run the system.
