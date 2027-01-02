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

# The drug page, reached the way a person reaches it: type in the home search field, tap the row.
drug_page() {  # $1 tag, $2 query
  tag="$1"; q="$2"
  go_home
  F=$(wait_field 10)
  [ -z "$F" ] && F=$(by_text "Search")
  [ -z "$F" ] && F=$(by_desc "Search")
  [ -z "$F" ] && F=$(by_text "ابحث")
  if [ -z "$F" ]; then
    adb shell input swipe 540 900 540 1500 250; sleep 2
    F=$(wait_field 4)
  fi
  if [ -z "$F" ]; then miss "DRUG MISS: no search field on home ($tag)"; return 1; fi
  tap $F; sleep 3
  adb shell input text "$q"; sleep 3
  adb shell input keyevent 4; sleep 3
  i=0; R=""
  while [ "$i" -lt 12 ]; do
    R=$(card)
    [ -n "$R" ] && break
    sleep 3; i=$((i+1))
  done
  shot "$tag-01-search"
  dump > "$OUT/$tag-01-search.xml"
  if [ -z "$R" ]; then miss "DRUG MISS: no product card in the results for $q ($tag)"; return 1; fi
  tap $R; sleep 14
  shot "$tag-02-page"
  dump > "$OUT/$tag-02-page.xml"
  dump | grep -qE 'text="(Search results|نتائج البحث)"' && miss "DRUG MISS: the card tap did not leave the results page ($tag)"
  adb shell input swipe 540 1500 540 700 300; sleep 4
  shot "$tag-03-page-scrolled"
  dump > "$OUT/$tag-03-page-scrolled.xml"
}

