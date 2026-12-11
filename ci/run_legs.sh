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
run_leg account timeout 900  python3 ci/qa_account.py
run_leg arabic  timeout 900  python3 ci/qa_arabic_digits.py
# Adds two medicines to the interactions screen: the suite's own legs add one each.
run_leg int_two timeout 600  python3 ci/qa_int_two.py
# Same flow on a pair the dataset is known to hold: the cross result must render it.
run_leg int_pair timeout 600 env INT_PAIR='Warfarin|Amiodarone' python3 ci/qa_int_two.py
run_leg int_pair2 timeout 600 env INT_PAIR='Ketolac|Coumadin' python3 ci/qa_int_two.py
# The three pairs the build lane measured straight from the function.
run_leg int_pairs3 timeout 900 python3 ci/qa_int_pairs.py

echo "leg status=$status" | tee -a out/legs.txt
exit 0
