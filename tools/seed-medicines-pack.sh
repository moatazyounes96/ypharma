#!/usr/bin/env bash
# Signs in and lets the app finish its first-run download, so a test that reads the pack has one to
# read. Nothing is built and nothing is published.
set -uo pipefail
PKG="${PKG:-com.pharmadex.app}"
OUT="${OUT:-proof-out-seed}"
mkdir -p "$OUT"

dump() {
  n=0
  while [ "$n" -lt 4 ]; do
    if adb shell uiautomator dump /sdcard/ui.xml 2>&1 | grep -q "dumped to"; then
      adb shell cat /sdcard/ui.xml 2>/dev/null | tr '>' '\n'; return 0
    fi
    sleep 2; n=$((n + 1))
  done
  return 1
}
centers() { sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' | awk '{print int(($1+$3)/2) " " int(($2+$4)/2)}'; }
fields() { dump | grep -F 'class="android.widget.EditText"' | centers; }
tap() { adb shell input tap "$1" "$2"; sleep 1; }

adb wait-for-device
adb shell wm size 1080x1920 >/dev/null 2>&1 || true
adb shell wm density 440 >/dev/null 2>&1 || true
sleep 3
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS >/dev/null 2>&1 || true
adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 || true
sleep 20

E=$(fields | sed -n 1p)
if [ -n "$E" ]; then
  tap $E; sleep 3
  adb shell input text "test@pharmadex.app"; sleep 2
  dump | grep -qF 'text="test@pharmadex.app"' || { tap $E; sleep 2; adb shell input text "test@pharmadex.app"; sleep 2; }
  P=$(fields | sed -n 2p)
  [ -n "$P" ] && { tap $P; sleep 2; adb shell input text "123456"; sleep 2; }
  adb shell input keyevent 4; sleep 2
  B=$(dump | grep -F 'text="Sign In"' | centers | tail -1)
  [ -n "$B" ] && { tap $B; sleep 15; }
fi

i=0
while [ "$i" -lt 10 ]; do
  D=$(dump | grep 'text="' | grep -iE 'text="[^"]{0,40}(start the download|download)[^"]{0,40}"' | centers | head -1)
  [ -n "$D" ] && break
  adb shell input swipe 540 1700 540 800 250; sleep 2
  i=$((i + 1))
done
[ -n "${D:-}" ] && { tap $D; echo "download started" >> "$OUT/steps.txt"; }

# The pack is ready when the app's own selfcheck says so and no .part is left.
i=0
while [ "$i" -lt 60 ]; do
  PARTS=$(adb shell run-as $PKG ls files 2>/dev/null | grep -c '\.part$' | tr -d '\r')
  OPEN=$(adb logcat -d -s PdTrace -t 4000 2>/dev/null | grep -c 'selfcheck.pack medicines v[0-9]* installed=true')
  if [ "${PARTS:-1}" = "0" ] && [ "${OPEN:-0}" -gt 0 ]; then
    echo "pack ready after $((i*15))s" >> "$OUT/steps.txt"; break
  fi
  sleep 15; i=$((i + 1))
done
adb shell run-as $PKG ls -l files > "$OUT/files.txt" 2>&1 || true
cat "$OUT/steps.txt" 2>/dev/null || true