dose_results() {  # $1 tag, $2 query, $3 age, $4 weight, $5 creatinine, $6 sex label
  tag="$1"; q="$2"; age="$3"; wt="$4"; cr="$5"; sex="$6"
  open_dose "$tag-00-open"
  F=$(wait_field 8)
  if [ -z "$F" ]; then
    # The calculator may want the drug picked before it shows its form; open its own chooser.
    C=$(dump | grep 'text="' | grep -iE 'choose|pick|select|اختر' | centers | head -1)
    if [ -n "$C" ]; then
      tap $C; sleep 10
      shot "$tag-00b-chooser"; dump > "$OUT/$tag-00b-chooser.xml"
      F=$(wait_field 6)
    fi
  fi
  if [ -z "$F" ]; then miss "DOSE MISS: no search field on the dose screen ($tag)"; return 1; fi
  tap $F; sleep 2
  adb shell input text "$q"; sleep 2
  adb shell input keyevent 4; sleep 2
  i=0
  while [ "$i" -lt 20 ]; do
    if dump | grep -q 'text="' && dump | grep -qE 'text="(نتائج البحث|Search results)"' && ! dump | grep -qE 'text="(لا توجد نتائج|No results)"'; then
      N=$(dump | grep -c 'class="android.view.View"' || true)
      [ "${N:-0}" -gt 0 ] && break
    fi
    sleep 3; i=$((i+1))
  done
  shot "$tag-01-search"
  dump > "$OUT/$tag-01-search.xml"
  R=$(card)
  if [ -z "$R" ]; then miss "DOSE MISS: no product card in the results for $q ($tag)"; return 1; fi
  tap $R; sleep 10
  shot "$tag-02-picked"
  dump > "$OUT/$tag-02-picked.xml"
  # The form as it opens, before anything is typed: this is the state whose header must still ask for
  # the age and weight, and the only frame that shows it. The step used to jump from pick straight to
  # the filled form, so the empty-header state was never filmed (main, 1 Jan 2027).
  shot "$tag-02b-form-empty"
  dump > "$OUT/$tag-02b-form-empty.xml"
  dump | grep -qE 'text="(Search results|نتائج البحث)"' && miss "DOSE MISS: the card tap did not open the dose form ($tag)"

  A=$(field_near "السن"); [ -z "$A" ] && A=$(field_near "Age")
  W=$(field_near "الوزن"); [ -z "$W" ] && W=$(field_near "Weight")
  if [ -z "$A" ] || [ -z "$W" ]; then
    # 1.0.276's form labels the age box only with the section title ("THE PATIENT"), so the label
    # lookup finds nothing and the age was never typed - the reason 53064090056 has no dose result.
    # The form carries exactly two fields, age then weight, so fall back to their order.
    F1=$(fields | sed -n 1p); F2=$(fields | sed -n 2p)
    [ -z "$A" ] && A="$F1"
    [ -z "$W" ] && W="$F2"
  fi
  # The field at rest has to read as a box, and one frame with a field focused shows the edge change
  # (main, 1 Jan 2027: the age and weight boxes were invisible on the light grey page). The empty form
  # above is the resting frame; this one is taken with the age box focused, before anything is typed.
  if [ -n "$A" ]; then
    tap $A; sleep 2
    shot "$tag-02c-field-focused"
    dump > "$OUT/$tag-02c-field-focused.xml"
  fi
  if [ -n "$A" ]; then clear_field "$A"; adb shell input text "$age"; sleep 1; fi
  if [ -n "$W" ]; then clear_field "$W"; adb shell input text "$wt"; sleep 1; fi
  adb shell input keyevent 4; sleep 2
  if [ -n "$cr" ]; then
    C=$(field_near "الكرياتينين"); [ -z "$C" ] && C=$(field_near "Creatinine")
    if [ -n "$C" ]; then
      clear_field "$C"; adb shell input text "$cr"; sleep 2; adb shell input keyevent 4; sleep 2
      # The creatinine box stayed empty in run 53130777360 and "Show doses" then produced nothing:
      # type it again if it did not land, and say so if it still will not take it.
      if ! dump | grep -qF "text=\"$cr\""; then
        tap $C; sleep 2; clear_field "$C"; adb shell input text "$cr"; sleep 2; adb shell input keyevent 4; sleep 2
        dump | grep -qF "text=\"$cr\"" || miss "DOSE MISS: the creatinine box would not take $cr ($tag)"
      fi
    fi
    if [ -n "$sex" ]; then X=$(by_text "$sex"); if [ -n "$X" ]; then tap $X; sleep 2; else echo "DOSE NOTE: this build's form has no sex segment ('$sex', $tag)" >> "$OUT/steps.txt"; fi; fi
  fi
  shot "$tag-03-inputs"
  dump > "$OUT/$tag-03-inputs.xml"

  G=$(by_text "اعرض الجرعات"); [ -n "$G" ] || G=$(by_text "Show doses")
  i=0
  while [ -z "$G" ] && [ "$i" -lt 5 ]; do
    adb shell input swipe 540 1300 540 700 250; sleep 2
    G=$(by_text "اعرض الجرعات"); [ -n "$G" ] || G=$(by_text "Show doses")
    i=$((i+1))
  done
  if [ -n "$G" ]; then
    tap $G; sleep 6
    # The result can take a moment, and a frame taken too early is the pre-result screen (run
    # 53126864305 filmed "Enter the age and weight" twice and called it the result). Wait for the
    # prompt to go away, then shoot; if it never does, say so instead of shipping the wrong state.
    i=0
    while [ "$i" -lt 12 ]; do
      dump | grep -qE 'text="(Enter the age and weight to see the doses|أدخل السن والوزن لعرض الجرعات)"' || break
      sleep 3; i=$((i+1))
    done
    # Run 53138039440: the button was enabled (blue, white label), the form was filled, and the tap left
    # the screen exactly as it was. A tap that is lost and a button that computes nothing look identical
    # in one frame, so tap it a second time from a fresh dump before calling it. The app's own contract
    # is to refuse with a stated reason, never to leave the page silent, so two taps with nothing at all
    # is an app-side answer and not a lost touch.
    if dump | grep -qE 'text="(Enter the age and weight to see the doses|أدخل السن والوزن لعرض الجرعات)"'; then
      tr '>' '\n' < "$OUT/$tag-03-inputs.xml" | sed -n 's/.*text="\([^"]*\)".*/\1/p' | grep -v '^$' > "$OUT/$tag-03b-inputs-before-tap.txt"
      adb logcat -d 2>/dev/null | grep -iE 'PdDose|PdTrace .*(dose|plan)|Exception' | tail -30 > "$OUT/$tag-04a-tap-logcat.txt" || true
      G2=$(by_text "اعرض الجرعات"); [ -n "$G2" ] || G2=$(by_text "Show doses")
      if [ -n "$G2" ]; then
        tap $G2; sleep 8
        i=0
        while [ "$i" -lt 10 ]; do
          dump | grep -qE 'text="(Enter the age and weight to see the doses|أدخل السن والوزن لعرض الجرعات)"' || break
          sleep 3; i=$((i+1))
        done
      fi
      # What the page says after the taps, compared with what it said before them. A refusal or a
      # guidance card is a real answer even when the prompt line at the top of the page stays put, and
      # run 53142036696 showed that line is a header, not a state: it is still there on a page that has
      # answered. So the comparison decides, not the header.
      # The workflow runs this file with sh, which has no process substitution: pipe the dump.
      dump | tr '>' '\n' | sed -n 's/.*text="\([^"]*\)".*/\1/p' | grep -v '^$' > "$OUT/$tag-04b-after-tap-texts.txt" 2>/dev/null || true
      if [ -s "$OUT/$tag-03b-inputs-before-tap.txt" ] && \
         ! diff -q "$OUT/$tag-03b-inputs-before-tap.txt" "$OUT/$tag-04b-after-tap-texts.txt" >/dev/null 2>&1; then
        echo "DOSE NOTE: the page changed after Show doses, so it answered ($tag)" >> "$OUT/steps.txt"
        diff "$OUT/$tag-03b-inputs-before-tap.txt" "$OUT/$tag-04b-after-tap-texts.txt" | head -20 >> "$OUT/steps.txt"
      elif dump | grep -qE 'text="(Enter the age and weight to see the doses|أدخل السن والوزن لعرض الجرعات)"'; then
        miss "DOSE MISS: two taps on Show doses produced nothing at all, and no refusal on screen ($tag)"
        adb logcat -d 2>/dev/null | grep -iE 'PdDose|Exception|FATAL' | tail -30 > "$OUT/$tag-04b-tap2-logcat.txt" || true
      else
        echo "DOSE NOTE: the first tap was lost, the second one computed ($tag)" >> "$OUT/steps.txt"
      fi
    fi
  else miss "DOSE MISS: no Show doses button ($tag)"; fi
  # His question, 1 Jan 2027: does the creatinine box refuse a typed value (an app bug he would hit) or
  # does the harness never focus it? Type into it with the keyboard up, screenshot that, then try a value
  # without the decimal point and read the field back from the dump each time.
  CC=$(field_near "Creatinine"); [ -z "$CC" ] && CC=$(field_near "الكرياتينين")
  if [ -n "$CC" ]; then
    tap $CC; sleep 2
    # Clear first: the probe used to append to whatever the case had typed, so the frames taken after
    # it read "2.52.525" and no longer showed the value the calculator was given (run 53138039440).
    clear_field "$CC"
    adb shell input text "2.5"; sleep 3
    shot "$tag-06-creatinine-typed"
    dump > "$OUT/$tag-06-creatinine-typed.xml"
    {
      echo "--- $tag after typing 2.5"
      dump | grep -o 'text="[^"]*"' | grep -v 'text=""' | sed -n '/Creatinine\|الكرياتينين/,$p' | head -6
    } >> "$OUT/creatinine.txt"
    adb shell input keyevent 4; sleep 2
    clear_field "$CC"
    adb shell input text "25"; sleep 2
    dump > "$OUT/$tag-07-creatinine-digits.xml"
    {
      echo "--- $tag after typing 25"
      dump | grep -o 'text="[^"]*"' | grep -v 'text=""' | sed -n '/Creatinine\|الكرياتينين/,$p' | head -6
    } >> "$OUT/creatinine.txt"
    shot "$tag-08-creatinine-digits"
  else
    miss "CREATININE PROBE: no creatinine field found ($tag)"
  fi
  shot "$tag-04-result"
  adb logcat -d -s PdPackRead:D 2>/dev/null | tail -40 > "$OUT/$tag-leaflet-log.txt"
  dump > "$OUT/$tag-04-result.xml"
  tr '>' '\n' < "$OUT/$tag-04-result.xml" | sed -n 's/.*text="\([^"]*\)".*/\1/p' | grep -v '^$' > "$OUT/$tag-04-result-texts.txt" 2>/dev/null || true
  adb shell input swipe 540 1400 540 800 300; sleep 3
  shot "$tag-05-result-scrolled"
  dump > "$OUT/$tag-05-result-scrolled.xml"
}

