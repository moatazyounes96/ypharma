#!/usr/bin/env bash
# Records the cold-launch intro on the emulator, from a launcher tap, so the owner can restyle it.
# One clean install, real time, no cuts. The recording starts before the tap and runs long enough to
# cover the splash, the morph and the home screen settling.
set -euo pipefail

APK_URL="${APK_URL:-https://cdn.pharmadex.workers.dev/releases/pharmadex-1.0.256.apk}"
PKG="${PKG:-com.younes.pharmadex}"
OUT="${OUT:-/tmp/intro.mp4}"
SECONDS_TO_RECORD="${SECONDS_TO_RECORD:-38}"
mkdir -p proof-out

echo "== device" ; adb devices
adb wait-for-device
adb shell settings put global window_animation_scale 1
adb shell settings put global transition_animation_scale 1
adb shell settings put global animator_duration_scale 1
adb shell wm size || true
adb shell wm density || true

echo "== install a clean copy"
adb uninstall "$PKG" >/dev/null 2>&1 || true
curl -sSL -o /tmp/pharmadex.apk "$APK_URL"
ls -l /tmp/pharmadex.apk
adb install -r /tmp/pharmadex.apk
adb shell pm list packages | grep -i younes || true

echo "== go home, start recording, then tap the icon"
adb shell input keyevent KEYCODE_HOME
sleep 3
adb shell rm -f /sdcard/intro.mp4
adb shell screenrecord --size 1080x1920 --bit-rate 8000000 --time-limit 60 /sdcard/intro.mp4 &
REC=$!
sleep 3

tap_icon() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || return 1
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1 || return 1
  python3 - <<'PY'
import re,sys
xml=open('/tmp/ui.xml',encoding='utf-8',errors='ignore').read()
best=None
for tag in re.findall(r'<node[^>]*>',xml):
    if re.search(r'(?i)pharmadex',tag):
        b=re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',tag)
        if b:
            x=(int(b.group(1))+int(b.group(3)))//2; y=(int(b.group(2))+int(b.group(4)))//2
            if x>0 and y>0: best=(x,y); break
if best: print('%d %d'%best); sys.exit(0)
sys.exit(1)
PY
}

COORDS="$(tap_icon || true)"
if [ -z "${COORDS:-}" ]; then
  echo "icon not on the home screen, opening the app drawer"
  adb shell input keyevent KEYCODE_ALL_APPS
  sleep 3
  COORDS="$(tap_icon || true)"
fi
if [ -n "${COORDS:-}" ]; then
  echo "tapping the icon at $COORDS"
  adb shell input tap $COORDS
else
  echo "no icon found; starting the launcher intent instead"
  adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 || true
fi

sleep "$SECONDS_TO_RECORD"
adb shell pkill -INT screenrecord || true
sleep 3
adb pull /sdcard/intro.mp4 "$OUT"
ls -l "$OUT"
python3 - "$OUT" <<'PY'
import sys
p=sys.argv[1]
d=open(p,'rb').read()
print('bytes',len(d))
print('has ftyp', b'ftyp' in d[:64])
PY
adb shell dumpsys activity activities | grep -i "topResumedActivity\|mResumedActivity" | head -3 || true
echo "== recorded"
