#!/usr/bin/env bash
# Compiles the application and runs the console demonstration of UC01. Needs only a JDK 17+.
set -euo pipefail
cd "$(dirname "$0")/.."
rm -rf target/classes && mkdir -p target/classes
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d target/classes \
  $(find src/main/java -name '*.java')
java -cp target/classes uk.ac.uwl.lhm.app.Main
