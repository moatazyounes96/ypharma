#!/bin/sh
# Captures the screens that a shot test cannot draw: they read the pack and take no state parameter.
#
# The pack is seeded into the app's own files before the app starts, so every list on every screen
# holds the real catalogue. Screens are opened by their own labels - the label is read out of the
# accessibility dump and tapped at its centre - so a screen that moves still gets found. A screen
# that cannot be reached is recorded as such and the walk carries on; nothing here invents a frame.
set -u
set -x

PKG=com.pharmadex.app
OUT=capture-out
mkdir -p "$OUT"

adb wait-for-device
# A phone profile before anything is captured. The AVD is 320x640 at density 160, which is a 320dp
# screen; his Redmi Note 9 Pro is about 393dp wide, so every frame from the default profile is
# cramped in a way his phone never is (main, 29 Dec 2026). 1080x2400 at 440 dpi is 393x873 dp.
adb shell wm size 1080x2400 > "$OUT/display.txt" 2>&1 || true
adb shell wm density 440 >> "$OUT/display.txt" 2>&1 || true
adb shell wm size >> "$OUT/display.txt" 2>&1 || true
adb shell wm density >> "$OUT/display.txt" 2>&1 || true
sleep 3
adb shell input keyevent 82 >/dev/null 2>&1 || true

echo "installing"
adb install -r app/build/outputs/apk/debug/app-debug.apk > "$OUT/install.txt" 2>&1
grep -q Success "$OUT/install.txt" || { echo "install failed"; cat "$OUT/install.txt"; exit 1; }

echo "seeding the pack"
adb push medicines.v1.db /data/local/tmp/medicines.v1.db >/dev/null
adb push medicines.v1.version /data/local/tmp/medicines.v1.version >/dev/null
adb shell chmod 644 /data/local/tmp/medicines.v1.db /data/local/tmp/medicines.v1.version
# Where the app actually keeps its files, asked of the device rather than assumed, and every error
# kept verbatim: a seed that fails silently is a run that photographs empty screens and calls it data.
{
  echo "package: $(adb shell pm path $PKG 2>&1)"
  echo "debuggable: $(adb shell dumpsys package $PKG 2>&1 | grep -i -m1 debuggable)"
  echo "run-as pwd: $(adb shell run-as $PKG pwd 2>&1)"
  echo "files dir: $(adb shell run-as $PKG sh -c 'echo \$PWD/files' 2>&1)"
} > "$OUT/seed-probe.txt" 2>&1
adb shell run-as $PKG mkdir -p files > "$OUT/seed-mkdir.txt" 2>&1 || echo "mkdir failed" >> "$OUT/seed-mkdir.txt"
# The app's own user cannot read /data/local/tmp (run-as pwd works, but the copy from there failed),
# so the bytes are piped through adb's stdin into the app's own directory instead.
#
# The whole command is quoted for adb, so the device shell hands `sh -c 'cat > files/...'` to run-as
# with its redirect inside. Written unquoted, the redirect was interpreted by the device's shell
# before run-as ran, the write went to a path the shell user cannot touch, and the seed failed while
# the run carried on photographing empty screens (run 52554413632, 29 Dec 2026).
adb shell "run-as $PKG sh -c 'cat > files/medicines.v1.db'" < medicines.v1.db || echo "seed db failed" >> "$OUT/seed-mkdir.txt"
adb shell "run-as $PKG sh -c 'cat > files/medicines.v1.version'" < medicines.v1.version || echo "seed version failed" >> "$OUT/seed-mkdir.txt"
# The dose calculator reads its own part, not the medicines one (DeviceDb.hasDatabase(Part.Doses)), so
# the doses part is seeded beside medicines or that screen can only ever say "not available".
if [ -f doses.v1.db ] && [ -f doses.v1.version ]; then
  adb shell "run-as $PKG sh -c 'cat > files/doses.v1.db'" < doses.v1.db || echo "seed doses db failed" >> "$OUT/seed-mkdir.txt"
  adb shell "run-as $PKG sh -c 'cat > files/doses.v1.version'" < doses.v1.version || echo "seed doses version failed" >> "$OUT/seed-mkdir.txt"
else
  echo "SEED MISS: no doses part built, the calculator frame will show the unavailable card" >> "$OUT/misses.txt"
