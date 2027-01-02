#!/usr/bin/env bash
# Which path the app takes for the images pack: the whole file, or the blocks.
#
# Run 53275797611 published the images pack 2027010202 with a 1 MiB block index. The owner reported
# a full 200 MB download on his phone right after it, so this records what the app actually does,
# from the app's own trace (PdTrace writes "images seeded N blocks from the whole file", "cache
# repair: X of Y blocks", "assembled from blocks bytes=..."), not from reading the code.
#
# Device only: nothing is built and nothing is published.
set -uo pipefail
PKG="${PKG:-com.pharmadex.app}"
OUT="${OUT:-proof-out-ui}"
VER="${VER:-1.0.292}"
BASE="${BASE:-https://cdn.pharmadex.workers.dev}"
mkdir -p "$OUT"
echo "app=$VER" | tee "$OUT/plan.txt"

#!/usr/bin/env bash
# The UI set photographed on a phone running the published APK: the drug page and the dose results,
# English and Arabic. Nothing is built here and nothing is published.
#
# The version it films comes from ci/proof-apk.txt so a run can be pinned to the release being
# checked instead of whatever the manifest head happens to be; an empty file means the head.
set -uo pipefail
PKG="${PKG:-com.pharmadex.app}"
OUT="${OUT:-proof-out-ui}"
VER_FILE="${VER_FILE:-ci/proof-apk.txt}"
PIN=$(head -1 "$VER_FILE" 2>/dev/null | tr -d '[:space:]')
HEAD_VER=$(curl -s https://cdn.pharmadex.workers.dev/versions.json | python3 -c "import json,sys; d=json.load(sys.stdin); d=d[0] if isinstance(d,list) else d; print(d['version_name'])" 2>/dev/null)
VER="${PIN:-$HEAD_VER}"
APK_URL="${APK_URL:-https://cdn.pharmadex.workers.dev/releases/pharmadex-${VER}.apk}"
mkdir -p "$OUT"
echo "pinned='$PIN' head='$HEAD_VER' filming='$VER' url='$APK_URL'" | tee "$OUT/versions.txt"

# A system ANR or crash dialog owns the screen and hides the app's own fields: run 53277241731 read
# "no email field on the first screen" while the sign-in page was drawn underneath a "Pixel Launcher
# isn't responding" box. Press Wait (or back) and read the page again instead of reporting a miss.
dump() {
  n=0
  while [ "$n" -lt 6 ]; do
    if adb shell uiautomator dump /sdcard/ui.xml 2>&1 | grep -q "dumped to"; then
      XML=$(adb shell cat /sdcard/ui.xml 2>/dev/null)
      if printf '%s' "$XML" | grep -qE "isn't responding|has stopped|Close app"; then
        W=$(printf '%s\n' "$XML" | tr '>' '\n' | grep -F 'text="Wait"' \
          | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' \
          | awk '{print int(($1+$3)/2) " " int(($2+$4)/2); exit}')
        echo "system dialog dismissed: $(printf '%s' "$XML" | tr '>' '\n' | grep -oE 'text="[^"]*(responding|stopped)[^"]*"' | head -1)" >> "$OUT/dialogs.txt"
        if [ -n "$W" ]; then adb shell input tap $W >/dev/null 2>&1; else adb shell input keyevent 4 >/dev/null 2>&1; fi
        sleep 3; n=$((n + 1)); continue
      fi
      printf '%s\n' "$XML" | tr '>' '\n'
      return 0
    fi
    sleep 2; n=$((n + 1))
  done
  return 1
}
centers() { sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' | awk '{print int(($1+$3)/2) " " int(($2+$4)/2)}'; }
by_text() { dump | grep -F "text=\"$1\"" | centers | head -1; }
by_desc() { dump | grep -F "content-desc=\"$1\"" | centers | head -1; }
# A label that carries a count or a suffix ("Manage downloaded packs (5)") is not an exact match.
by_text_prefix() { dump | grep -F "text=\"$1" | centers | head -1; }
# Wait until a label shows on the page: run 53168673479 dumped Settings a moment after opening it and
# read the half-drawn page as "no Updates entry" while the packs list was one beat from appearing.
settle_text() {  # $1 prefix, $2 tries (3s apart)
  i=0
  while [ "$i" -lt "${2:-8}" ]; do
    L=$(by_text_prefix "$1"); [ -n "$L" ] && { echo "$L"; return 0; }
    sleep 3; i=$((i+1))
  done
  return 1
}
fields() { dump | grep -F 'class="android.widget.EditText"' | centers; }

# Wait for an EditText before calling it absent: home draws its search field a moment after the launch,
# and a check taken too early reported "no search field on home" for a screen that has one (run
# 53105371067, the Augmentin step, while the Panadol step right after found it).
wait_field() {  # $1 tries, 3s apart
  i=0
  while [ "$i" -lt "${1:-10}" ]; do
    F=$(fields | sed -n 1p)
    [ -n "$F" ] && { echo "$F"; return 0; }
    sleep 3; i=$((i+1))
  done
  return 1
}

# The bottom bar floats over the page, so a label drawn under it cannot be tapped: the tap lands on the
# bar's own icon. Run 53105371067 opened Settings from a "View All" that sat at y=1770. Only labels
# whose box ends above the bar are used.
NAV_TOP=1640

# The companies row's own View All is the one under the companies heading. Taking the first one on the
# page opened the therapeutic classes in English (run 53108026950) while Arabic happened to take the
# second one; neither is a rule, so the heading decides.
label_below_heading() {  # $1 heading text prefix, $2 label prefix
  HY=$(dump | grep -F "text=\"$1" | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\2/p' | head -1)
  [ -z "$HY" ] && return 1
  dump | grep -F "text=\"$2" \
    | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' \
    | awk -v nav="$NAV_TOP" -v hy="$HY" '$4 <= nav && $2 >= hy {print int(($1+$3)/2) " " int(($2+$4)/2); exit}'
}
label_above_nav() {  # $1 text prefix -> "x y" of the first match clear of the bottom bar
  dump | grep -F "text=\"$1" \
    | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' \
    | awk -v nav="$NAV_TOP" '$4 <= nav {print int(($1+$3)/2) " " int(($2+$4)/2); exit}'
}
label_above_nav_last() {  # the same, taking the last match (the companies row comes after the classes row)
  dump | grep -F "text=\"$1" \
    | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' \
    | awk -v nav="$NAV_TOP" '$4 <= nav {print int(($1+$3)/2) " " int(($2+$4)/2)}' | tail -1
}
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
  # Prefix match: the screen writes "Creatinine (mg/dL)", so an exact match found nothing and the field
  # was never focused (run 53134468510 reported "no creatinine field found" while the label was on screen).
  LY=$(dump | grep -F "text=\"$1" | centers | head -1 | awk '{print $2}')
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
  # 1.0.277 offers the dose pack on the calculator itself when it is missing; before that the screen
  # was a dead end (run 53069381486 filmed "not available" with nothing to tap). Tap the offer and
  # wait for the calculator to open, up to ~7 minutes for the pack to download and unpack.
  # The line on the screen ends with a full stop ("...not on this phone."), so the pattern must not
  # require the closing quote: run 53105371067 missed the offer, never downloaded the pack, and then
  # reported "no search field" on a calculator that had nothing to search yet.
  if dump | grep -qE 'text="(The dose rules are not on this phone|ملف الجرعات مش على الموبايل)'; then
    shot "$1-pack-prompt"
    dump > "$OUT/$1-pack-prompt.xml"
    B=$(dump | grep -F 'text="Download the dose rules' | centers | head -1)
    [ -z "$B" ] && B=$(dump | grep -F 'text="نزّل ملف الجرعات' | centers | head -1)
    if [ -n "$B" ]; then
      tap $B
      i=0
      while [ "$i" -lt 42 ]; do
        sleep 10
        if dump | grep -qE 'text="(Pick the medicine by name or ingredient|اختر الدواء بالاسم أو المادة الفعالة)"'; then break; fi
        i=$((i+1))
      done
      shot "$1-after-pack"
      dump > "$OUT/$1-after-pack.xml"
      [ "$i" -ge 42 ] && miss "DOSE MISS: the pack offer never finished downloading ($1)"
    else
      miss "DOSE MISS: the pack offer was shown but no download button was found ($1)"
    fi
  fi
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

adb uninstall "$PKG" >/dev/null 2>&1 || true
curl -sSL -o /tmp/pharmadex.apk "$APK_URL"
{
  echo "--- the APK this phone installed, against the manifest head"
  curl -s https://cdn.pharmadex.workers.dev/versions.json | python3 -c "
import json,sys
d=json.load(sys.stdin); d=d[0] if isinstance(d,list) else d
print('manifest head', d.get('version_name'), d.get('version_code'), d.get('sha256'), d.get('size_bytes'))" | tee "$OUT/manifest.txt"
  echo "downloaded $(sha256sum /tmp/pharmadex.apk | cut -d' ' -f1) $(stat -c%s /tmp/pharmadex.apk) bytes" | tee -a "$OUT/manifest.txt"
} 2>&1
adb install -r /tmp/pharmadex.apk > "$OUT/install.txt" 2>&1
grep -q Success "$OUT/install.txt" || { echo "INSTALL FAILED"; cat "$OUT/install.txt"; exit 1; }
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS >/dev/null 2>&1 || true
# Keep the system's own error boxes off the screen: an ANR dialog from the launcher sat over the
# sign-in page for the whole of run 53277241731 and every dump then read the dialog, not the app.
adb shell settings put global hide_error_dialogs 1 >/dev/null 2>&1 || true
adb shell settings put secure anr_show_background 0 >/dev/null 2>&1 || true
adb shell settings put global anr_show_background 0 >/dev/null 2>&1 || true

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



# The fixture is built here, not carried in the repository: the published images database, with ten
# photos re-encoded so ten blocks differ, and a version stamp one behind the published one. That is
# the position his phone was in when it pulled the whole file.
build_fixture() {
  # Run 53280958258 died here: the function changed into /tmp/fx and then asked for ci/pack_file.py
  # by a relative path, so the fixture never existed and stage 2 never ran. The repository path is
  # taken before the change of directory.
  local repo
  repo=$(pwd)
  mkdir -p /tmp/fx && cd /tmp/fx || return 1
  curl -sS -o pack.pdenc "$BASE/pd_images.db.xz.pdenc" || return 1
  python3 "$repo/ci/pack_file.py" dec pack.pdenc pack.xz 9730e4fa6456e8ffd80c488ff66340524aa58d7f29f700d47fb6be7fcc598a6f >/dev/null || return 1
  xz -d -k -f pack.xz || return 1
  mv pack images.v1.db
  # The planted database is the served one, unchanged, labelled one version behind: the point of
  # stage 2 is the update path, not new photo bytes. The first version of this fixture appended a
  # byte to ten photos, which only muddied what the trace was supposed to show.
  # The meta has to be the real thing, signature and all. Two runs failed here: 53287131930 planted
  # four fields and 53292849068 planted six without a signature, and both times the app read the file
  # as no meta at all ("images v0 installed=true") and never offered the update. ci/fixture-images-meta-
  # 2027010201.json is that version file signed with the release key for version 2027010201 over this
  # pack's own bytes and hash, so the phone accepts it as a real older install and is offered the
  # served version. Nothing is published: it is a fixture the proof plants on its own emulator.
  cp "$repo/ci/fixture-images-meta-2027010201.json" /tmp/fx/images.meta || return 1
  python3 -c "
import hashlib, json
h = hashlib.sha256(open('/tmp/fx/images.v1.db','rb').read()).hexdigest()
meta = json.load(open('/tmp/fx/images.meta'))
print('fixture db sha', h, 'meta db_sha256', meta['db_sha256'], 'labelled', meta['version'])
"
  cd "$repo" || true
  FIXTURE=/tmp/fx/images.v1.db
  FIXTURE_META=/tmp/fx/images.meta
  echo "fixture built: $(stat -c %s $FIXTURE) bytes, meta version 2027010201" | tee -a "$OUT/steps.txt"
}

trace_pull() {  # $1 tag: pull the app's own trace and keep the images lines
  adb root >/dev/null 2>&1 || true
  adb shell "cat /data/data/$PKG/cache/diagnostics/trace.log" > "$OUT/trace-$1.log" 2>/dev/null || true
  grep -i "images" "$OUT/trace-$1.log" > "$OUT/images-trace-$1.txt" 2>/dev/null || true
  echo "trace $1: $(wc -l < "$OUT/trace-$1.log" 2>/dev/null || echo 0) lines, images lines:" | tee -a "$OUT/steps.txt"
  cat "$OUT/images-trace-$1.txt" | tee -a "$OUT/steps.txt"
}

curl -sS -o /tmp/pharmadex.apk "$BASE/releases/pharmadex-$VER.apk" || { echo "download failed"; exit 1; }
echo "downloaded $(sha256sum /tmp/pharmadex.apk | cut -d' ' -f1)" | tee -a "$OUT/plan.txt"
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
echo "== stage 1: the app's own first install of the images pack" | tee -a "$OUT/steps.txt"
trace_pull images-first

echo "== stage 2: plant an older images database and let it update" | tee -a "$OUT/steps.txt"
FIXTURE=""; FIXTURE_META=""
build_fixture || { echo "FIXTURE FAILED" | tee -a "$OUT/steps.txt"; }
if [ -z "${FIXTURE:-}" ] || [ ! -f "${FIXTURE:-/nonexistent}" ]; then
  echo "stage 2 skipped: no fixture, so there is no older database to update from" | tee -a "$OUT/steps.txt"
  trace_pull images-delta
  exit 0
fi
adb root >/dev/null 2>&1 || true
adb wait-for-device; sleep 3
adb shell am force-stop "$PKG" >/dev/null 2>&1 || true
sleep 2
adb push "$FIXTURE" /data/local/tmp/images.v1.db >/dev/null 2>&1 && echo "pushed fixture" >> "$OUT/steps.txt"
adb push "$FIXTURE_META" /data/local/tmp/images.meta >/dev/null 2>&1 && echo "pushed meta" >> "$OUT/steps.txt"
adb shell "cp /data/local/tmp/images.v1.db /data/data/$PKG/files/images.v1.db" 2>>"$OUT/steps.txt"
adb shell "cp /data/local/tmp/images.meta /data/data/$PKG/files/images.meta" 2>>"$OUT/steps.txt"
# The cache is left in place: it was seeded from the version this phone installed, on the index's
# own boundaries, and keeping it is the whole point of stage 2. Five blocks are dropped so the
# update has a small, countable amount to fetch instead of nothing at all.
# As root: the cache is app-private, and run 53292849068 counted it as a plain shell user, read
# "0" and deleted nothing.
adb root >/dev/null 2>&1 || true
adb wait-for-device; sleep 2
HELD=$(adb shell "ls /data/data/$PKG/files/chunks/images 2>/dev/null | wc -l" | tr -d '\r')
echo "cache holds $HELD blocks before the update" | tee -a "$OUT/steps.txt"
adb shell "for f in \$(ls /data/data/$PKG/files/chunks/images 2>/dev/null | head -5); do rm -f /data/data/$PKG/files/chunks/images/\$f; done" 2>/dev/null || true
LEFT=$(adb shell "ls /data/data/$PKG/files/chunks/images 2>/dev/null | wc -l" | tr -d '\r')
echo "cache holds $LEFT blocks after dropping five" | tee -a "$OUT/steps.txt"
adb shell "chown \$(stat -c %u /data/data/$PKG):\$(stat -c %g /data/data/$PKG) /data/data/$PKG/files/images.v1.db /data/data/$PKG/files/images.meta" 2>/dev/null || true
adb shell "ls -l /data/data/$PKG/files/images.v1.db /data/data/$PKG/files/images.meta" >> "$OUT/steps.txt" 2>&1
adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 || true
sleep 30
# The updates page is where a pack update is started by hand.
U=$(by_text "Open the updates page"); [ -z "$U" ] && U=$(by_text_prefix "Open the updates")
if [ -n "$U" ]; then tap $U; sleep 12; shot 04-updates; fi
A=$(dump | grep 'text="' | grep -iE 'text="[^"]{0,60}(download|install|update|تنزيل|تحميل|تثبيت)' | centers | head -1)
[ -n "$A" ] && { tap $A; sleep 10; shot 05-after-tap; }
sleep 120
trace_pull images-delta
ls -l "$OUT" | tee "$OUT/listing.txt"
