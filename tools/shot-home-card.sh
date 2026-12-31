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
# "Sign In" is also the tab at the top of this screen, so the button is the LAST match, not the first.
E=$(dump | grep -F 'class="android.widget.EditText"' | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' | head -1 | awk '{print int(($1+$3)/2) " " int(($2+$4)/2)}')
if [ -n "$E" ]; then
  adb shell input tap $E; sleep 3
  adb shell input text "test@pharmadex.app"; sleep 2
  dump | grep -qF 'text="test@pharmadex.app"' || { adb shell input tap $E; sleep 2; adb shell input text "test@pharmadex.app"; sleep 2; }
  P=$(dump | grep -F 'class="android.widget.EditText"' | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' | sed -n 2p | awk '{print int(($1+$3)/2) " " int(($2+$4)/2)}')
  if [ -n "$P" ]; then
    adb shell input tap $P; sleep 2
    adb shell input text "123456"; sleep 2
  fi
  adb shell input keyevent 4; sleep 2
  B=$(dump | grep -F 'text="Sign In"' | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' | tail -1 | awk '{print int(($1+$3)/2) " " int(($2+$4)/2)}')
  if [ -n "$B" ]; then
    echo "sign-in tap at $B" >> "$OUT/steps.txt"
    adb shell input tap $B; sleep 15
  else
    echo "SIGN-IN MISS: no Sign In button" >> "$OUT/misses.txt"
  fi
else
  echo "SIGN-IN MISS: no email field on the first screen" >> "$OUT/misses.txt"
fi
shot 02-after-signin
dump > "$OUT/02-after-signin.xml"

# The first-run setup owns the first download and its button sits below the fold, so scroll for it.
i=0
while [ "$i" -lt 10 ]; do
  D=$(dump | grep 'text="' | grep -iE 'text="[^"]{0,40}(start the download|download)[^"]{0,40}"' | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' | head -1 | awk '{print int(($1+$3)/2) " " int(($2+$4)/2)}')
  [ -n "$D" ] && break
  adb shell input swipe 540 1700 540 800 250; sleep 2
  i=$((i + 1))
done
if [ -n "$D" ]; then
  echo "download tap at $D" >> "$OUT/steps.txt"
  adb shell input tap $D; sleep 8
else
  echo "SETUP MISS: no download button on the setup page" >> "$OUT/misses.txt"
fi
shot 03-setup-started

# The card is only the shipped one once the first-run download is done and home is up.
i=0
while [ "$i" -lt 24 ]; do
  if dump | grep -qE 'text="(Quick tools|All tools|All sections)"'; then
    echo "home reached after $((i * 15))s" >> "$OUT/steps.txt"; break
  fi
  sleep 15; i=$((i + 1))
done
[ "$i" -ge 24 ] && echo "HOME MISS: home never came up after the setup" >> "$OUT/misses.txt"
sleep 5
shot 03-home-en
dump > "$OUT/03-home-en.xml"

# The language control in the header reads AR; switch and shoot the same card in Arabic.
L=$(dump | grep -F 'text="AR"' | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' | head -1 | awk '{print int(($1+$3)/2) " " int(($2+$4)/2)}')
if [ -n "$L" ]; then
  adb shell input tap $L; sleep 10
else
  echo "LANG MISS: no AR control on the screen" >> "$OUT/misses.txt"
fi
shot 04-home-ar
dump > "$OUT/04-home-ar.xml"
ls -l "$OUT"
