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
# The app's own files directory does not exist until it has run once, so the walk starts the app
# first and seeds after; run-as needs the package to be debuggable, which a CI debug build is.
adb shell run-as $PKG mkdir -p files > "$OUT/seed-mkdir.txt" 2>&1 || echo "mkdir failed" >> "$OUT/seed-mkdir.txt"
adb shell run-as $PKG sh -c 'cat /data/local/tmp/medicines.v1.db > files/medicines.v1.db' || echo "seed db failed" >> "$OUT/seed-mkdir.txt"
adb shell run-as $PKG sh -c 'cat /data/local/tmp/medicines.v1.version > files/medicines.v1.version' || echo "seed version failed" >> "$OUT/seed-mkdir.txt"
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

walk() {
  LANG_TAG="$1"        # ar or en
  COMPANIES="$2"       # the label that opens the companies list
  FORMS="$3"
  ALTERNATIVES="$4"
  INTERACTIONS="$5"
  DOSE="$6"

  launch
  # The app opens on its sign-in form on a fresh install, and nothing behind it is reachable until
  # that is answered. The test account is the one the device passes use.
  if tap_label "Email Address"; then
    adb shell input text "test@pharmadex.app"; sleep 1
    tap_label "Password" || true
    adb shell input text "123456"; sleep 1
    adb shell input keyevent 111 || true
    tap_label "Sign In" || true
    sleep 8
    shot "$LANG_TAG-after-signin"
  fi
  # First run: whatever the app asks before the home screen, answer it so the walk can start.
  for skip in "تخطي" "Skip" "متابعة" "Continue" "لاحقًا" "Later" "حسنًا" "OK"; do
    tap_label "$skip" || true
  done
  shot "$LANG_TAG-home"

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
