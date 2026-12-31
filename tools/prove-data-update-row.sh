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
PART=doses
OUT=proof-out-notif
mkdir -p "$OUT"

adb wait-for-device
# The phone profile the other captures use: his Redmi Note 9 Pro is about 393dp wide.
adb shell wm size 1080x1920 > "$OUT/display.txt" 2>&1 || true
adb shell wm density 440 >> "$OUT/display.txt" 2>&1 || true
sleep 3

adb install -r app/build/outputs/apk/debug/app-debug.apk > "$OUT/install.txt" 2>&1
grep -q Success "$OUT/install.txt" || { echo "install failed"; cat "$OUT/install.txt"; exit 1; }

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

# Opens the notifications screen from home: the sixth quick tool is التنبيهات / Alerts, and the
# bottom bar carries the same label.
open_notifications() {
  C=$(dump | grep 'text="' | grep -E 'text="(التنبيهات|Alerts)"' | bounds_to_center | head -1)
  if [ -z "$C" ]; then
    echo "NOTIF MISS: no notifications entry on screen ($1)" >> "$OUT/misses.txt"
    dump > "$OUT/$1-home-dump.txt"
    return 1
  fi
  tap $C; sleep 10
  return 0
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
adb shell "run-as $PKG sh -c 'echo 2026122001 > files/$PART.version.txt'" >> "$OUT/setback.txt" 2>&1 || true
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

echo "== take the offer: the row itself is the way in, then whatever download action it puts up"
ROW=$(dump | grep 'text="' | grep -E 'text="(New data update|تحديث بيانات جديد)"' | bounds_to_center | head -1)
if [ -z "$ROW" ]; then
  # The row may be the only line without its own button; take the first "data update" line on screen.
  ROW=$(dump | grep 'text="' | grep -iE 'data update|تحديث بيانات' | bounds_to_center | head -1)
fi
if [ -z "$ROW" ]; then
  echo "OFFER MISS: no data update row on the notifications screen" >> "$OUT/misses.txt"
  dump > "$OUT/11-row-missing-dump.txt"
else
  echo "tapping the row at $ROW" >> "$OUT/download.txt"
  tap $ROW; sleep 6
  shot 11-row-tapped
  dump > "$OUT/11-row-tapped.xml"
  # Whatever the row opens, take the first action that starts a transfer.
  C2=$(dump | grep 'text="' | grep -iE 'text="(تحميل|تنزيل|تحديث|Download|Update|Start)"' | bounds_to_center | tail -1)
  if [ -n "$C2" ]; then echo "second tap at $C2" >> "$OUT/download.txt"; tap $C2; sleep 4; fi
  shot 11b-after-row-tap
  dump > "$OUT/11b-after-row-tap.xml"
fi
# Fall back to the home bar, which is where the offer also lives when the row opens the app only.
adb shell input keyevent 4; sleep 2
adb shell input keyevent 4; sleep 3
shot 11-home-bar
DL=$(dump | grep 'text="' | grep -E 'text="(تنزيل|Download)"' | bounds_to_center | tail -1)
if [ -z "$DL" ]; then
  adb shell input swipe 540 1500 540 900 250; sleep 2
  DL=$(dump | grep 'text="' | grep -E 'text="(تنزيل|Download)"' | bounds_to_center | tail -1)
fi
if [ -z "$DL" ]; then
  echo "OFFER MISS: no download button on the bar either" >> "$OUT/misses.txt"
  dump > "$OUT/11-home-bar-dump.txt"
else
  echo "tapping the bar at $DL" >> "$OUT/download.txt"
  tap $DL; sleep 5
  C3=$(dump | grep 'text="' | grep -iE 'text="(تحميل|تنزيل|Download)"' | bounds_to_center | tail -1)
  if [ -n "$C3" ]; then echo "bar confirm at $C3" >> "$OUT/download.txt"; tap $C3; sleep 3; fi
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
open_notifications cleared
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
