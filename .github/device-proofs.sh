#!/bin/bash
# The device proofs, in one shell.
#
# This used to live inline in the workflow's `script:` block, and the emulator action runs that
# block one line at a time in its own `sh -c`. That broke three things at once: `status=0` set in
# one line was empty in the next ("exit: Illegal number:" in run 49107982553), a `for ... do` split
# across lines died with "end of file unexpected (expecting done)", and the class exit lines printed
# blank. One file, one shell, so a variable and an exit code survive to the end of the run.
set -o pipefail
status=0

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
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.younes.ypharma.DoseAndSearchDeviceTest --stacktrace 2>&1 | tee device.log | tail -80 || status=$?
            echo "--- dose-and-search class exit: $status"
            rm -rf results-dose; cp -r app/build/outputs/androidTest-results/connected results-dose 2>/dev/null || true
            report_class results-dose DoseAndSearchDeviceTest || status=1
echo "--- dose-and-search class exit: $status"
cp -r app/build/outputs/androidTest-results/connected /tmp/results-dose 2>/dev/null || true
echo '--- which tests ran and how they ended:'
grep -E 'STARTED|FAILED|PASSED|Tests on|tests completed' device.log | tail -30 || true
echo '--- what each failure actually said (from the JUnit XML, because connectedAndroidTest does not print it):'
grep -h -o 'message="[^"]*"' app/build/outputs/androidTest-results/connected/debug/*.xml app/build/outputs/androidTest-results/connected/*.xml 2>/dev/null | head -20 || true
grep -h -E 'at com\.younes\.ypharma' app/build/outputs/androidTest-results/connected/debug/*.xml app/build/outputs/androidTest-results/connected/*.xml 2>/dev/null | head -10 || true
# Seven-department proof, its own gradle run and its own log so a failure here cannot
# hide the dose proofs above or be hidden by them. The per-code counts are printed by
# the test itself as DEPTPROOF lines.
echo '=== seven-department proof (separate run) ==='
dept=0
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.younes.ypharma.SevenDepartmentsDeviceTest --stacktrace 2>&1 | tee dept.log | tail -60 || dept=$?
            echo "--- seven-department class exit: $dept"
            rm -rf results-dept; cp -r app/build/outputs/androidTest-results/connected results-dept 2>/dev/null || true
            report_class results-dept SevenDepartmentsDeviceTest || dept=1
echo '--- per-department counts printed by the test:'
grep -E 'DEPTPROOF|FAILED|Tests on|tests completed' dept.log | tail -30 || true
echo '--- what each department-proof failure actually said:'
grep -h -o 'message="[^"]*"' app/build/outputs/androidTest-results/connected/debug/*.xml app/build/outputs/androidTest-results/connected/*.xml 2>/dev/null | head -20 || true
echo "--- seven-department class exit: $dept"
if [ "$dept" -ne 0 ]; then echo "seven-department proof FAILED (exit $dept)"; fi
if [ "$status" -eq 0 ] && [ "$dept" -ne 0 ]; then status=$dept; fi
echo '--- the frames the tests wrote:'
# The tests write their frames to the app's own files dir; on this image
# getExternalFilesDir came back null once and the earlier pull of the external path found
# nothing, so collect from internal storage through run-as, which needs no permission.
mkdir -p ./device-frames
# No 2>/dev/null here: a silent run-as is how two runs reported "no frames" without saying why.
            echo "--- run-as listing (stderr visible on purpose):"
            adb shell run-as com.ypharma.app ls -l files; echo "run-as exit: $?"
            echo "--- external files dir:"
            adb shell ls -l /sdcard/Android/data/com.ypharma.app/files 2>&1 | head -20; echo "external exit: $?"
# One line, no line-broken loop: this script is written to a file and each line runs on
# its own, so a "for ... do" split across lines ends with "syntax error: end of file
# unexpected (expecting done)" and the whole harness reports nothing (seen 49099793852).
for f in $(adb shell run-as com.ypharma.app ls files 2>/dev/null | tr -d '\r'); do adb exec-out run-as com.ypharma.app cat "files/$f" > "./device-frames/$f" || true; done
adb pull /sdcard/Android/data/com.ypharma.app/files ./device-frames-external 2>/dev/null || true
cp -n ./device-frames-external/*.png ./device-frames/ 2>/dev/null || true
ls -l ./device-frames || true
exit "$status"
