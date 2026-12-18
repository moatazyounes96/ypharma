#!/usr/bin/env bash
# The three device legs, run in order, with the job failing only at the end.
#
# Why a script and not three lines in the workflow: android-emulator-runner runs each line of its
# script block as its own shell, so a variable set on one line does not exist on the next, and a
# multi-line if/fi is split into two shells (the first one dies with "end of file unexpected
# (expecting fi)"). Run 50217550128 showed exactly that: the echo printed three empty codes and the
# job was red for the shape of the script rather than for anything the app did.
#
# Each leg runs whatever the one before it did, every exit code is printed, and the script exits
# non-zero if any leg failed. A download defect stays a failure; it just stops hiding the screens.
set +e

cd "$(dirname "$0")/.." || exit 1

python3 ci/device_pack_sweep.py screens
PACK_RC=$?

python3 ci/device_sweep.py screens
WALK_RC=$?

YP_LOCALE=ar-EG python3 ci/device_sweep.py screens-ar
AR_RC=$?

echo "== device legs: pack=$PACK_RC walk=$WALK_RC arabic=$AR_RC"
if [ "$PACK_RC" -ne 0 ] || [ "$WALK_RC" -ne 0 ] || [ "$AR_RC" -ne 0 ]; then
  echo "::error title=device sweep::pack=$PACK_RC walk=$WALK_RC arabic=$AR_RC"
  exit 1
fi
echo "all three legs passed"
exit 0