set_lang_ar() {
  S=$(by_desc "Settings")
  [ -z "$S" ] && S=$(by_desc "الإعدادات")
  if [ -z "$S" ]; then
    # A dump that came back empty reads exactly like a bar with no Settings icon, and that is what run
    # 53142036696 recorded: lang-settings.xml was written empty, the switch was abandoned, and every
    # "ar" frame after it was English. Go home and ask again before believing it.
    go_home >/dev/null 2>&1 || true
    sleep 4
    S=$(by_desc "Settings"); [ -z "$S" ] && S=$(by_desc "الإعدادات")
  fi
  if [ -z "$S" ]; then miss "LANG MISS: no Settings entry in the bottom bar, twice, after a fresh launch"; return 1; fi
  tap $S; sleep 8
  dump > "$OUT/lang-settings.xml"
  # The settings page can take longer than one dump on a cold start; retry the tap once rather than
  # reading an empty tree as "the page has no language row".
  i=0
  while [ "$i" -lt 4 ] && [ ! -s "$OUT/lang-settings.xml" ]; do
    sleep 5; tap $S; sleep 6; dump > "$OUT/lang-settings.xml"; i=$((i+1))
  done
  A=$(by_text "عربي")
  if [ -z "$A" ]; then
    # The language row sits below the fold on some builds; open it, then pick Arabic.
    R=$(by_text "Language"); [ -z "$R" ] && R=$(by_text "اللغة")
    if [ -n "$R" ]; then tap $R; sleep 6; dump > "$OUT/lang-row.xml"; A=$(by_text "عربي"); fi
  fi
  if [ -z "$A" ]; then
    # The Language tile is near the TOP of the Settings page - the run that filmed that page shows
    # "Language / عربي / EN" as its third, fourth and fifth lines. Every earlier failure was the page
    # being dumped before it drew, and then the scroll walked the tile off the screen. So: no scrolling.
    # Wait for the page, and if the tile is not there, go back to the top and wait again.
    A=$(settle_text "عربي" 10)
    if [ -z "$A" ]; then
      adb shell input swipe 540 400 540 1300 300; sleep 2
      A=$(settle_text "عربي" 8)
    fi
  fi
  if [ -n "$A" ]; then
    tap $A; sleep 10
  else
    miss "LANG MISS: the settings page shows no عربي segment"; return 1
  fi
  adb shell input keyevent 4; sleep 8
  if dump | grep -qE 'text="(All sections|كل الأقسام)"' && ! dump | grep -q 'text="كل الأقسام"'; then
    miss "LANG MISS: the app is still in English after the Arabic tap"
  else
    echo "switched to Arabic" >> "$OUT/steps.txt"
  fi
}


