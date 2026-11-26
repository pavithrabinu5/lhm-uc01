#!/usr/bin/env bash
# Developer quality gate. It is not needed to build, test or run the system; it uses tools
# installed on the developer's machine:
#   checkstyle        Checkstyle 8.36+ command line
#   JACOCO_AGENT      path to jacocoagent.jar        JACOCO_CP  JaCoCo core/report + ASM jars
#   OCL_RUNNER        script running the USE OCL tool headless (see ocl/README.md)
# Results are written to target/quality/.
set -uo pipefail
cd "$(dirname "$0")/.."
Q=target/quality
rm -rf "$Q" && mkdir -p "$Q"

echo "1. Style (Google Java Style, config/checkstyle.xml)"
checkstyle -c config/checkstyle.xml src/main/java src/test/java tools > "$Q/checkstyle.txt" 2>/dev/null
echo "   warnings: $(grep -c '^\[WARN\]' "$Q/checkstyle.txt")"

echo "2. Tests with branch coverage (JaCoCo)"
JAVA_AGENT="-javaagent:${JACOCO_AGENT}=destfile=target/jacoco.exec" scripts/run-tests.sh \
  --details=summary > "$Q/tests.txt" 2>&1
grep -E 'tests (found|successful|failed)' "$Q/tests.txt" | sed 's/^/   /'
mkdir -p target/tools
javac -nowarn -d target/tools -cp "$JACOCO_CP" tools/CoverageReport.java
java -cp "target/tools:$JACOCO_CP" CoverageReport target/jacoco.exec target/classes \
  src/main/java "$Q/coverage" "LHM UC01" | sed 's/^/   /'

echo "3. Documentation (javadoc with all doclint checks)"
javadoc -Xdoclint:all -quiet -d target/apidocs -sourcepath src/main/java \
  -subpackages uk.ac.uwl.lhm > "$Q/javadoc.txt" 2>&1
echo "   javadoc warnings and errors: $(grep -cE 'warning|error' "$Q/javadoc.txt")"

echo "4. Cyclomatic complexity per method"
checkstyle -c config/metrics.xml src/main/java 2>/dev/null \
  | sed -n 's/.*Cyclomatic Complexity is \([0-9]*\).*/\1/p' > "$Q/complexity.txt"
sort -n "$Q/complexity.txt" | awk '{a[NR]=$1; s+=$1} END {if (NR) printf \
  "   methods with branches: %d, mean %.1f, max %d\n", NR, s/NR, a[NR]}'

echo "5. OCL specification checked with USE"
python3 ocl/run_ocl_checks.py | tail -1 | sed 's/^/   /'
cp ocl/results/ocl_check_results.csv "$Q/"