fi
adb shell run-as $PKG ls -l files > "$OUT/seeded.txt" 2>&1 || true
cat "$OUT/seeded.txt"
# A seed that did not land is recorded as a miss and the walk carries on: a run that reaches the
# screens without the pack still gives the loading and empty states, which are worth having (main,
# 29 Dec 2026). What it must not do is call an empty list a result.
adb shell "run-as $PKG sh -c 'test -s files/medicines.v1.db'" || echo "SEED MISS: files/medicines.v1.db is missing or empty" >> "$OUT/misses.txt"
adb shell "run-as $PKG sh -c 'test -s files/doses.v1.db'" || echo "SEED MISS: files/doses.v1.db is missing or empty" >> "$OUT/misses.txt"

launch() {
  adb shell am force-stop $PKG >/dev/null 2>&1 || true
  adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 || true
  sleep 6
}

dump() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1 || true
}

# tap_label <text> [exact]: taps the first node whose text or description contains the string.
tap_label() {
  dump
  COORDS=$(python3 - "$1" <<'PY'
import re, sys, xml.etree.ElementTree as ET
want = sys.argv[1]
try:
    root = ET.parse('/tmp/ui.xml').getroot()
except Exception:
    print(''); raise SystemExit
for n in root.iter('node'):
    text = (n.get('text') or '') + ' ' + (n.get('content-desc') or '')
    if want in text:
        b = re.findall(r'-?\d+', n.get('bounds') or '')
        if len(b) == 4:
            x = (int(b[0]) + int(b[2])) // 2
            y = (int(b[1]) + int(b[3])) // 2
            print(f'{x} {y}')
            raise SystemExit
print('')
PY
)
  if [ -z "$COORDS" ]; then
    echo "MISS $1" >> "$OUT/misses.txt"
    return 1
  fi
  adb shell input tap $COORDS
  sleep 4
  return 0
}

shot() {
  adb exec-out screencap -p > "$OUT/$1.png"
  echo "shot $1"
}

back() {
  adb shell input keyevent 4
  sleep 3
}

