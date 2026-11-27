#!/usr/bin/env bash
# Optional developer quality report. It is not needed to build, test or run the system; it uses
# tools installed on the developer's machine:
#   checkstyle        Checkstyle 8.36+ command line
#   JACOCO_AGENT      path to jacocoagent.jar        JACOCO_CP  JaCoCo core/report + ASM jars
#   OCL_RUNNER        script running the USE OCL tool headless (see ocl/README.md)
# Results are written to target/quality/. Each stage is marked PASS or FAIL; the script exits
# with status 1 if any stage failed or a required tool is missing, so a zero count is never
# reported for a tool that did not run.
set -uo pipefail
cd "$(dirname "$0")/.."
Q=target/quality
rm -rf "$Q" && mkdir -p "$Q"
FAILED=()

result() { # stage name, 0 = pass
  if [ "$2" -eq 0 ]; then echo "   PASS"; else echo "   FAIL"; FAILED+=("$1"); fi
}

need() { # fail the whole run early if a tool or setting is missing
  for t in "$@"; do
    case "$t" in
      JACOCO_AGENT|JACOCO_CP) [ -n "${!t:-}" ] || { echo "missing setting: $t"; exit 1; } ;;
      *) command -v "$t" > /dev/null || { echo "missing tool: $t"; exit 1; } ;;
    esac
  done
}
need checkstyle javac java javadoc python3 JACOCO_AGENT JACOCO_CP

echo "1. Style (Google Java Style, config/checkstyle.xml)"
checkstyle -c config/checkstyle.xml src/main/java src/test/java tools > "$Q/checkstyle.txt" 2>&1
status=$?
warnings=$(grep -c '^\[WARN\]' "$Q/checkstyle.txt")
finished=$(grep -c '^Audit done' "$Q/checkstyle.txt")
echo "   warnings: $warnings"
result style $(( status != 0 || finished == 0 || warnings != 0 ))

echo "2. Tests with branch coverage (JaCoCo)"
JAVA_AGENT="-javaagent:${JACOCO_AGENT}=destfile=target/jacoco.exec" scripts/run-tests.sh \
  --details=summary > "$Q/tests.txt" 2>&1
status=$?
grep -E 'tests (found|successful|failed)' "$Q/tests.txt" | sed 's/^/   /'
mkdir -p target/tools
javac -nowarn -d target/tools -cp "$JACOCO_CP" tools/CoverageReport.java \
  && java -cp "target/tools:$JACOCO_CP" CoverageReport target/jacoco.exec target/classes \
       src/main/java "$Q/coverage" "LHM UC01" | sed 's/^/   /'
coverage=$?
result tests $(( status != 0 || coverage != 0 ))

echo "3. Documentation (javadoc with all doclint checks)"
javadoc -Xdoclint:all -quiet -d target/apidocs -sourcepath src/main/java \
  -subpackages lhm > "$Q/javadoc.txt" 2>&1
status=$?
problems=$(grep -cE 'warning|error' "$Q/javadoc.txt")
echo "   javadoc warnings and errors: $problems"
result javadoc $(( status != 0 || problems != 0 ))

echo "4. Cyclomatic complexity per method"
checkstyle -c config/metrics.xml src/main/java > "$Q/metrics.txt" 2>&1
status=$?
finished=$(grep -c '^Audit done' "$Q/metrics.txt")
sed -n 's/.*Cyclomatic Complexity is \([0-9]*\).*/\1/p' "$Q/metrics.txt" > "$Q/complexity.txt"
methods=$(wc -l < "$Q/complexity.txt")
sort -n "$Q/complexity.txt" | awk '{a[NR]=$1; s+=$1} END {if (NR) printf \
  "   methods with branches: %d, mean %.1f, max %d\n", NR, s/NR, a[NR]}'
# The metrics configuration reports every method with branches (as information) on purpose, so
# the stage fails only if Checkstyle did not run to completion or measured nothing.
result complexity $(( status != 0 || finished == 0 || methods == 0 ))

echo "5. OCL specification checked with USE"
python3 ocl/run_ocl_checks.py > "$Q/ocl.txt" 2>&1
status=$?
tail -1 "$Q/ocl.txt" | sed 's/^/   /'
cp ocl/results/ocl_check_results.csv "$Q/" 2> /dev/null
result ocl "$status"

if [ ${#FAILED[@]} -eq 0 ]; then
  echo "All stages passed."
else
  echo "Failed stages: ${FAILED[*]}"
  exit 1
fi
