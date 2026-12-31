#!/usr/bin/env bash
# The dose calculator's rebuilt result page, photographed on a phone running the published APK:
# the adult result, the pediatric Augmentin case with its danger row, and the metoclopramide case
# with the renal/hepatic chips and the CrCl badge. Nothing is built here and nothing is published.
set -uo pipefail
PKG="${PKG:-com.pharmadex.app}"
OUT="${OUT:-proof-out-dose}"
mkdir -p "$OUT"

HEAD_VER=$(curl -s https://cdn.pharmadex.workers.dev/versions.json | python3 -c "import json,sys; d=json.load(sys.stdin); d=d[0] if isinstance(d,list) else d; print(d['version_name'])" 2>/dev/null)
APK_URL="${APK_URL:-https://cdn.pharmadex.workers.dev/releases/pharmadex-${HEAD_VER:-1.0.269}.apk}"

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
by_text_sub() { dump | grep 'text="' | grep -iF "$1" | centers | head -1; }
fields() { dump | grep -F 'class="android.widget.EditText"' | centers; }
tap() { adb shell input tap "$1" "$2"; sleep 1; }
shot() { adb exec-out screencap -p > "$OUT/$1.png" 2>/dev/null || true; echo "shot $1"; }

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
  [ -n "$B" ] && { tap $B; sleep 15; }
fi
shot 02-after-signin

# The first-run setup owns the first download; its button sits below the fold.
i=0
while [ "$i" -lt 10 ]; do
  D=$(dump | grep 'text="' | grep -iE 'text="[^"]{0,40}(start the download|download)[^"]{0,40}"' | centers | head -1)
  [ -n "$D" ] && break
  adb shell input swipe 540 1700 540 800 250; sleep 2
  i=$((i + 1))
done
[ -n "${D:-}" ] && { tap $D; sleep 8; }
# The pack must be complete before a dose can be planned; home coming up is the sign it is.
i=0
while [ "$i" -lt 24 ]; do
  dump | grep -qE 'text="(Quick tools|All tools|All sections|الأدوات السريعة)"' && { echo "home after $((i*15))s" >> "$OUT/steps.txt"; break; }
  sleep 15; i=$((i + 1))
done
sleep 10
shot 03-home

# Arabic, because that is the language he reads the dose pages in.
S=$(dump | grep -F 'content-desc="Settings"' | centers | head -1)
if [ -n "$S" ]; then
  tap $S; sleep 8
  A=$(by_text "عربي")
  [ -n "$A" ] && { tap $A; sleep 8; echo "switched to Arabic" >> "$OUT/steps.txt"; }
else
  echo "LANG MISS: no Settings entry" >> "$OUT/misses.txt"
fi

field_near() {  # $1 label text -> centre of the EditText on that label's row
  LY=$(dump | grep -F "text=\"$1\"" | centers | head -1 | awk '{print $2}')
  [ -z "$LY" ] && return 1
  dump | grep -F 'class="android.widget.EditText"' | centers | awk -v ly="$LY" '{d=$2-ly; if(d<0)d=-d; if(best==""||d<best){best=d; line=$0}} END{print line}'
}

clear_field() {  # $1 centre
  tap $1; sleep 1
  adb shell input keyevent 123 >/dev/null 2>&1 || true
  i=0; while [ $i -lt 12 ]; do adb shell input keyevent 67; i=$((i+1)); done
  sleep 1
}


# The topmost clickable row under the results heading: the result cards carry the Arabic brand name,
# not the Latin query, so matching the typed text taps the search box instead (run 52970950227).
first_card_below_results() {
  HDR=$(dump | grep -F 'text="نتائج البحث"' | centers | head -1 | awk '{print $2}')
  [ -z "$HDR" ] && HDR=$(dump | grep -F 'text="Search results"' | centers | head -1 | awk '{print $2}')
  [ -z "$HDR" ] && return 1
  dump | grep -F 'clickable="true"' | centers | awk -v hy="$HDR" '$2 > hy + 20 {print}' | sort -k2 -n | head -1
}

dose_case() {  # $1 tag, $2 drug query, $3 age, $4 weight, $5 creatinine, $6 sex label
  tag="$1"; q="$2"; age="$3"; wt="$4"; cr="$5"; sex="$6"
  open_route dose_calc "$tag-00-open"
  F=$(fields | sed -n 1p)
  if [ -z "$F" ]; then
    echo "DOSE MISS: no search field on the dose screen ($tag)" >> "$OUT/misses.txt"
    return 1
  fi
  tap $F; sleep 2
  adb shell input text "$q"; sleep 2
  adb shell input keyevent 4; sleep 2          # the keyboard covers the list
  # Wait for real rows, not the loading skeleton: the skeleton draws while the query runs.
  i=0
  while [ "$i" -lt 20 ]; do
    if dump | grep -q 'text="' && dump | grep -qF "text=\"نتائج البحث\"" && ! dump | grep -q 'text="لا توجد نتائج"'; then
      N=$(dump | grep -c 'class="android.view.View"' || true)
      [ "${N:-0}" -gt 0 ] && break
    fi
    sleep 3; i=$((i+1))
  done
  shot "$tag-01-search"
  dump > "$OUT/$tag-01-search.xml"
  # The first row under the results heading: the topmost node whose text contains the query.
  R=$(first_card_below_results)
  if [ -z "$R" ]; then
    echo "DOSE MISS: no result row for $q ($tag)" >> "$OUT/misses.txt"
    return 1
  fi
  tap $R; sleep 8
  shot "$tag-02-picked"
  dump > "$OUT/$tag-02-picked.xml"

  A=$(field_near "السن"); [ -z "$A" ] && A=$(field_near "Age")
  W=$(field_near "الوزن"); [ -z "$W" ] && W=$(field_near "Weight")
  if [ -n "$A" ]; then clear_field "$A"; adb shell input text "$age"; sleep 1; fi
  if [ -n "$W" ]; then clear_field "$W"; adb shell input text "$wt"; sleep 1; fi
  adb shell input keyevent 4; sleep 2
  if [ -n "$cr" ]; then
    C=$(field_near "الكرياتينين"); [ -z "$C" ] && C=$(field_near "Creatinine")
    if [ -n "$C" ]; then clear_field "$C"; adb shell input text "$cr"; sleep 1; adb shell input keyevent 4; sleep 2; fi
    if [ -n "$sex" ]; then X=$(by_text "$sex"); [ -n "$X" ] && { tap $X; sleep 2; } fi
  fi
  shot "$tag-03-inputs"
  dump > "$OUT/$tag-03-inputs.xml"

  # The button can sit below the fold.
  G=$(by_text "اعرض الجرعات"); [ -n "$G" ] || G=$(by_text "Show doses")
  i=0
  while [ -z "$G" ] && [ "$i" -lt 5 ]; do
    adb shell input swipe 540 1300 540 700 250; sleep 2
    G=$(by_text "اعرض الجرعات"); [ -n "$G" ] || G=$(by_text "Show doses")
    i=$((i+1))
  done
  if [ -n "$G" ]; then
    tap $G; sleep 10
  else
    echo "DOSE MISS: no Show doses button ($tag)" >> "$OUT/misses.txt"
  fi
  shot "$tag-04-result"
  dump > "$OUT/$tag-04-result.xml"
  tr '>' '\n' < "$OUT/$tag-04-result.xml" | sed -n 's/.*text="\([^"]*\)".*/\1/p' | grep -v '^$' > "$OUT/$tag-04-result-texts.txt" 2>/dev/null || true
}

# The drug page itself: the hero, the company card and the ingredient card in one frame, which is
# the proof that the company card is back and sits above the active-ingredient card.
drug_page() {
  open_route "search/Panadol" drug-00-search
  R=$(first_card_below_results)
  if [ -z "$R" ]; then
    echo "DRUG MISS: no result row for the drug page capture" >> "$OUT/misses.txt"
    return 1
  fi
  tap $R; sleep 10
  shot drug-01-top
  dump > "$OUT/drug-01-top.xml"
  adb shell input swipe 540 1400 540 900 300; sleep 3
  shot drug-02-company
  dump > "$OUT/drug-02-company.xml"
  tr '>' '\n' < "$OUT/drug-02-company.xml" | sed -n 's/.*text="\([^"]*\)".*/\1/p' | grep -v '^$' > "$OUT/drug-02-company-texts.txt" 2>/dev/null || true
}

drug_page
dose_case adult "Panadol" 30 70 "" ""
dose_case augmentin "Augmentin" 4 18 "" ""
dose_case metoclopramide "Primperan" 60 80 "2.5" "أنثى"

ls -l "$OUT"
