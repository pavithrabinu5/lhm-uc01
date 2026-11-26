#!/usr/bin/env bash
# Records one step of the test-driven development cycle.
# Runs the whole test suite, appends the counts to docs/tdd-log.md and commits.
# Usage: scripts/tdd-commit.sh red|green|refactor "message"
set -uo pipefail
cd "$(dirname "$0")/.."
phase="$1"; msg="$2"
out=$(scripts/run-tests.sh --details=summary 2>&1)
found=$(echo "$out" | sed -n 's/^\[ *\([0-9]*\) tests found.*/\1/p')
passed=$(echo "$out" | sed -n 's/^\[ *\([0-9]*\) tests successful.*/\1/p')
failed=$(echo "$out" | sed -n 's/^\[ *\([0-9]*\) tests failed.*/\1/p')
if [ -z "$found" ]; then echo "$out" | tail -30; echo "build did not run tests" >&2; exit 1; fi
if [ "$phase" = "red" ] && [ "$failed" = "0" ]; then echo "red step expected failing tests" >&2; exit 1; fi
if [ "$phase" != "red" ] && [ "$failed" != "0" ]; then echo "$out" | grep -B2 -A6 '✘' | head -60; echo "$phase step needs all tests passing" >&2; exit 1; fi
[ -f docs/tdd-log.md ] || printf '# TDD log\n\n| Phase | Change | Tests | Passed | Failed |\n|---|---|---|---|---|\n' > docs/tdd-log.md
printf '| %s | %s | %s | %s | %s |\n' "$phase" "$msg" "$found" "$passed" "$failed" >> docs/tdd-log.md
git add -A
git commit -q -m "$phase: $msg" -m "Tests: $found found, $passed passed, $failed failed." -m "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
Claude-Session: https://claude.ai/code/session_017yWgvZQFDryhfGCj2GkbcR"
echo "$phase committed: $found tests, $passed passed, $failed failed"