# The therapeutic directory: the screen that draws his own 94 icons. Reached from home's "All
# sections" tile, then scrolled once so a second row of sections is in the frame.
# The directory is the home section «التصنيفات العلاجية» / "Therapeutic Classes" and its
# "View All (N)" action opens it. Tapping "All sections" only opens the search-scope dropdown: run
# 53064090056 filmed that menu instead of the directory in both languages.
tap_prefix() {  # $1 fixed text prefix -> tap the innermost clickable box around that label
  L=$(dump | grep -F "text=\"$1" | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' | head -1)
  [ -z "$L" ] && return 1
  X=$(echo "$L" | awk '{print int(($1+$3)/2)}')
  Y=$(echo "$L" | awk '{print int(($2+$4)/2)}')
  C=$(dump | grep 'clickable="true"' \
    | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' \
    | awk -v x="$X" -v y="$Y" '$1<=x && x<=$3 && $2<=y && y<=$4 {print int(($1+$3)/2) " " int(($2+$4)/2)}' | tail -1)
  if [ -n "$C" ]; then tap $C; else tap $X $Y; fi
}

# The home strip's companies and the companies page: the two places whose logos were drawn from
# display names only, so a company whose table name is not the logo store's key drew nothing. Both
# screens write a `card.logo` line for every company the store cannot resolve, which is the answer to
# "which companies still miss" - so logcat is taken right after each screen, not at the end.
companies() {  # $1 tag
  tag="$1"
  go_home
  to_top
  adb logcat -c >/dev/null 2>&1 || true
  # The logo strip sits under the Pharma Companies heading, not at the top of home: scroll to it, or the
  # frame shows the header and proves nothing (run 53105371067 shot the top).
  i=0
  while [ "$i" -lt 12 ]; do
    if dump | grep -qE 'text="(Pharma Companies|شركات الأدوية)'; then break; fi
    adb shell input swipe 540 1500 540 800 300; sleep 3
    i=$((i+1))
  done
  if ! dump | grep -qE 'text="(Pharma Companies|شركات الأدوية)'; then
    miss "COMPANIES MISS: the Pharma Companies heading never came on screen ($tag)"
  fi
  sleep 3
  shot "$tag-01-home-strip"
  dump > "$OUT/$tag-01-home-strip.xml"
  # The companies row is further down than the classes row: take a second frame two swipes lower so the
  # tile with its logo behind the card is actually on screen (both languages showed the classes only).
  adb shell input swipe 540 1500 540 800 300; sleep 2
  adb shell input swipe 540 1500 540 800 300; sleep 3
  shot "$tag-01b-home-strip-lower"
  dump > "$OUT/$tag-01b-home-strip-lower.xml"
  adb logcat -d -s PdTrace:I > "$OUT/$tag-02-home-strip-logcat.txt" 2>/dev/null || true
  # Two "View All" actions exist (Therapeutic Classes and Pharma Companies); the companies one comes
  # second on the page, so take the last match rather than the first.
  ok=""
  i=0
  while [ "$i" -lt 6 ]; do
    if dump | grep -qF 'text="View All'; then ok=1; break; fi
    if dump | grep -qF 'text="عرض الكل'; then ok=1; break; fi
    adb shell input swipe 540 1500 540 800 300; sleep 3
    i=$((i+1))
  done
  # The heading can sit at the very bottom of the page, with its own View All underneath the floating
  # bar, where no tap can reach it (run 53114607176 fell back and opened the classes again). Pull the
  # page up until a View All appears below the heading and clear of the bar.
  i=0
  while [ "$i" -lt 4 ]; do
    C=$(label_below_heading "Pharma Companies" "View All"); [ -z "$C" ] && C=$(label_below_heading "شركات الأدوية" "عرض الكل")
    [ -n "$C" ] && break
    adb shell input swipe 540 1200 540 900 300; sleep 3
    i=$((i+1))
  done
  [ -z "$C" ] && C=$(label_below_heading "Pharma Companies" "View All"); [ -z "$C" ] && C=$(label_below_heading "شركات الأدوية" "عرض الكل")
  [ -z "$C" ] && C=$(label_above_nav_last "View All"); [ -z "$C" ] && C=$(label_above_nav_last "عرض الكل")
  if [ -z "$C" ]; then miss "COMPANIES MISS: no Pharma Companies View All clear of the bottom bar ($tag)"; return 1; fi
  tap $C
  sleep 14
  if ! dump | grep -qE 'text="(Pharma companies|Pharma Companies|شركات الأدوية)'; then
    miss "COMPANIES MISS: the View All opened something else ($tag): $(dump | grep -o 'text="[^"]*"' | grep -v 'text=""' | head -2 | tr '\n' ' ')"
    adb shell input keyevent 4; sleep 4
    i=0
    while [ "$i" -lt 3 ]; do adb shell input swipe 540 1500 540 800 300; sleep 2; i=$((i+1)); done
    C=$(label_above_nav_last "View All"); [ -z "$C" ] && C=$(label_above_nav_last "عرض الكل")
    if [ -n "$C" ]; then tap $C; sleep 14; fi
  fi
  shot "$tag-03-companies-page"
  dump > "$OUT/$tag-03-companies-page.xml"
  adb logcat -d -s PdTrace:I > "$OUT/$tag-04-companies-page-logcat.txt" 2>/dev/null || true
  adb shell input swipe 540 1500 540 700 300; sleep 3
  shot "$tag-05-companies-page-scrolled"
  dump > "$OUT/$tag-05-companies-page-scrolled.xml"
}


# Arabic characters cannot go through `adb shell input text` (ASCII only), so a one-letter Arabic query
# needs ADBKeyboard. Installed and selected only for the call that needs it.

# Put a real keyboard back after ADBKeyboard: while it stays selected, plain `adb shell input text`
# stops landing and the later steps film empty fields (run 53123264146 lost the drug page and the dose
# tile that way).
restore_ime() {
  for ime in $(adb shell ime list -s 2>/dev/null | tr -d '\r'); do
    case "$ime" in *adbkeyboard*) continue;; esac
    adb shell ime set "$ime" >/dev/null 2>&1 && return 0
  done
  return 0
}

type_unicode() {  # $1 text
  if ! adb shell pm list packages 2>/dev/null | grep -q 'com.android.adbkeyboard'; then
    adb install -r -t ci/ADBKeyboard.apk >> "$OUT/typing.txt" 2>&1 || echo "ADBKeyboard install failed" >> "$OUT/typing.txt"
  fi
  before=$(adb shell settings get secure default_input_method 2>/dev/null | tr -d '\r')
  adb shell ime enable com.android.adbkeyboard/.AdbIME >/dev/null 2>&1 || true
  adb shell ime set com.android.adbkeyboard/.AdbIME >/dev/null 2>&1 || true
  sleep 2
  adb shell am broadcast -a ADB_INPUT_TEXT --es msg "$1" >> "$OUT/typing.txt" 2>&1 || true
  sleep 3
  restore_ime
  return 0
}

# His report, 1 Jan 2027: any search showed the same list from the first typed letter, headed by
# One-Alpha. 1.0.281 makes one letter filter on that letter, so the frame has to show two things: the
# names that come back start with it, and the old default list (One-Alpha first) is gone.
search_letter() {  # $1 tag, $2 letter, $3 unicode(0/1)
  tag="$1"; q="$2"; uni="${3:-0}"
  go_home
  to_top
  F=$(wait_field 10); [ -z "$F" ] && F=$(by_desc "Search"); [ -z "$F" ] && F=$(by_text "Search")
  if [ -z "$F" ]; then miss "SEARCH MISS: no search field on home ($tag)"; return 1; fi
  tap $F; sleep 3
  if [ "$uni" = "1" ]; then type_unicode "$q"; else adb shell input text "$q"; fi
  sleep 6
  # A letter that never reached the field films the home screen and proves nothing (run 53114607176):
  # say it as a miss instead of leaving it to the picture.
  if ! dump | grep -qF "text=\"$q"; then
    miss "TYPING MISS: the letter $q never reached the search field ($tag)"
  fi
  # The home suggestion row draws from the same query, before anything is submitted.
  shot "$tag-01-suggest"
  dump > "$OUT/$tag-01-suggest.xml"
  adb shell input keyevent 4; sleep 5
  shot "$tag-02-results"
  dump > "$OUT/$tag-02-results.xml"
  D=$(dump)
  if echo "$D" | grep -qF 'text="One-Alpha'; then
    miss "SEARCH MISS: One-Alpha is back on top for the letter $q ($tag)"
  fi
  hits=$(echo "$D" | grep -oiF "text=\"$q" | wc -l)
  empty=$(echo "$D" | grep -cE 'text="(No results|مفيش نتائج|لا توجد نتائج)' || true)
  echo "letter=$q names-starting-with-it=$hits empty-state=$empty" >> "$OUT/search.txt"
  if [ "$hits" -eq 0 ] && [ "$empty" -eq 0 ]; then
    miss "SEARCH MISS: no name starts with $q and no empty state either ($tag)"
  fi
}

directory() {  # $1 tag
  tag="$1"
  # Run 53069381486 filmed the Settings screen here: go_home's launch came back on the last tab, so
  # the step searched a screen that has no View All and then tapped something else. Check for home
  # itself and relaunch once before going any further.
  n=0
  while [ "$n" -lt 2 ]; do
    go_home
    to_top
    home_showing && break
    n=$((n+1))
  done
  if ! home_showing; then
    miss "DIR MISS: the app is not on home ($tag): $(dump | grep -o 'text="[^"]*"' | grep -v 'text=""' | head -3 | tr '\n' ' ')"
    return 1
  fi
  ok=""
  i=0
  while [ "$i" -lt 8 ]; do
    if [ -n "$(label_above_nav 'View All')" ] || [ -n "$(label_above_nav 'عرض الكل')" ]; then ok=1; break; fi
    adb shell input swipe 540 1500 540 800 300; sleep 3
    i=$((i+1))
  done
  if [ -z "$ok" ]; then miss "DIR MISS: no Therapeutic Classes 'View All' clear of the bottom bar on home ($tag)"; return 1; fi
  C=$(label_above_nav "View All"); [ -z "$C" ] && C=$(label_above_nav "عرض الكل")
  if [ -z "$C" ]; then miss "DIR MISS: the View All action could not be tapped ($tag)"; return 1; fi
  tap $C
  sleep 14
  # Say what the tap actually opened, so a wrong screen is visible in misses.txt instead of only in
  # the picture.
  if dump | grep -q 'text="Settings &amp; Data"'; then
    miss "DIR MISS: the View All tap opened Settings ($tag)"
  elif dump | grep -qE 'text="(All sections|كل الأقسام)"'; then
    miss "DIR MISS: still on home after the View All tap ($tag)"
  fi
  shot "$tag-01-directory"
  dump > "$OUT/$tag-01-directory.xml"
  adb shell input swipe 540 1500 540 700 300; sleep 4
  shot "$tag-02-directory-scrolled"
  dump > "$OUT/$tag-02-directory-scrolled.xml"
  adb logcat -d -t 300 > "$OUT/$tag-03-logcat.txt" 2>/dev/null || true
}

# The Updates screen, reached the way a person reaches it. There is no Updates tab in the bottom bar
# (run 53136302196 recorded UPDATES MISS); the screen lives inside Settings. The notice is filmed rather
# than trusted: his report was that the data-update row stayed after the update finished and stacked
# seven deep, so the frame after the download is the one that answers him.
open_updates() {  # -> centre of the packs list entry, or nothing
  # Run 53287131836 landed on the Notifications screen twice, once in the leaflets step and once here:
  # the first thing this function asked for was content-desc "Updates", and the bell in the app's top
  # bar carries exactly that, so the frame came back as "No notifications right now". The bell is gone
  # from this list of candidates. What 1.0.293 actually draws is Settings with one row named
  # "Updates & Offline Database" (SettingsScreen), and that row opens the list with one line per pack.
  U=$(by_text_prefix "Manage downloaded packs"); [ -n "$U" ] && { echo "$U"; return 0; }
  ST=$(by_desc "Settings"); [ -z "$ST" ] && ST=$(by_desc "الإعدادات")
  [ -z "$ST" ] && ST=$(by_text "Settings"); [ -z "$ST" ] && ST=$(by_text "الإعدادات")
  [ -z "$ST" ] && return 1
  tap $ST; sleep 6
  U=$(settle_text "Manage downloaded packs" 8); [ -n "$U" ] && { echo "$U"; return 0; }
  # The settings section's own row, by the words it draws. The ampersand is escaped in the dump.
  i=0
  while [ "$i" -lt 6 ]; do
    U=$(dump | grep -F 'text="Updates &amp; Offline Database"' | centers | head -1)
    [ -z "$U" ] && U=$(dump | grep -F 'text="التحديثات وقاعدة البيانات"' | centers | head -1)
    [ -n "$U" ] && { echo "$U"; return 0; }
    adb shell input swipe 540 1200 540 500 300; sleep 2
    i=$((i+1))
  done
  U=$(settle_text "Updates &amp; Offline" 3); [ -n "$U" ] && { echo "$U"; return 0; }
  return 1
}

updates_tab() {  # $1 tag
  tag="$1"
  go_home
  U=$(open_updates)
  if [ -z "$U" ]; then
    miss "UPDATES MISS: no Updates entry reachable from Settings ($tag): $(dump | grep -o 'text="[^"]*"' | grep -v 'text=""' | head -4 | tr '\n' ' ')"
    return 1
  fi
  tap $U; sleep 8
  shot "$tag-01-updates-before"
  dump > "$OUT/$tag-01-updates-before.xml"
  grep -o 'text="[^"]*"' "$OUT/$tag-01-updates-before.xml" | grep -v 'text=""' > "$OUT/$tag-01-updates-before-texts.txt"
  # Only the pack's own action. A bare "Update" on this page is the APP update button, and tapping it
  # would start downloading an APK inside the emulator - the opposite of what this step is filming.
  D=$(by_text "Download"); [ -z "$D" ] && D=$(by_text "تنزيل")
  [ -z "$D" ] && D=$(by_text "Download update"); [ -z "$D" ] && D=$(by_text "تنزيل التحديث")
  PENDING=$(by_text "Update available"); [ -z "$PENDING" ] && PENDING=$(by_text "تحديث متاح")
  if [ -z "$D" ] && [ -z "$PENDING" ]; then
    # Nothing is outstanding on this phone, so there is no notice to film. It is not faked: clearing the
    # app's data was tried in run 53178914300 and it signs the phone out, which then broke every step
    # after it (the app sat on "Sign in to your account" for the rest of the run). The honest answer is
    # that the state is not on this phone right now, and the pending frame is filmed on a run that
    # starts while a pack is genuinely behind.
    echo "nothing pending on the Updates screen; no notice to film ($tag)" >> "$OUT/steps.txt"
  fi
  if [ -z "$D" ] && [ -n "$PENDING" ]; then
    # The row states the state but offers no separate button: tap the row itself.
    D="$PENDING"
  fi
  if [ -n "$D" ]; then
    tap $D; sleep 10
    i=0
    while [ "$i" -lt 30 ]; do
      if ! dump | grep -qE 'text="(Download|تنزيل|Update|تحديث)'; then break; fi
      sleep 10; i=$((i+1))
    done
    echo "update run took ${i}0s ($tag)" >> "$OUT/steps.txt"
  else
    echo "no pack is behind on this phone, so there is no download to run ($tag)" >> "$OUT/steps.txt"
  fi
  shot "$tag-02-updates-after"
  dump > "$OUT/$tag-02-updates-after.xml"
  grep -o 'text="[^"]*"' "$OUT/$tag-02-updates-after.xml" | grep -v 'text=""' > "$OUT/$tag-02-updates-after-texts.txt"
}

# The filters sheet in a zero-result state: the empty state the owner approved inside the sheet.
# A search that matches nothing is the deterministic way in - the sheet's own count is 0 the moment it
# opens - rather than hunting for a chip combination that happens to exclude everything.
filters_empty() {  # $1 tag, $2 query
  tag="$1"; q="$2"
  go_home
  F=$(wait_field 10)
  if [ -z "$F" ]; then miss "FILTERS MISS: no search field on home ($tag)"; return 1; fi
  tap $F; sleep 2
  adb shell input text "$q"; sleep 7
  adb shell input keyevent 4; sleep 3
  B=$(by_desc "Filters"); [ -z "$B" ] && B=$(by_desc "الفلاتر")
  [ -z "$B" ] && B=$(by_text "Filters"); [ -z "$B" ] && B=$(by_text "الفلاتر")
  if [ -z "$B" ]; then miss "FILTERS MISS: no filter button on the results page ($tag)"; return 1; fi
  tap $B; sleep 6
  shot "$tag-01-sheet"
  dump > "$OUT/$tag-01-sheet.xml"
  if dump | grep -qE 'text="(No products match these filters|مفيش منتجات بالفلاتر دي)"'; then
    shot "$tag-02-empty"
    dump > "$OUT/$tag-02-empty.xml"
    echo "filters empty state shown as the sheet opened ($tag)" >> "$OUT/steps.txt"
    return 0
  fi
  # Run 53196645674: the "zzzq" search still left 1 result, so the sheet opened with something to
  # filter. The counts printed beside each option are computed for that result set, so an option with
  # nothing behind it is the surest way to the zero state - it excludes everything that is left.
  for L in "Available" "متوفر" "Not found" "غير متوفر"; do
    X=$(by_text "$L"); [ -z "$X" ] && continue
    tap $X; sleep 3
    if dump | grep -qE 'text="(No products match these filters|مفيش منتجات بالفلاتر دي)"'; then
      shot "$tag-02-empty"
      dump > "$OUT/$tag-02-empty.xml"
      echo "filters empty state reached by selecting '$L' ($tag)" >> "$OUT/steps.txt"
      return 0
    fi
  done
  # The message is drawn at the foot of the scroll column, below the Options card, so a dump of the
  # visible screen never contains it - run 53213100611 read "never showed" on a build that does draw
  # it (1.0.291). Scroll to the bottom before calling it missing.
  i=0
  while [ "$i" -lt 6 ]; do
    adb shell input swipe 540 1300 540 600 250; sleep 2
    if dump | grep -qE 'text="(No products match these filters|مفيش منتجات بالفلاتر دي)"'; then
      shot "$tag-02-empty"
      dump > "$OUT/$tag-02-empty.xml"
      echo "filters empty state found after scrolling ($tag)" >> "$OUT/steps.txt"
      return 0
    fi
    i=$((i+1))
  done
  # Still nothing: turn on a couple of chips and look again, so the state is reached by using the
  # sheet the way a person would rather than by guessing a coordinate.
  i=0
  while [ "$i" -lt 6 ]; do
    C=$(dump | grep -o 'text="[^"]*"' | sed -n 's/.*text="\([^"]*\)".*/\1/p' | grep -viE '^(الفلاتر|Filters|مسح|Clear|تم|Apply|ترتيب|Sort)$' | sed -n "$((i+1))p")
    if [ -z "$C" ]; then break; fi
    X=$(by_text "$C")
    if [ -n "$X" ]; then tap $X; sleep 3; fi
    if dump | grep -qE 'text="(No products match these filters|مفيش منتجات بالفلاتر دي)"'; then
      shot "$tag-02-empty"
      dump > "$OUT/$tag-02-empty.xml"
      echo "filters empty state reached after $((i+1)) chip(s) ($tag)" >> "$OUT/steps.txt"
      return 0
    fi
    i=$((i+1))
  done
  # Whether or not the message was found, film the foot of the page: a visible-only dump is not
  # proof that the state is absent, and the message sits below the Options card (run 53213100611).
  i=0
  while [ "$i" -lt 4 ]; do adb shell input swipe 540 1500 540 500 200; sleep 1; i=$((i+1)); done
  shot "$tag-02-bottom"
  dump > "$OUT/$tag-02-bottom.xml"
  if dump | grep -qE 'text="(No products match these filters|مفيش منتجات بالفلاتر دي)"'; then
    shot "$tag-02-empty"
    echo "filters empty state found at the foot of the page ($tag)" >> "$OUT/steps.txt"
    return 0
  fi
  miss "FILTERS MISS: the sheet never showed its empty state ($tag)"
  shot "$tag-02-empty-missing"
  dump > "$OUT/$tag-02-empty-missing.xml"
}

# --- English: the drug page, then the dose results
ensure_leaflets() {  # $1 tag
  tag="$1"
  # The packs screen has resisted three attempts, each failing a different way (Notifications, Settings
  # & Data twice), so this step now records every stage and decides by what the page actually shows:
  # the list carries pack names, the Settings page carries the entry's label.
  on_list() { dump | grep -qE 'text="(Medicines|Doses|Leaflets|Interactions|Images|Search index|الأدوية|الجرعات|النشرات)'; }
  P=$(open_updates "$tag") || true
  sleep 3
  shot "$tag-00-settings"
  dump > "$OUT/$tag-00-settings.xml"
  if ! on_list; then
    S=$(dump | grep -F 'text="Updates &amp; Offline Database"' | centers | head -1)
    [ -z "$S" ] && S=$(dump | grep -F 'text="Updates' | centers | head -1)
    [ -n "$S" ] && { tap $S; sleep 8; }
    shot "$tag-01-packs"
    dump > "$OUT/$tag-01-packs.xml"
  fi
  if ! on_list; then
    # One retry from a clean page: back out, come in again, tap the same label.
    adb shell input keyevent 4; sleep 3
    S=$(dump | grep -F 'text="Updates' | centers | head -1)
    [ -n "$S" ] && { tap $S; sleep 10; }
    shot "$tag-01b-packs-retry"
    dump > "$OUT/$tag-01b-packs-retry.xml"
  fi
  if ! on_list; then miss "LEAFLETS MISS: the packs list never drew ($tag)"; return 1; fi
  L=$(dump | grep -iE 'text="[^"]*(Leaflet|leaflet|نشرات|النشرة)' | centers | head -1)
  if [ -z "$L" ]; then miss "LEAFLETS MISS: the packs list shows no leaflet row ($tag)"; return 1; fi
  tap $L; sleep 6
  shot "$tag-02-row"
  dump > "$OUT/$tag-02-row.xml"
  D=$(dump | grep 'text="' | grep -iE 'text="[^"]{0,30}(Download|download|تحميل|نزّل|تنزيل|Install|تثبيت)[^"]{0,30}"' | centers | head -1)
  if [ -z "$D" ]; then
    echo "leaflets: its row offers no download - the pack is already installed ($tag)" >> "$OUT/steps.txt"
    return 0
  fi
  tap $D; sleep 12
  i=0
  while [ "$i" -lt 40 ]; do
    dump | grep -qiE 'text="[^"]{0,30}(Download|تحميل|نزّل|تنزيل)[^"]{0,30}"' || break
    sleep 15; i=$((i+1))
  done
  shot "$tag-03-after"
  dump > "$OUT/$tag-03-after.xml"
  echo "leaflets: install tapped, waited $((i * 15))s for it to finish ($tag)" >> "$OUT/steps.txt"
  return 0
}


# The alternatives screen, opened the way a person opens it: the drug page's own Alternatives tile,
# which carries the product with it. The frame that matters is a row with two comparison chips - how
# much cheaper, and the reference price - because that is what 1.0.293 changed: the row is the shared
# search card now, and the percentage is gone (main, 2 Jan 2027).
alternatives_frame() {  # $1 tag, $2 query
  tag="$1"; q="$2"
  drug_page "$tag-drug" "$q" || return 1
  i=0; A=""
  while [ "$i" -lt 6 ]; do
    A=$(by_text "Alternatives"); [ -z "$A" ] && A=$(by_text "البدائل")
    [ -n "$A" ] && break
    adb shell input swipe 540 1500 540 800 300; sleep 3; i=$((i+1))
  done
  if [ -z "$A" ]; then miss "ALTERNATIVES MISS: no Alternatives tile on the drug page ($tag)"; return 1; fi
  tap $A; sleep 12
  shot "$tag-01-alternatives"
  dump > "$OUT/$tag-01-alternatives.xml"
  grep -o 'text="[^"]*"' "$OUT/$tag-01-alternatives.xml" | grep -v 'text=""' > "$OUT/$tag-01-alternatives-texts.txt"
  if grep -qiE 'cheaper|أرخص' "$OUT/$tag-01-alternatives-texts.txt"; then
    echo "alternatives: a row carries the cheaper chip ($tag)" >> "$OUT/steps.txt"
  else
    miss "ALTERNATIVES MISS: no row with a cheaper chip on screen ($tag)"
  fi
  adb shell input swipe 540 1400 540 900 300; sleep 3
  shot "$tag-02-alternatives-scrolled"
  dump > "$OUT/$tag-02-alternatives-scrolled.xml"
}

drug_page en-drug-augmentin "Augmentin"
drug_page en-drug-panadol "Panadol"
directory en-directory
companies en-companies
drug_page en-cosmetic-nivea "Nivea"
alternatives_frame en-alt "Augmentin"
search_letter en-letter-k "k" 0
search_letter en-letter-none "ڤ" 1
ensure_leaflets leaflets
dose_results en-dose "Primperan" 60 80 "2.5" "Male"
# The filters screen opened from a search that has real rows, so the dosage-form note has something
# to count and nothing is selected yet (main, 1 Jan 2027: the note printed "0 forms" beside an All
# chip showing one result, which read as a broken count).
# The leaflets pack is 337 MB and the first-run download does not always bring it: the renal
# guidance row then falls back to the generic sentence, and "the lookup found nothing" cannot be told
# apart from "the pack is not here" (main, 2 Jan 2027). This step records which packs the phone holds,
# installs the leaflets pack when it is missing, and says which of the two it was.

filters_form_count() {  # $1 tag, $2 query
  tag="$1"; q="$2"
  go_home
  F=$(wait_field 10)
  if [ -z "$F" ]; then miss "FORMS MISS: no search field on home ($tag)"; return 1; fi
  tap $F; sleep 2
  adb shell input text "$q"; sleep 7
  adb shell input keyevent 4; sleep 3
  B=$(by_desc "Filters"); [ -z "$B" ] && B=$(by_desc "الفلاتر")
  [ -z "$B" ] && B=$(by_text "Filters"); [ -z "$B" ] && B=$(by_text "الفلاتر")
  if [ -z "$B" ]; then miss "FORMS MISS: no filter button on the results page ($tag)"; return 1; fi
  tap $B; sleep 6
  shot "$tag-01-formcount"
  dump > "$OUT/$tag-01-formcount.xml"
  echo "filters form count filmed from a '$q' search ($tag)" >> "$OUT/steps.txt"
}

filters_form_count en-forms "Panadol"
filters_empty en-filters "zzzq"
updates_tab en-updates
shot 04-en-done

# --- Arabic: the same two surfaces, in the language he reads them in
set_lang_ar
drug_page ar-drug-augmentin "Augmentin"
drug_page ar-drug-panadol "Panadol"
directory ar-directory
companies ar-companies
drug_page ar-cosmetic-nivea "Nivea"
alternatives_frame ar-alt "Augmentin"
search_letter ar-letter-k "ك" 1
search_letter ar-letter-none "ڤ" 1
search_letter ar-letter-x "x" 0
dose_results ar-dose "Primperan" 60 80 "2.5" "أنثى"
filters_form_count ar-forms "Panadol"
filters_empty ar-filters "zzzq"

ls -l "$OUT"
