#!/usr/bin/env bash
# The UI set photographed on a phone running the published APK: the drug page and the dose results,
# English and Arabic. Nothing is built here and nothing is published.
#
# The version it films comes from ci/proof-apk.txt so a run can be pinned to the release being
# checked instead of whatever the manifest head happens to be; an empty file means the head.
set -uo pipefail
PKG="${PKG:-com.pharmadex.app}"
OUT="${OUT:-proof-out-pack}"
VER_FILE="${VER_FILE:-ci/proof-apk.txt}"
PIN=$(head -1 "$VER_FILE" 2>/dev/null | tr -d '[:space:]')
HEAD_VER=$(curl -s https://cdn.pharmadex.workers.dev/versions.json | python3 -c "import json,sys; d=json.load(sys.stdin); d=d[0] if isinstance(d,list) else d; print(d['version_name'])" 2>/dev/null)
VER="${PIN:-$HEAD_VER}"
APK_URL="${APK_URL:-https://cdn.pharmadex.workers.dev/releases/pharmadex-${VER}.apk}"
mkdir -p "$OUT"
echo "pinned='$PIN' head='$HEAD_VER' filming='$VER' url='$APK_URL'" | tee "$OUT/versions.txt"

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
centers() { sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' | awk '{print int(($1+$3)/2) " " int(($2+$4)/2)}'; }
by_text() { dump | grep -F "text=\"$1\"" | centers | head -1; }
by_desc() { dump | grep -F "content-desc=\"$1\"" | centers | head -1; }
fields() { dump | grep -F 'class="android.widget.EditText"' | centers; }
# The first product card in a results list. The rows carry no text of their own - the name, the
# strength and the pack line are child nodes - so the tap goes to the card's own box. The drug-name
# chips at the top are clickable too and only re-filter the list, which is what the first run tapped
# (52980904857); width and the y floor below the chips keep them out.
card() {
  dump | grep 'clickable="true"' | grep -F 'text=""' \
    | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' \
    | awk '{w=$3-$1; if (w>=800 && $2>=400 && $4<=1700) {print int(($1+$3)/2) " " int(($2+$4)/2); exit}}'
}
front() { adb shell dumpsys window 2>/dev/null | grep -E 'mCurrentFocus' | head -1; }
# Never tap blind: if the app is not the focused window the tap lands in whatever is (Chrome's
# welcome screen took two runs' worth of frames that way), so put the app back in front first and
# write down what had focus whenever a tap hands the screen to something else.
ensure_app() {
  app_foreground && return 0
  adb shell input keyevent 4 >/dev/null 2>&1; sleep 2
  app_foreground && return 0
  adb shell am start -n "$PKG/com.younes.pharmadex.MainActivity" >/dev/null 2>&1 || true; sleep 8
  app_foreground
}
tap() {
  ensure_app
  adb shell input tap "$1" "$2"; sleep 1
  if ! app_foreground; then echo "after tap $1,$2: $(front)" >> "$OUT/focus.txt"; fi
}
# A tile is tapped on its own clickable box, not on the centre of its label: on the home screen a label
# can sit under the slider, and one such tap opened Chrome's first-run screen instead (run
# 52998972825, focus.txt). The innermost clickable ancestor is the tile.
tap_tile() {  # $1 exact label text
  L=$(dump | grep -F "text=\"$1\"" | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' | head -1)
  [ -z "$L" ] && return 1
  X=$(echo "$L" | awk '{print int(($1+$3)/2)}')
  Y=$(echo "$L" | awk '{print int(($2+$4)/2)}')
  C=$(dump | grep 'clickable="true"' \
    | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' \
    | awk -v x="$X" -v y="$Y" '$1<=x && x<=$3 && $2<=y && y<=$4 {print int(($1+$3)/2) " " int(($2+$4)/2)}' | tail -1)
  if [ -n "$C" ]; then tap $C; else tap $X $Y; fi
}
to_top() { i=0; while [ "$i" -lt 3 ]; do adb shell input swipe 540 700 540 1600 250; sleep 1; i=$((i+1)); done; }
shot() { adb exec-out screencap -p > "$OUT/$1.png" 2>/dev/null || true; echo "shot $1"; }
miss() { echo "$1" >> "$OUT/misses.txt"; }

field_near() {  # $1 label text -> centre of the EditText on that label's row
  LY=$(dump | grep -F "text=\"$1\"" | centers | head -1 | awk '{print $2}')
  [ -z "$LY" ] && return 1
  dump | grep -F 'class="android.widget.EditText"' | centers | awk -v ly="$LY" '{d=$2-ly; if(d<0)d=-d; if(best==""||d<best){best=d; line=$0}} END{print line}'
}

clear_field() {  # $1 centre
  tap $1; sleep 1
  adb shell input keyevent 123 >/dev/null 2>&1 || true
  i=0; while [ $i -lt 14 ]; do adb shell input keyevent 67; i=$((i+1)); done
  sleep 1
}

# Launch the app by its own activity, never with monkey: monkey picks a launcher-category activity at
# random and twice brought Chrome's welcome screen to the front instead of the app (run 52988424001),
# which silently turned the Arabic frames English.
# The app is in front when the window manager says its window is focused. Grepping the screen for a
# home label was a false negative: on the setup page the app IS in front and no home label exists
# (run 52992532153, where every step after a slow setup was then skipped as "not in front").
app_foreground() { adb shell dumpsys window 2>/dev/null | grep -E 'mCurrentFocus|mFocusedApp' | grep -q "$PKG"; }
home_showing() { dump | grep -qE 'text="(All sections|كل الأقسام|Quick tools|All tools|الأدوات السريعة)"'; }

go_home() {
  adb shell am force-stop $PKG >/dev/null 2>&1 || true; sleep 3
  adb shell am start -n "$PKG/com.younes.pharmadex.MainActivity" >/dev/null 2>&1 || true
  sleep 12
  if ! app_foreground; then
    adb shell input keyevent 3 >/dev/null 2>&1 || true; sleep 3
    adb shell am start -n "$PKG/com.younes.pharmadex.MainActivity" >/dev/null 2>&1 || true
    sleep 12
  fi
  app_foreground || miss "HOME MISS: the app was not in front after the launch"
}

# The launch route is not honoured in this build (the same finding as the update-row proof: the app
# opens on home whatever --es route says), so the calculator is opened the way a person opens it, from
# its tile on the home screen.
open_dose() {  # $1 shot name
  go_home
  to_top
  T=$(by_text "Dose calculator"); [ -z "$T" ] && T=$(by_text "حساب الجرعة")
  if [ -z "$T" ]; then miss "DOSE MISS: no Dose calculator tile on home"; return 1; fi
  adb logcat -c >/dev/null 2>&1 || true
  tap_tile "Dose calculator" || tap_tile "حساب الجرعة" || tap $T
  sleep 14
  # A tap on home can hand the screen to a browser (a slider slide carries a web link). If that
  # happened, come back and reach the calculator from the Tools tab instead.
  if ! app_foreground; then
    adb shell input keyevent 4 >/dev/null 2>&1; sleep 3
    go_home
    TB=$(by_desc "Tools"); [ -z "$TB" ] && TB=$(by_desc "أدوات")
    if [ -n "$TB" ]; then
      tap $TB; sleep 8
      shot "$1-tools"; dump > "$OUT/$1-tools.xml"
      tap_tile "Dose calculator" || tap_tile "حساب الجرعة"
      sleep 12
    fi
  fi
  shot "$1"
  dump > "$OUT/$1.xml"
  adb logcat -d -t 400 > "$OUT/$1-logcat.txt" 2>/dev/null || true
  echo "focus on the calculator step: $(front)" >> "$OUT/focus.txt"
  dump | grep -qE 'text="(Search results|نتائج البحث)"' && miss "DOSE MISS: the tile opened a search page, not the calculator ($1)"
}

open_route() {  # $1 route, $2 shot name
  adb shell am force-stop $PKG >/dev/null 2>&1 || true; sleep 3
  adb shell am start -n "$PKG/com.younes.pharmadex.MainActivity" --es route "$1" > "$OUT/route-$1.txt" 2>&1 || true
  sleep 14
  shot "$2"
  dump > "$OUT/$2.xml" 2>/dev/null || true
}

adb wait-for-device
adb shell wm size 1080x1920 > "$OUT/display.txt" 2>&1 || true
adb shell wm density 440 >> "$OUT/display.txt" 2>&1 || true
sleep 3

# the workflow installs the build under test; nothing is downloaded here
{
  echo "--- the APK this phone installed, against the manifest head"
  curl -s https://cdn.pharmadex.workers.dev/versions.json | python3 -c "
import json,sys
d=json.load(sys.stdin); d=d[0] if isinstance(d,list) else d
print('manifest head', d.get('version_name'), d.get('version_code'), d.get('sha256'), d.get('size_bytes'))" | tee "$OUT/manifest.txt"
  echo "downloaded $(sha256sum /tmp/pharmadex.apk | cut -d' ' -f1) $(stat -c%s /tmp/pharmadex.apk) bytes" | tee -a "$OUT/manifest.txt"
} 2>&1
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS >/dev/null 2>&1 || true

adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 || true
sleep 20
shot 01-first-screen

# Sign in: the button is the last "Sign In" on the screen, not the tab at the top.
E=$(fields | sed -n 1p)
if [ -n "$E" ]; then
  tap $E; sleep 3
  adb shell input text "test@pharmadex.app"; sleep 2
  dump | grep -qF 'text="test@pharmadex.app"' || { tap $E; sleep 2; adb shell input text "test@pharmadex.app"; sleep 2; }
  P=$(fields | sed -n 2p)
  [ -n "$P" ] && { tap $P; sleep 2; adb shell input text "123456"; sleep 2; }
  adb shell input keyevent 4; sleep 2
  B=$(dump | grep -F 'text="Sign In"' | centers | tail -1)
  [ -n "$B" ] && { tap $B; sleep 15; } || miss "SIGN-IN MISS: no Sign In button"
else
  miss "SIGN-IN MISS: no email field on the first screen"
fi
shot 02-after-signin

# The first-run setup owns the first download; its button sits below the fold.
i=0
while [ "$i" -lt 14 ]; do
  D=$(dump | grep 'text="' | grep -iE 'text="[^"]{0,40}(start the download|download|تحميل|تنزيل|نزّل|ابدأ)[^"]{0,40}"' | centers | head -1)
  [ -n "$D" ] && break
  adb shell input swipe 540 1700 540 800 250; sleep 2
  i=$((i + 1))
done
[ -n "${D:-}" ] && { tap $D; sleep 8; } || miss "SETUP MISS: no download button on the setup page"
# The pack must be complete before a search returns rows; home coming up is the sign it is. The
# download can take minutes on a runner, and a slow one is not a failure, so this waits and puts the
# app back in front twice rather than giving up.
i=0
while [ "$i" -lt 40 ]; do
  home_showing && { echo "home after $((i*15))s" >> "$OUT/steps.txt"; break; }
  if [ "$i" = 10 ] || [ "$i" = 25 ]; then go_home; fi
  sleep 15; i=$((i + 1))
done
[ "$i" -ge 40 ] && miss "HOME MISS: home never came up after the setup"
sleep 8
shot 03-home-en
dump > "$OUT/03-home-en.xml"


echo "pack-download: done"
