#!/bin/sh
# Prove, on the emulator, that the data-update row behaves the way he asked:
#   one row while an update is on offer  ->  no row once the update has landed.
#
# Why this shape (30 Dec 2026): the row is written by the app itself (CatalogueAutoUpdate ->
# LocalPushInbox, id push-data_update_<version>) and removed by clearLocalDataUpdates as soon as the
# phone's stored version of that pack is at or past the row's version. The unit tests cover the rule;
# this run shows the list itself, twice, on a running phone.
#
# The pack under test is the doses pack: it is the smallest live part (about 4 MB), so the update
# really finishes inside the run instead of leaving the second frame half way through a 200 MB file.
# It is installed in the first-run flow (the other optional parts are switched off), its version file
# on the phone is then set back to an older number, and the app is relaunched: the quiet check at
# start finds the published version newer, offers it, and writes the row.
#
# Every tap is found by reading the screen (uiautomator dump), never by a fraction of the display.
set -u
set -x

PKG=com.pharmadex.app
# The search index is the part under test: it is the required one, so it is on the phone after the
# first run whatever the optional switches did. The first attempt used the dose pack and it was never
# installed at all ("doses " with no version), so there was no update to offer (run 52770160914).
# 31.6 MB still finishes inside the run.
PART=search
OUT=proof-out-notif
mkdir -p "$OUT"

adb wait-for-device
# The phone profile the other captures use: his Redmi Note 9 Pro is about 393dp wide.
adb shell wm size 1080x1920 > "$OUT/display.txt" 2>&1 || true
adb shell wm density 440 >> "$OUT/display.txt" 2>&1 || true
sleep 3

adb install -r app/build/outputs/apk/debug/app-debug.apk > "$OUT/install.txt" 2>&1
grep -q Success "$OUT/install.txt" || { echo "install failed"; cat "$OUT/install.txt"; exit 1; }
# The app asks for the notification permission on a first launch, and that system dialog covered the
# screen the second frame was meant to photograph (run 52780332315). Granted up front.
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS >/dev/null 2>&1 || true

# The view tree, one node per line so shell can read it. uiautomator refuses to dump mid-animation.
dump() {
  n=0
  while [ "$n" -lt 4 ]; do
    if adb shell uiautomator dump /sdcard/ui.xml 2>&1 | grep -q "dumped to"; then
      adb shell cat /sdcard/ui.xml 2>/dev/null | tr '>' '\n'
      return 0
    fi
    sleep 2
    n=$((n + 1))
  done
  return 1
}

bounds_to_center() {
  sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' \
    | awk '{print int(($1 + $3) / 2) " " int(($2 + $4) / 2)}'
}

class_centers() { dump | grep -F "class=\"$1\"" | bounds_to_center; }
text_centers() { dump | grep -F "text=\"$1\"" | bounds_to_center; }
text_centers_sub() { dump | grep 'text="' | grep -F "$1" | bounds_to_center; }
field_texts() { dump | grep -F 'class="android.widget.EditText"' | sed -n 's/.*text="\([^"]*\)".*/\1/p'; }

tap() { adb shell input tap "$1" "$2"; sleep 1; }
shot() { adb exec-out screencap -p > "$OUT/$1.png" 2>/dev/null || true; }

launch() {
  adb shell am force-stop $PKG >/dev/null 2>&1 || true
  adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 || true
  sleep 8
}

trace() { adb logcat -d -s PdTrace -t 8000 2>/dev/null; }

# What the phone holds for one part: the version file first, exactly as DeviceDb.storedVersion reads it.
stored_version() { adb shell run-as $PKG cat "files/$1.version.txt" 2>/dev/null | tr -d '\r\n'; }

# The app's own inbox, verbatim, and the data-update ids in it.
inbox() { adb shell run-as $PKG cat shared_prefs/pd_local_push_inbox.xml 2>/dev/null; }
inbox_rows() { inbox | grep -o 'push-data_update_[0-9]*' | sort -u; }

