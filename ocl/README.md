# OCL specification of UC01

* `LHM_UC01.use`: the A1 class model with its multiplicities and every OCL invariant,
  precondition and postcondition, in the syntax of the USE tool
  (UML-based Specification Environment, https://github.com/useocl/use).
* `seed_main_scenario.cmd`: the main success scenario for an insured patient, built through the
  domain operations; every constraint holds in the final state.
* `run_ocl_checks.py`: for each constraint, starts from a stage of the seed scenario, breaks that
  one rule and checks that USE reports it; also checks that correct behaviour breaks nothing.
  Results: `results/ocl_check_results.csv`.

USE is not bundled with this project. To check the model by hand, install USE and run
`use -nogui LHM_UC01.use`, then enter the `!`, `check` and `?` commands from the .cmd file
(lines starting with `@` are labels for the headless runner).

To run all the checks automatically:

1. Build USE's `use-core` from https://github.com/useocl/use and compile
   `tools/OclCheck.java` against it.
2. Create a launcher script that runs `java -cp <OclCheck classes>:<use-core classes and its
   libraries> OclCheck "$@"`, make it executable, and point `OCL_RUNNER` at it.
3. Run `OCL_RUNNER=/path/to/launcher python3 ocl/run_ocl_checks.py` from the project root.

The script exits with status 2 if the launcher is missing and 1 if any check fails.

Dates are written as Integer yyyymmdd and money as Real, because USE has no Date or decimal type;
the Java code uses `Instant`/`LocalDate` and `BigDecimal`.
