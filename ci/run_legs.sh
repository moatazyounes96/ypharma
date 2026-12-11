#!/usr/bin/env bash
# Run the emulator legs, each one guarded.
#
# This lives in a file because the android-emulator-runner action feeds its `script:` to the device
# shell one line at a time (`/usr/bin/sh -c <line>`), so a function, a case or an if block spread over
# several lines never works: run 48699384845 lost both legs to "Syntax error: end of file unexpected".
set -uo pipefail

legs="${LEGS:-}"
[ -z "$legs" ] && legs=all
mkdir -p out
echo "legs=$legs" | tee out/legs.txt
echo "bulk budget: ${BULK_BUDGET_MIN:-60} min" | tee -a out/legs.txt

status=0
run_leg() {
  name="$1"; shift
  case "$legs" in
    all|"$name") ;;
    *) echo "== skip $name" | tee -a out/legs.txt; return 0 ;;
  esac
  echo "=== $name ===" | tee -a out/legs.txt
  if "$@"; then
    echo "$name exit=0" | tee -a out/legs.txt
  else
    rc=$?
    echo "$name exit=$rc" | tee -a out/legs.txt
    status=1
  fi
}

# A leg that hangs must not eat the job: every leg carries its own timeout. The diag leg is short by
# design, so it gets the tightest one.
run_leg diag    timeout 900  python3 ci/qa_diag_rowtap.py
run_leg suite   timeout 4200 python3 ci/qa.py
run_leg bulk    timeout 3600 python3 ci/qa_bulk.py
# Ten drugs the suite already exercises: does the search return the right drug with its company,
# form and strength. Main asked for this instead of another 105-drug attempt (2026-12-11 08:10).
run_leg bulk10  timeout 2400 env BULK_DRUGS_FILE=ci/qa_drugs10.tsv BULK_BUDGET_MIN=30 python3 ci/qa_bulk.py
run_leg account timeout 900  python3 ci/qa_account.py
run_leg arabic  timeout 900  python3 ci/qa_arabic_digits.py
# Needs no emulator: it asks the interaction function the same question the app asks.
run_leg interaction timeout 300 python3 ci/interaction_spelling.py

echo "leg status=$status" | tee -a out/legs.txt
exit 0