swipe_up() {
  # In the device's own pixels, read from the device: 540/1800 was a 1080x1920 gesture.
  SSIZE=$(screen_size)
  SW=${SSIZE%x*}; SH=${SSIZE#*x}
  adb shell input swipe "$((SW / 2))" "$((SH * 94 / 100))" "$((SW / 2))" "$((SH * 36 / 100))" 400
  sleep 2
}

# The sign-in form, by position: email field, password field, the Sign In button. Each step is
# screenshotted so a wrong coordinate shows itself instead of silently leaving the walk on a form.
signin_by_coordinates() {
  adb shell wm size >> "$OUT/screen.txt" 2>&1 || true
  adb shell wm density >> "$OUT/screen.txt" 2>&1 || true
  # Read the device's own size instead of assuming it. The emulator this workflow starts is 320x640
  # at 160 dpi, and the first attempt tapped 1080x1920 coordinates on it: the email field never got
  # focus, the keyboard covered the form and the walk photographed the sign-in screen four times and
  # called it home and tools (run 52554413632, 29 Dec 2026). The fractions below are the positions
  # read off that run's frame (email y=195, password y=277, Sign In y=374 in a 640-tall screen).
  SIZE=$(screen_size)
  W=${SIZE%x*}; H=${SIZE#*x}
  DPI=$(screen_dpi)
  [ -n "${W:-}" ] && [ -n "${H:-}" ] && [ -n "${DPI:-}" ] || { echo "could not read the device size"; exit 1; }
  echo "device ${W}x${H} at ${DPI} dpi" >> "$OUT/screen.txt"
  MID=$((W / 2))
  # Measured off the phone-profile frame this run produced (1080x1920 at 440 dpi, the form centred
  # in the page): email 1060, password 1225, Sign In 1665. Fractions of the height, because on a
  # tall screen the form is centred rather than laid out from the top, which is what made the dp
  # offsets from the old 320x640 frame land in empty space above the fields.
  # Measured off the frame of run 86ca4c31: the email box at 0.547 of the height, the password box
  # at 0.677, Sign In at 0.844. The password tap was at 0.638, which is above the box - so the
  # password was typed into the email field and the address read test@pharmadex.appy123456.
  EMAIL_Y=$((H * 547 / 1000))
  PASS_Y=$((H * 677 / 1000))
  SIGNIN_Y=$((H * 844 / 1000))
  adb shell input tap "$MID" "$EMAIL_Y"; sleep 3
  adb shell input text "test@pharmadex.app"; sleep 2
  shot "$LANG_TAG-signin-email"
  # The password box is read from the screen now, because the keyboard has already moved the form and
  # the fraction that worked with the keyboard closed lands above the box with it open.
  PASS=$(class_centers android.widget.EditText | sed -n 2p)
  [ -n "$PASS" ] || PASS="$MID $PASS_Y"
  adb shell input tap $PASS; sleep 2
  adb shell input text "123456"; sleep 2
  # The keyboard opens with the password field and covers the button, which is what made the last
  # walk tap the keyboard instead of Sign In (run 52554413632, 29 Dec 2026). Back closes the
  # keyboard first; the frame taken here shows whether it did before the button is tapped.
  adb shell input keyevent 4; sleep 2
  shot "$LANG_TAG-signin-filled"
  BTN=$(text_centers "Sign In" | tail -1)
  [ -n "$BTN" ] || BTN="$MID $SIGNIN_Y"
  adb shell input tap $BTN; sleep 10
  shot "$LANG_TAG-after-signin"
}

# Reading the screen instead of guessing where a field is. The frame of run 52619837902 shows the
# email box holding "test@pharmadex.apph123456": the password tap at 0.677 of the height landed above
# the box once the keyboard had pushed the form up, and the six digits went into the email field. The
# dump gives the field's real bounds at the moment of the tap (29 Dec 2026).
ui_dump() {
  n=0
  while [ "$n" -lt 4 ]; do
    if adb shell uiautomator dump /sdcard/ui.xml 2>&1 | grep -q "dumped to"; then
      adb shell cat /sdcard/ui.xml 2>/dev/null | tr '>' '\n'
      return 0
    fi
    sleep 2
    n=$((n + 1))
  done
  return 1
}

bounds_to_center() {
  sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' \
    | awk '{print int(($1 + $3) / 2) " " int(($2 + $4) / 2)}'
}

class_centers() { ui_dump | grep -F "class=\"$1\"" | bounds_to_center; }
text_centers() { ui_dump | grep -F "text=\"$1\"" | bounds_to_center; }

# The display the app actually draws on. With an override set, `wm size` prints two lines and the
# second one is the one that applies; reading the first gave 320x640 on a 1080x1920 screen, so every
# tap was computed for a screen that was not there and landed in the corner (run c3e52171, 29 Dec
# 2026 - the frame was 1080x1920 and the walk never left the sign-in form).
screen_size() { adb shell wm size | tr -d '\r' | grep -oE '[0-9]+x[0-9]+' | tail -1; }
screen_dpi() { adb shell wm density | tr -d '\r' | grep -oE '[0-9]+' | tail -1; }

# The app seals the seeded pack on its first run and shows "Securing your data · Preparing Medicine
# data 51 MB / 217 MB" until it finishes. The walk screenshots that screen as "home" if it does not
# wait, so it waits for the app's own trace line instead of guessing a duration (run 52564209528,
# 29 Dec 2026: sign-in passed and the very next frame was the sealing screen at 23%).
wait_for_pack() {
  # Ten minutes, not five: on this emulator the preparation was still at 72% of 217 MB after two
  # minutes of screenshots (main, 29 Dec 2026). A frame every 60s is kept, because the preparation
  # screen is itself a real state of the app and worth having in the record.
  i=0
  while [ "$i" -lt 80 ]; do
    # The line that means the app has finished with the pack: db.secure says it put the encrypted copy
    # in place. selfcheck.pack fires before that, which is why the last walk signed in while the
    # preparation screen was still at 4% and every tap landed on it (run 91e759dc, 29 Dec 2026).
    if adb logcat -d -s PdTrace -t 800 2>/dev/null | grep -qE "db.secure medicines installed (encrypted|plaintext)|medicines (proved, installing|seeded)"; then
      echo "pack ready after $((i * 15))s" >> "$OUT/screen.txt"
      return 0
    fi
    if [ $((i % 4)) -eq 0 ]; then shot "$LANG_TAG-prep-$i" || true; fi
    sleep 15
    i=$((i + 1))
  done
  echo "PACK MISS: no pack trace line after 1200s" >> "$OUT/misses.txt"
  return 1
}

# What the app did with the pack, read from the app's own trace rather than inferred: the block path
# says "assembled from blocks", the fallback says "falling back to the whole file", and the seed says
# how many blocks it took from the whole file. The cache is listed too, so the next run can tell a
# warm cache from an empty one without guessing (29 Dec 2026).
pack_probe() {
  adb logcat -d -s PdTrace -t 4000 2>/dev/null | grep -i medicines > "$OUT/pack-trace.txt" 2>&1 || true
  adb shell run-as $PKG ls -l files > "$OUT/pack-files.txt" 2>&1 || true
  {
    echo "chunks: $(adb shell run-as $PKG sh -c 'ls files/chunks 2>/dev/null | wc -l' 2>&1)"
    echo "chunks bytes: $(adb shell run-as $PKG sh -c 'du -sk files/chunks 2>/dev/null' 2>&1)"
  } > "$OUT/pack-chunks.txt" 2>&1
  cat "$OUT/pack-trace.txt" "$OUT/pack-chunks.txt"
}

walk() {
  LANG_TAG="$1"        # ar or en
  COMPANIES="$2"       # the label that opens the companies list
  FORMS="$3"
  ALTERNATIVES="$4"
  INTERACTIONS="$5"
  DOSE="$6"

  launch
  # The app opens on its sign-in form on a fresh install, and nothing behind it is reachable until
  # that is answered. The accessibility dump does not carry the Compose text, so the form is driven
  # by coordinates read off the frame the first run captured (320x640 image of a 1080x1920 screen,
  # so every position is multiplied by 3.375).
  # The app prepares the pack on launch, before the form: the frame taken right after the first tap
  # of the previous run was the app's own "Securing your data - 9 MB / 217 MB - 4%" screen, so the
  # taps were landing on the preparation screen and the form only appeared afterwards. Preparation
  # first, then the form (run 52572090875, 29 Dec 2026).
  wait_for_pack || true
  pack_probe
  signin_by_coordinates
  # First run: whatever the app asks before the home screen, answer it so the walk can start.
  for skip in "تخطي" "Skip" "متابعة" "Continue" "لاحقًا" "Later" "حسنًا" "OK"; do
    tap_label "$skip" || true
  done
  shot "$LANG_TAG-home"

  # The dock's five tabs, by position: the fourth of five is Tools. Its frame is what the next pass
  # reads the grid's coordinates from, so the walk does not have to guess twice.
  # The dock's five tabs: Tools is the fourth from the reading edge, so its centre is at 70% of the
  # width in English and at 30% in Arabic, where the dock is mirrored.
  DSIZE=$(screen_size)
  DW=${DSIZE%x*}; DH=${DSIZE#*x}
  if [ "$LANG_TAG" = "ar" ]; then TOOLS_X=$((DW * 30 / 100)); else TOOLS_X=$((DW * 70 / 100)); fi
  adb shell input tap "$TOOLS_X" "$((DH * 937 / 1000))"; sleep 5
  shot "$LANG_TAG-tools"
  back

  # Companies: the section's "View all" on home, then the list itself.
  swipe_up
  if tap_label "$COMPANIES"; then shot "$LANG_TAG-companies"; back; fi

  # Dosage forms and the two calculators live in the tools hub.
  if tap_label "$FORMS"; then shot "$LANG_TAG-forms"; back; fi
  if tap_label "$ALTERNATIVES"; then shot "$LANG_TAG-alternatives"; back; fi
  if tap_label "$INTERACTIONS"; then shot "$LANG_TAG-interactions"; back; fi
  if tap_label "$DOSE"; then shot "$LANG_TAG-dose-simple"; back; fi
}

: > "$OUT/misses.txt"
walk ar "شركات الأدوية" "الأشكال الصيدلانية" "المثائل والبدائل" "التداخلات الدوائية" "حاسبة الجرعات"

# The same walk with the English labels, so whichever language the app opens in, the frames land.
walk en "Pharma companies" "Dosage forms" "Equivalents" "Drug interactions" "Dose calculator"

adb shell am force-stop $PKG >/dev/null 2>&1 || true
ls -l "$OUT" > "$OUT/index.txt" 2>&1 || true
cat "$OUT/index.txt"

# Frames wanted from the 1.0.223 build (29 Dec 2026): the home header with the offline badge, the
# catalogue count, the capsule still life and the pulse line; one organ card; and an intro banner with
# its example searches. The home frame and the tool frames below cover all three when the pack is on
# the phone, which is why this run waits for the pack before it walks.
