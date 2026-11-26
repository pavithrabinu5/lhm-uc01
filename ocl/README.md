# OCL specification of UC01

* `LHM_UC01.use`: the A1 class model with its multiplicities and every OCL invariant,
  precondition and postcondition, in the syntax of the USE tool
  (UML-based Specification Environment, https://github.com/useocl/use).
* `seed_main_scenario.cmd`: the main success scenario for an insured patient, built through the
  domain operations; every constraint holds in the final state.
* `run_ocl_checks.py`: for each constraint, starts from a stage of the seed scenario, breaks that
  one rule and checks that USE reports it; also checks that correct behaviour breaks nothing.
  Results: `results/ocl_check_results.csv`.

To check the model with USE itself: `use -nogui LHM_UC01.use`, then enter the `!`, `check` and
`?` commands from the .cmd file (lines starting with `@` are labels for the headless runner
`tools/OclCheck.java`, which `run_ocl_checks.py` calls through the `OCL_RUNNER` script).

Dates are written as Integer yyyymmdd and money as Real, because USE has no Date or decimal type;
the Java code uses `Instant`/`LocalDate` and `BigDecimal`.
