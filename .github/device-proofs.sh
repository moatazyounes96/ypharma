#!/bin/bash
# One device proof class per run.
#
# Two proof classes in one job is the one configuration that has hung twice (runs 49111134776 and
# 49113523868, both stuck in this step for 24 minutes or more against a step that normally takes
# nine). One class per dispatch has never hung and finishes in about three minutes. So this script
# runs exactly the class named in PROOF_CLASS and nothing else, and a workflow dispatch is one
# class. The restructure the release gate needed is the same one the lane needs.
#
# This used to live inline in the workflow's `script:` block, and the emulator action runs that
# block one line at a time in its own `sh -c`. That broke three things at once: `status=0` set in
# one line was empty in the next ("exit: Illegal number:" in run 49107982553), a `for ... do` split
# across lines died with "end of file unexpected (expecting done)", and the class exit lines printed
# blank. One file, one shell, so a variable and an exit code survive to the end of the run.
set -o pipefail
status=0

CLASS="${PROOF_CLASS:-com.younes.pharmadex.DoseAndSearchDeviceTest}"
SHORT="${CLASS##*.}"
LOG="device-${SHORT}.log"
RESULTS="results-${SHORT}"

echo "=== proof class: $CLASS (log $LOG, results $RESULTS)"

# Executed and failed counts, from the JUnit XML the runner writes - not from an exit code and not
# from a marker in the log. A class that runs zero tests is a failure here, so a gradle cache that
# skips the class cannot produce a green: the count is the proof of execution.
report_class() {
  dir="$1"; name="$2"
  files=$(ls "$dir"/*/*.xml "$dir"/*.xml 2>/dev/null)
  if [ -z "$files" ]; then echo "::error::$name wrote no JUnit XML at all"; return 1; fi
  tests=$(grep -ho 'tests="[0-9]*"' $files 2>/dev/null | grep -o '[0-9]*' | awk '{s+=$1} END {print s+0}')
  fails=$(grep -ho 'failures="[0-9]*"' $files 2>/dev/null | grep -o '[0-9]*' | awk '{s+=$1} END {print s+0}')
  errs=$(grep -ho 'errors="[0-9]*"' $files 2>/dev/null | grep -o '[0-9]*' | awk '{s+=$1} END {print s+0}')
  echo "class $name: executed=$tests failures=$fails errors=$errs"
  grep -h -o 'message="[^"]*"' $files 2>/dev/null | head -10 || true
  if [ "$tests" = "0" ]; then echo "::error::$name executed zero tests"; return 1; fi
  return 0
}

# One line on purpose: this script is written to a file and run by a shell that takes a
# trailing backslash literally, which made gradle look for a task named "\".
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class="$CLASS" --stacktrace 2>&1 | tee "$LOG" | tail -80 || status=$?
echo "--- $SHORT class exit: $status"
rm -rf "$RESULTS"; cp -r app/build/outputs/androidTest-results/connected "$RESULTS" 2>/dev/null || true
report_class "$RESULTS" "$SHORT" || status=1

echo '--- which tests ran and how they ended:'
grep -E 'STARTED|FAILED|PASSED|Tests on|tests completed|DEPTPROOF' "$LOG" | tail -40 || true
echo '--- what each failure actually said (from the JUnit XML, because connectedAndroidTest does not print it):'
grep -h -o 'message="[^"]*"' "$RESULTS"/debug/*.xml "$RESULTS"/*.xml 2>/dev/null | head -20 || true
grep -h -E 'at com\.younes\.pharmadex' "$RESULTS"/debug/*.xml "$RESULTS"/*.xml 2>/dev/null | head -10 || true
echo '--- per-department counts printed by the test, when this is that class:'
grep -E 'DEPTPROOF' "$LOG" | tail -30 || true

echo '--- the frames the tests wrote:'
# The tests write their frames to the app's own files dir; on this image
# getExternalFilesDir came back null once and the earlier pull of the external path found
# nothing, so collect from internal storage through run-as, which needs no permission.
mkdir -p ./device-frames
# No 2>/dev/null here: a silent run-as is how two runs reported "no frames" without saying why.
echo "--- run-as listing (stderr visible on purpose):"
adb shell run-as com.pharmadex.app ls -l files; echo "run-as exit: $?"
echo "--- external files dir:"
adb shell ls -l /sdcard/Android/data/com.pharmadex.app/files 2>&1 | head -20; echo "external exit: $?"
for f in $(adb shell run-as com.pharmadex.app ls files 2>/dev/null | tr -d '\r'); do adb exec-out run-as com.pharmadex.app cat "files/$f" > "./device-frames/$f" || true; done
adb pull /sdcard/Android/data/com.pharmadex.app/files ./device-frames-external 2>/dev/null || true
cp -n ./device-frames-external/*.png ./device-frames/ 2>/dev/null || true
ls -l ./device-frames || true
exit "$status"
