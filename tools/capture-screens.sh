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
adb shell run-as $PKG sh -c 'cat > files/medicines.v1.db' < medicines.v1.db || echo "seed db failed" >> "$OUT/seed-mkdir.txt"
adb shell run-as $PKG sh -c 'cat > files/medicines.v1.version' < medicines.v1.version || echo "seed version failed" >> "$OUT/seed-mkdir.txt"
adb shell run-as $PKG ls -l files > "$OUT/seeded.txt" 2>&1 || true
cat "$OUT/seeded.txt"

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
  adb shell input swipe 540 1800 540 700 400
  sleep 2
}

# The sign-in form, by position: email field, password field, the Sign In button. Each step is
# screenshotted so a wrong coordinate shows itself instead of silently leaving the walk on a form.
signin_by_coordinates() {
  adb shell wm size >> "$OUT/screen.txt" 2>&1 || true
  adb shell wm density >> "$OUT/screen.txt" 2>&1 || true
  adb shell input tap 160 365; sleep 2
  adb shell input text "test@pharmadex.app"; sleep 2
  shot "$LANG_TAG-signin-email"
  adb shell input tap 160 452; sleep 2
  adb shell input text "123456"; sleep 2
  adb shell input tap 160 561; sleep 10
  shot "$LANG_TAG-after-signin"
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
  signin_by_coordinates
  # First run: whatever the app asks before the home screen, answer it so the walk can start.
  for skip in "تخطي" "Skip" "متابعة" "Continue" "لاحقًا" "Later" "حسنًا" "OK"; do
    tap_label "$skip" || true
  done
  shot "$LANG_TAG-home"

  # The dock's five tabs, by position: the fourth of five is Tools. Its frame is what the next pass
  # reads the grid's coordinates from, so the walk does not have to guess twice.
  adb shell input tap 224 600; sleep 5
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
