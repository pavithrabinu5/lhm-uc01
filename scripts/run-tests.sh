#!/usr/bin/env bash
# Compiles the application and runs every JUnit 5 test with the JUnit Platform Console Launcher.
# Needs only a JDK (17 or newer) and the JUnit console jar.
#   JUNIT_JAR  path to junit-platform-console-standalone-1.10.x.jar
#              (default: lib/junit-platform-console-standalone-1.10.1.jar)
# Usage: scripts/run-tests.sh [extra JUnit console options]
set -euo pipefail
cd "$(dirname "$0")/.."
JUNIT_JAR="${JUNIT_JAR:-lib/junit-platform-console-standalone-1.10.1.jar}"
if [ ! -f "$JUNIT_JAR" ]; then
  echo "JUnit console jar not found at $JUNIT_JAR (see README.md, Option B)." >&2
  exit 2
fi
rm -rf target/classes target/test-classes
mkdir -p target/classes target/test-classes
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d target/classes \
  $(find src/main/java -name '*.java')
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d target/test-classes \
  -cp "target/classes:$JUNIT_JAR" $(find src/test/java -name '*.java')
cp -r src/test/resources/. target/test-classes/ 2>/dev/null || true
java ${JAVA_AGENT:-} -jar "$JUNIT_JAR" execute \
  --class-path "target/classes:target/test-classes" \
  --scan-class-path target/test-classes \
  --disable-banner --details=tree --reports-dir target/test-reports "$@"