# Sign in, so the inbox and the updates page are the signed-in ones he uses.
signin() {
  EMAIL=$(class_centers android.widget.EditText | sed -n 1p)
  if [ -z "$EMAIL" ]; then
    echo "SIGN-IN MISS: no email field on screen" >> "$OUT/misses.txt"
    dump > "$OUT/signin-dump.txt"
    return 1
  fi
  tap $EMAIL; sleep 3
  adb shell input text "test@pharmadex.app"; sleep 2
  if ! dump | grep -qF 'text="test@pharmadex.app"'; then
    tap $EMAIL; sleep 2
    adb shell input text "test@pharmadex.app"; sleep 2
    dump | grep -qF 'text="test@pharmadex.app"' || echo "SIGN-IN MISS: email field did not take the address" >> "$OUT/misses.txt"
  fi
  PASS=$(class_centers android.widget.EditText | sed -n 2p)
  if [ -z "$PASS" ]; then
    echo "SIGN-IN MISS: no password field on screen" >> "$OUT/misses.txt"
    return 1
  fi
  tap $PASS; sleep 2
  adb shell input text "123456"; sleep 2
  HELD=$(field_texts | sed -n 2p)
  if [ ${#HELD} -lt 6 ]; then
    tap $PASS; sleep 2
    adb shell input text "123456"; sleep 2
  fi
  adb shell input keyevent 4; sleep 2
  BTN=$(text_centers "Sign In" | tail -1)
  [ -n "$BTN" ] || BTN=$(text_centers_sub "Sign In" | tail -1)
  if [ -z "$BTN" ]; then
    echo "SIGN-IN MISS: no Sign In button on screen" >> "$OUT/misses.txt"
    return 1
  fi
  tap $BTN; sleep 10
}

# A switch is found by the label of its row: the checkable node whose vertical centre is nearest it.
switch_off_row() {
  LBL=$(text_centers "$1" | head -1)
  [ -n "$LBL" ] || LBL=$(text_centers_sub "$1" | head -1)
  [ -n "$LBL" ] || { echo "SETUP MISS: no row labelled $1" >> "$OUT/misses.txt"; return 1; }
  LY=$(echo "$LBL" | awk '{print $2}')
  CHOSEN=$(dump | grep -F 'checkable="true"' | bounds_to_center | awk -v ly="$LY" '{d = $2 - ly; if (d < 0) d = -d; if (best == "" || d < best) { best = d; line = $0 } } END { print line }')
  [ -n "$CHOSEN" ] || { echo "SETUP MISS: no switch beside $1" >> "$OUT/misses.txt"; return 1; }
  tap $CHOSEN; sleep 1
}

# The setup page is taller than the screen, so the button is found by scrolling until it exists.
find_start_button() {
  i=0
  while [ "$i" -lt 8 ]; do
    C=$(dump | grep 'text="' | grep -iF "start the download" | bounds_to_center | head -1)
    [ -n "$C" ] && { echo "$C"; return 0; }
    C=$(dump | grep 'text="' | grep -iE 'text="[^"]{0,30}(start|download)[^"]{0,30}"' | bounds_to_center | head -1)
    [ -n "$C" ] && { echo "$C"; return 0; }
    adb shell input swipe 540 1700 540 800 250; sleep 2
    i=$((i + 1))
  done
  return 1
}

start_download() {
  BTN=$(find_start_button)
  if [ -z "$BTN" ]; then
    echo "SETUP MISS: no Start the download button on screen, after scrolling" >> "$OUT/misses.txt"
    dump > "$OUT/$1-dump.txt"
    return 1
  fi
  tap $BTN; sleep 3
}

# Only the line that says a part is INSTALLED counts; "hash ok" and "assembled from blocks" both fire
# before the copy is in place.
wait_installed() {  # $1 part, $2 seconds
  i=0
  while [ "$i" -lt "$2" ]; do
    trace | grep -qE "db.verify $1 installed v|db.secure $1 installed encrypted|selfcheck.pack $1 v[0-9]+ installed=true" && return 0
    sleep 10
    i=$((i + 10))
  done
  return 1
}

# Opens the notifications screen. The bottom bar draws its entries as icons, so the label is a
# content-desc ("Notifications", "التنبيهات"), never a text node - matching only text="..." found
# nothing and cost the first attempt both frames (run 52770160914). The quick tool row carries the
# same label when the bar is scrolled away.
cat > /tmp/tap_re.py <<'PYTAP'
import re, sys, subprocess, xml.etree.ElementTree as ET
pat = re.compile(sys.argv[1], re.I)
try:
    tree = ET.parse('/tmp/ui.xml')
except Exception as e:
    print('PARSE_FAIL', e); sys.exit(4)
hits = []
for n in tree.iter('node'):
    fields = [n.get('text') or '', n.get('content-desc') or '', n.get('resource-id') or '']
    if not pat.search(' '.join(fields)):
        continue
    m = re.findall(r'-?\d+', n.get('bounds') or '')
    if len(m) < 4:
        continue
    exact = 1 if any(f.strip().lower() == pat.pattern.lower() for f in fields) else 0
    clickable = 1 if (n.get('clickable') or '').lower() == 'true' else 0
    hits.append((exact, clickable, int(m[0]), int(m[1]), int(m[2]), int(m[3]), ' '.join(fields).strip()))
if len(sys.argv) > 2 and sys.argv[2] == 'exact':
    hits = [h for h in hits if h[0] == 1]
if not hits:
    print('MISS', pat.pattern); sys.exit(3)
hits.sort(key=lambda h: (-h[0], -h[1]))
_, _, x1, y1, x2, y2, label = hits[0]
x, y = (x1 + x2) // 2, (y1 + y2) // 2
subprocess.run(['adb', 'shell', 'input', 'tap', str(x), str(y)], check=False)
print('TAP', pat.pattern, x, y, label[:70])
PYTAP

# uiautomator's file is one XML document. Splitting it on '>' (which the greps below need) makes it
# unparseable, and the tap helper was reading that split copy: every tap failed with PARSE_FAIL, so
# the run reported "no entry on screen" while the entry was there (run 52776382143).
dump_raw() {
  n=0
  while [ "$n" -lt 4 ]; do
    if adb shell uiautomator dump /sdcard/ui.xml 2>&1 | grep -q "dumped to"; then
      adb shell cat /sdcard/ui.xml > /tmp/ui.xml 2>/dev/null && return 0
    fi
    sleep 2
    n=$((n + 1))
  done
  return 1
}

tap_re() {  # $1 regex over text, content-desc and resource-id
  dump_raw || return 1
  python3 /tmp/tap_re.py "$1"
}

open_notifications() {
  if tap_re 'nav-notifications|Notifications|التنبيهات|Alerts'; then sleep 10; return 0; fi
  # The bar can be scrolled off; the quick tool row carries the same entry.
  adb shell input swipe 540 900 540 1600 250; sleep 2
  if tap_re 'nav-notifications|Notifications|التنبيهات|Alerts'; then sleep 10; return 0; fi
  echo "NOTIF MISS: no notifications entry on screen ($1)" >> "$OUT/misses.txt"
  dump > "$OUT/$1-home-dump.txt"
  return 1
}

echo "== first run: sign in, install the core parts, keep the dose rules on"
adb logcat -c >/dev/null 2>&1 || true
launch
shot 01-first-launch
signin
sleep 3
shot 02-setup-before
switch_off_row "Product photos"
switch_off_row "Interactions"
shot 03-setup-optional-off
start_download setup-started
shot 04-setup-started
wait_installed search 900 || echo "PACK MISS: the search index was not installed on the first run" >> "$OUT/misses.txt"
wait_installed "$PART" 900 || echo "PACK MISS: the $PART pack was not installed on the first run" >> "$OUT/misses.txt"
shot 05-first-run-done
{
  echo "search $(stored_version search)"
  echo "$PART $(stored_version $PART)"
  echo "--- the published version file"
  curl -s -A pd-proof "https://cdn.pharmadex.workers.dev/$PART.version.txt" | head -20
} > "$OUT/versions-first-run.txt" 2>&1

LIVE=$(curl -s -A pd-proof "https://cdn.pharmadex.workers.dev/$PART.version.txt" | tr -d '\r' | sed -n 's/.*"version": *\([0-9]*\).*/\1/p' | head -1)
echo "live $PART version: $LIVE" | tee "$OUT/live-version.txt"

echo "== put the phone one version behind, so the app offers the update"
HELD=$(stored_version "$PART")
if [ -z "$HELD" ]; then
  echo "SETUP MISS: the phone holds no $PART version, so no update can be offered" >> "$OUT/misses.txt"
else
  adb shell "run-as $PKG sh -c 'echo $((HELD - 1)) > files/$PART.version.txt'" >> "$OUT/setback.txt" 2>&1 || true
fi
adb shell run-as $PKG rm -f shared_prefs/catalogue_auto_update.xml >> "$OUT/setback.txt" 2>&1 || true
echo "after setback: $(stored_version $PART)" >> "$OUT/setback.txt"
cat "$OUT/setback.txt"

adb logcat -c >/dev/null 2>&1 || true
launch
sleep 12
shot 06-home-offer

echo "== frame 1: the row is in the list, and it carries the version it names"
open_notifications row
sleep 4
shot 10-notifications-row
dump > "$OUT/10-notifications-row.xml"
grep -o 'text="[^"]*"' "$OUT/10-notifications-row.xml" 2>/dev/null | sed 's/text="//;s/"$//' | grep -v '^$' > "$OUT/10-notifications-row-texts.txt" || true
inbox > "$OUT/inbox-before.xml" 2>/dev/null || true
inbox_rows > "$OUT/inbox-before-rows.txt" 2>/dev/null || true
trace | grep -iE 'data_update|notif|offer' > "$OUT/trace-before.txt" 2>/dev/null || true
adb shell input keyevent 4; sleep 3

echo "== take the offer: tap the row itself, which opens the Updates page, then the pack's Update"
# There is no download bar on home, and the update card is not on Settings & Data either (that page
# holds language, theme and the notification switches - run 30 Dec, 15:39). The phone's own route is
# the row the app wrote: a data_update row routes to the Updates page (MainActivity), and the pack's
# row there carries the Update button.
adb shell input keyevent 4; sleep 3
tap_re 'nav-notifications|Notifications|التنبيهات|Alerts' >/dev/null 2>&1 || true
sleep 8
shot 11-notifications-again
if tap_re 'تحديث بيانات جديد|New data update'; then
  sleep 8
else
  echo "OFFER MISS: the data update row could not be tapped to open the Updates page" >> "$OUT/misses.txt"
  cp /tmp/ui.xml "$OUT/11-notifications-dump.xml" 2>/dev/null || true
fi
grep -o 'text="[^"]*\(تحديث بيانات جديد\|New data update\)[^"]*"' /tmp/ui.xml | head -3 > "$OUT/11-row.txt" 2>/dev/null || true
shot 12-updates-page
# The log is cleared here, not only at the first run: the first run already printed "search installed
# v2026122825", and the wait below matched that line and moved on before this update had begun
# (run 52787257632 - the row was still in the list because nothing had been downloaded).
adb logcat -c >/dev/null 2>&1 || true
if tap_re 'Update all now|حدّث الكل الآن|تحديث الكل'; then
  echo "tapped the all-packs update" >> "$OUT/download.txt"
elif tap_re_x 'تحديث|Update'; then
  echo "tapped the pack's own Update" >> "$OUT/download.txt"
else
  echo "OFFER MISS: the Updates page has no update button for the pack" >> "$OUT/misses.txt"
  cp /tmp/ui.xml "$OUT/12-updates-dump.xml" 2>/dev/null || true
fi
sleep 6
# A confirmation sheet can stand in front of the transfer; it is taken only when nothing moved.
if ! trace | grep -qE 'db\.(verify|fetch|secure) search'; then
  if tap_re_x 'Download|تحميل|تنزيل|Continue|متابعة'; then
    echo "took the confirmation sheet" >> "$OUT/download.txt"
    sleep 3
  fi
fi
shot 12-download-started
if wait_installed "$PART" 900; then
  echo "installed $PART at $(stored_version $PART)"
else
  echo "PACK MISS: the $PART pack was not installed after taking the offer" >> "$OUT/misses.txt"
fi
trace > "$OUT/trace-after-update.txt" 2>/dev/null || true

echo "== frame 2: the row is gone"
sleep 5
# The Updates page has no bottom bar, so the list is reached by backing out first.
adb shell input keyevent 4; sleep 3
adb shell input keyevent 4; sleep 3
open_notifications cleared || { sleep 6; open_notifications cleared; }
sleep 4
shot 20-notifications-cleared
dump > "$OUT/20-notifications-cleared.xml"
grep -o 'text="[^"]*"' "$OUT/20-notifications-cleared.xml" 2>/dev/null | sed 's/text="//;s/"$//' | grep -v '^$' > "$OUT/20-notifications-cleared-texts.txt" || true
inbox > "$OUT/inbox-after.xml" 2>/dev/null || true
inbox_rows > "$OUT/inbox-after-rows.txt" 2>/dev/null || true

echo "== verdict"
{
  echo "--- versions on the phone after the first run"
  cat "$OUT/versions-first-run.txt"
  echo "--- the version the row carried (ids in the app's inbox, frame 1)"
  cat "$OUT/inbox-before-rows.txt" 2>/dev/null || echo none
  echo "--- the ids in the app's inbox, frame 2"
  cat "$OUT/inbox-after-rows.txt" 2>/dev/null || echo none
  echo "--- what the notifications screen showed, frame 1"
  head -40 "$OUT/10-notifications-row-texts.txt" 2>/dev/null || echo none
  echo "--- what the notifications screen showed, frame 2"
  head -40 "$OUT/20-notifications-cleared-texts.txt" 2>/dev/null || echo none
  echo "--- misses"
  cat "$OUT/misses.txt" 2>/dev/null || echo none
} > "$OUT/verdict.txt" 2>&1
cat "$OUT/verdict.txt"
