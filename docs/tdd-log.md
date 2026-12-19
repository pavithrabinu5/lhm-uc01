# TDD log

| Phase | Change | Tests | Passed | Failed |
|---|---|---|---|---|
| red | common results, contracts and domain value types (tests first, stubs only) | 54 | 1 | 53 |
| green | common results, contracts and domain value types implemented | 54 | 54 | 0 |
| red | course creation, contact allocation, history snapshot and review rules (tests first) | 84 | 54 | 30 |
| green | course creation, contact allocation, history snapshot and review rules implemented | 84 | 84 | 0 |
| red | estimates, revisions, insurer decisions and the patient's agreement (tests first) | 133 | 84 | 49 |
| green | estimates, revisions, insurer decisions and agreement implemented; course copies are deep | 133 | 133 | 0 |
| red | staff access policy, clinical data stores and the model audit (tests first) | 173 | 133 | 40 |
| green | staff access policy, clinical data stores and model audit implemented | 173 | 173 | 0 |
| red | EDMS adapter, printers, history service and the Bridge report (tests first) | 191 | 173 | 18 |
| green | EDMS adapter, printers, history service and Bridge report implemented | 191 | 191 | 0 |
| red | insurance management gateway and simulated insurer (tests first) | 198 | 191 | 7 |
| green | insurance management gateway and simulated insurer implemented | 198 | 198 | 0 |
| red | system operations of UC01, tested through every A1 flow (tests first) | 227 | 198 | 29 |
| green | system operations implemented; every A1 flow passes end to end | 227 | 227 | 0 |
| green | robustness, system contract, architecture and OCL traceability tests added (all pass) | 247 | 247 | 0 |
| green | console demonstration of UC01 with a smoke test | 248 | 248 | 0 |
| refactor | remove the redundant copyReceived check from TreatmentCourse (the review invariant enforces it); add a test that every constraint name in the code exists in the OCL | 249 | 249 | 0 |
| refactor | traceability tests now require the full constraint name in a check and a test of the same operation; the insured scenario asserts its revision | 249 | 249 | 0 |
| green | test: surcharge decision table also covers a denial with 5.00 | 250 | 250 | 0 |
| refactor | rename the root package from uk.ac.uwl.lhm to lhm (no behaviour change) | 250 | 250 | 0 |
| red | tests for the review findings: allocation returns saved state, no estimate after agreement (receiver stays valid), surcharge only for insured agreements | 254 | 249 | 5 |
| green | review fixes: allocation returns the saved view; addEstimate pre noAgreementYet keeps a refused course valid; surcharge confirmed only for insured agreements; OCL failure posts exclude CONFLICT; quality script fails on any failed stage; OCL runner documented | 254 | 254 | 0 |
| refactor | documentation and tooling only: @param tags on record constructors (javadoc clean on JDK 17 and 21), OCL comment states that system contracts cover only calls meeting their preconditions, quality script checks that each Checkstyle run completed | 254 | 254 | 0 |
| red | test: an undated or untitled EDMS record must give a failure result, not a crash | 255 | 254 | 1 |
| green | an incomplete EDMS record (no date or title) is a retrieval failure; README describes Amira's two EDMS documents correctly | 255 | 255 | 0 |
| red | tests: an undated EDMS document is printed as a gap with a limitation (A1 8, 8.1); a failed store read is a RETRIEVAL_FAILED result, including the contact check (A1 5.1, 3.1) | 259 | 254 | 5 |
| green | an undated EDMS document is printed under 'date not recorded' and named in the snapshot limitations (A1 8, 8.1); failed store reads, including the contact check, give RETRIEVAL_FAILED (A1 5.1, 3.1); HistoryService Javadoc states print-before-save reverses A1 2.4/3.2 (D1); quality.sh all stages pass, 86/86 OCL checks | 259 | 259 | 0 |
| refactor | split LHMPracticeManagementSystem.change into loadExisting and save (complexity 11 to 9, no behaviour change); indentation that Checkstyle 8.36 flagged | 259 | 259 | 0 |
| red | test: requestInsuranceApproval after the agreement must be refused before the insurer is asked, with nothing saved (A1 12.1: the insurer is asked only before agreement) | 260 | 259 | 1 |
| green | requestInsuranceApproval refuses an already agreed estimate (RULE_VIOLATED) before contacting the insurer; OCL comment cites OCL 2.4 section 7.5.3 for default role names | 260 | 260 | 0 |
