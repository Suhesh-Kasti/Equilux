#!/usr/bin/env bash
# Quality gate. Usage: scripts/gate.sh quick|full
#   quick: assemble, unit tests, detekt, ktlint (run before every slice commit)
#   full : quick + android lint, instrumented tests, emoji scan, install and launch, jank report (run at phase gates)
set -uo pipefail
MODE="${1:-quick}"
FAILED=()

run() {
  local name="$1"; shift
  echo; echo "== $name"
  local out rc
  out="$("$@" 2>&1)"; rc=$?
  echo "$out" | tail -n 30
  if [ "$rc" -ne 0 ]; then
    echo "FAILED: $name"
    FAILED+=("$name")
  fi
}

run "assemble debug" ./gradlew :app:assembleDebug --console=plain
run "unit tests"     ./gradlew testDebugUnitTest :core:domain:test --console=plain
run "detekt"         ./gradlew detekt --console=plain
run "ktlint"         ./gradlew ktlintCheck --console=plain
run "emoji scan"     scripts/emoji-scan.sh

if [ "$MODE" = "full" ]; then
  run "android lint"       ./gradlew :app:lintDebug --console=plain
  run "instrumented tests" ./gradlew connectedDebugAndroidTest --console=plain
  run "install and launch" scripts/install-run.sh
  run "jank report"        scripts/jank-report.sh 10
fi

echo
if [ "${#FAILED[@]}" -eq 0 ]; then
  echo "GATE GREEN ($MODE)"
else
  echo "GATE RED ($MODE): ${FAILED[*]}"
  exit 1
fi
