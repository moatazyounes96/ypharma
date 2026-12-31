#!/usr/bin/env bash
# Screenshots the shipped home card on a real emulator, from the published APK, in both languages.
# Nothing is built and nothing is published here: it installs the APK the owner already has and films
# what the card actually looks like in that build.
set -uo pipefail
APK_URL="${APK_URL:-https://cdn.pharmadex.workers.dev/releases/pharmadex-1.0.261.apk}"
PKG="${PKG:-com.pharmadex.app}"
OUT="${OUT:-proof-out-home}"
mkdir -p "$OUT"

dump() {
  n=0
  while [ "$n" -lt 4 ]; do
    if adb shell uiautomator dump /sdcard/ui.xml 2>&1 | grep -q "dumped to"; then
      adb shell cat /sdcard/ui.xml 2>/dev/null | tr '>' '\n'
      return 0
    fi
    sleep 2; n=$((n + 1))
  done
  return 1
}
center_of() {  # $1 = exact text
  dump | grep -F "text=\"$1\"" | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' \
    | awk '{print int(($1 + $3) / 2) " " int(($2 + $4) / 2)}' | head -1
}
shot() { adb exec-out screencap -p > "$OUT/$1.png" 2>/dev/null || true; echo "shot $1"; }

adb wait-for-device
adb shell wm size 1080x1920 > "$OUT/display.txt" 2>&1 || true
adb shell wm density 440 >> "$OUT/display.txt" 2>&1 || true
sleep 3

adb uninstall "$PKG" >/dev/null 2>&1 || true
curl -sSL -o /tmp/pharmadex.apk "$APK_URL"
ls -l /tmp/pharmadex.apk | tee "$OUT/apk.txt"
{
  echo "--- the APK this phone installed, against the manifest head"
  curl -s https://cdn.pharmadex.workers.dev/versions.json | python3 -c "
import json,sys
d=json.load(sys.stdin)
d=d[0] if isinstance(d,list) else d
print('manifest head', d.get('version_name'), d.get('version_code'), d.get('sha256'), d.get('size_bytes'))" | tee "$OUT/manifest.txt"
  echo "downloaded $(sha256sum /tmp/pharmadex.apk | cut -d" " -f1) $(stat -c%s /tmp/pharmadex.apk) bytes" | tee -a "$OUT/manifest.txt"
} 2>&1

adb install -r /tmp/pharmadex.apk > "$OUT/install.txt" 2>&1
grep -q Success "$OUT/install.txt" || { echo "INSTALL FAILED"; cat "$OUT/install.txt"; exit 1; }

adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 || true
sleep 20
shot 01-first-screen
dump > "$OUT/01-first-screen.xml"

# Sign in with the QA account the other captures use, so the card is the signed-in one.
E=$(dump | grep -F 'class="android.widget.EditText"' | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' | head -1 | awk '{print int(($1+$3)/2) " " int(($2+$4)/2)}')
if [ -n "$E" ]; then
  adb shell input tap $E; sleep 2; adb shell input text "test@pharmadex.app"; sleep 1
  P=$(dump | grep -F 'class="android.widget.EditText"' | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' | sed -n 2p | awk '{print int(($1+$3)/2) " " int(($2+$4)/2)}')
  [ -n "$P" ] && { adb shell input tap $P; sleep 1; adb shell input text "123456"; sleep 1; }
  adb shell input keyevent 4; sleep 1
  B=$(center_of "Sign In"); [ -z "$B" ] && B=$(dump | grep -F 'Sign In' | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' | tail -1 | awk '{print int(($1+$3)/2) " " int(($2+$4)/2)}')
  [ -n "$B" ] && { adb shell input tap $B; sleep 15; }
fi
shot 02-after-signin
dump > "$OUT/02-after-signin.xml"

# Let the first-run download finish if it is offering one: tap whatever starts it, then wait.
for label in "Start the download" "Download" "تنزيل"; do
  C=$(center_of "$label")
  if [ -n "$C" ]; then adb shell input tap $C; echo "tapped $label at $C" >> "$OUT/steps.txt"; sleep 5; fi
done
# The first-run flow owns the first download; the card is only the real one once that is done.
i=0
while [ "$i" -lt 20 ]; do
  if dump | grep -qE 'text="(Quick tools|All tools|All sections)"'; then
    echo "home reached after $((i * 15))s" >> "$OUT/steps.txt"; break
  fi
  sleep 15; i=$((i + 1))
done
sleep 5
shot 03-home-en
dump > "$OUT/03-home-en.xml"

# Switch to Arabic through the language control on the card and shoot it again.
C=$(dump | grep -F 'text="ع"' | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' | head -1 | awk '{print int(($1+$3)/2) " " int(($2+$4)/2)}')
if [ -n "$C" ]; then adb shell input tap $C; sleep 6; fi
shot 04-home-ar
dump > "$OUT/04-home-ar.xml"
if [ -z "$C" ]; then echo "LANG MISS: no Arabic control found on the card" >> "$OUT/misses.txt"; fi

ls -l "$OUT"
