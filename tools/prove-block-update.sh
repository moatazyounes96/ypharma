#!/bin/sh
# Prove, on the emulator, that the app assembles the pack from blocks it already holds instead of
# downloading it again.
#
# Why this shape (29 Dec 2026): the owner reports that every pack update re-downloads the whole file.
# The measurement on the published indexes says the blocks never matched between versions, and the
# fix cuts them by content. This run proves the other half on the device: that the phone keeps the
# blocks it has, fills its cache when a pack lands whole, and assembles the database out of that
# cache without fetching new blocks.
#
# Every tap is found by reading the screen, not by a fraction of the display. Five runs were lost to
# coordinates: a tap meant for the email box landed on a heading once the keyboard moved the form,
# `input text` went nowhere because the field was not focused yet, and a "Start" tap at 0.937H typed
# two letters into the email box instead (proof run 52598888755, 29 Dec 2026). uiautomator dump gives
# the real bounds of the field or button that is on the screen, so the walk follows the screen.
set -u
set -x

PKG=com.pharmadex.app
# Which pack this run measures. search by default (the run this harness was built for); images
# measures the photo pack, whose update is the one the owner is asking about (30 Dec 2026).
PART=${PART:-search}
OUT=proof-out
mkdir -p "$OUT"

adb wait-for-device
# The same phone profile the capture uses: his Redmi Note 9 Pro is about 393dp wide.
adb shell wm size 1080x1920 > "$OUT/display.txt" 2>&1 || true
adb shell wm density 440 >> "$OUT/display.txt" 2>&1 || true
sleep 3

adb install -r app/build/outputs/apk/debug/app-debug.apk > "$OUT/install.txt" 2>&1
grep -q Success "$OUT/install.txt" || { echo "install failed"; cat "$OUT/install.txt"; exit 1; }
# The app asks for the notification permission on a first launch, and that system dialog sits over
# the list the run has to photograph. Granted up front so it never appears (run 30 Dec, 15:39).
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS >/dev/null 2>&1 || true

# uiautomator writes the view tree; one node per line so shell can read it. It refuses to dump while
# the screen is animating, so it is retried.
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

# Centre of every node whose class is this one, in document order.
class_centers() { dump | grep -F "class=\"$1\"" | bounds_to_center; }
# Centre of every node whose text is exactly this, in document order.
text_centers() { dump | grep -F "text=\"$1\"" | bounds_to_center; }
# Centre of every node whose text contains this. Compose often draws a label and its size as separate
# nodes, so an exact match on "Product photos" is not guaranteed.
text_centers_sub() { dump | grep 'text="' | grep -F "$1" | bounds_to_center; }
# What the text fields hold right now, in document order. A password field reports its masked text,
# never the digits.
field_texts() { dump | grep -F 'class="android.widget.EditText"' | sed -n 's/.*text="\([^"]*\)".*/\1/p'; }

tap() { adb shell input tap "$1" "$2"; sleep 1; }

screen_size() { adb shell wm size | tr -d '\r' | grep -oE '[0-9]+x[0-9]+' | tail -1; }

launch() {
  adb shell am force-stop $PKG >/dev/null 2>&1 || true
  adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 || true
  sleep 8
}

trace() { adb logcat -d -s PdTrace -t 6000 2>/dev/null | grep -iE "medicines|search|images"; }

# The line that says this part is installed, whichever route it took.
# Only the line that says the part is INSTALLED counts. "hash ok" and "assembled from blocks" both
# fire before the unpack and the copy finish, so waiting on them moved the harness on while the
# images part was still installing (proof run 30 Dec, 13:41: "the images part was not installed on
# the second run" while its .part was still being written).
installed_re() { echo "db.verify $PART installed v|db.secure $PART installed encrypted|selfcheck.pack $PART v[0-9]+ installed=true"; }

# Wait until the screen offers a node with this text, then print its centre.
wait_text() {  # $1 text, $2 seconds, $3 which (head|tail)
  i=0
  while [ "$i" -lt "$2" ]; do
    c=$(text_centers "$1" | ${3:-head} -1)
    if [ -n "$c" ]; then echo "$c"; return 0; fi
    sleep 2
    i=$((i + 2))
  done
  return 1
}

# Sign in. Two things were wrong with the earlier walk and both are fixed here.
#   - The dump taken before the first tap describes a screen with the keyboard closed. Once the email
#     is typed the keyboard opens and the form moves up, so the password box is read from the screen
#     again rather than reused from that dump.
#   - A password field reports its masked text, never the digits. Checking that it equals "123456"
#     could never pass, so the run typed the password twice, tapped Sign In with a doubled password,
#     and reported a miss that was not there (proof run 52603520528, 29 Dec 2026).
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
    dump > "$OUT/signin-dump.txt"
    return 1
  fi
  tap $PASS; sleep 2
  adb shell input text "123456"; sleep 2
  HELD=$(field_texts | sed -n 2p)
  if [ ${#HELD} -lt 6 ]; then
    tap $PASS; sleep 2
    adb shell input text "123456"; sleep 2
    HELD=$(field_texts | sed -n 2p)
    [ ${#HELD} -ge 6 ] || echo "SIGN-IN MISS: password field stayed empty" >> "$OUT/misses.txt"
  fi

  adb shell input keyevent 4; sleep 2
  # "Sign In" is the tab and the button; the button is the lower of the two.
  BTN=$(text_centers "Sign In" | tail -1)
  [ -n "$BTN" ] || BTN=$(text_centers_sub "Sign In" | tail -1)
  if [ -z "$BTN" ]; then
    echo "SIGN-IN MISS: no Sign In button on screen" >> "$OUT/misses.txt"
    return 1
  fi
  tap $BTN; sleep 10
}

# The first-run page offers five parts and the search index is the required one. The optional ones are
# switched off so the number this run reports is the search index alone (main, 29 Dec 2026). A switch
# is found by the label of its row: the checkable node whose vertical centre is nearest that label.
switch_off_row() {  # $1 = row label
  LBL=$(text_centers "$1" | head -1)
  [ -n "$LBL" ] || LBL=$(text_centers_sub "$1" | head -1)
  [ -n "$LBL" ] || { echo "SETUP MISS: no row labelled $1" >> "$OUT/misses.txt"; return 1; }
  LY=$(echo "$LBL" | awk '{print $2}')
  CHOSEN=$(dump | grep -F 'checkable="true"' | bounds_to_center | awk -v ly="$LY" '{d = $2 - ly; if (d < 0) d = -d; if (best == "" || d < best) { best = d; line = $0 } } END { print line }')
  [ -n "$CHOSEN" ] || { echo "SETUP MISS: no switch beside $1" >> "$OUT/misses.txt"; return 1; }
  tap $CHOSEN; sleep 1
}

cache_state() {
  # The cache is one directory per part since the 1.0.226 fix (files/chunks/<part>/), so the count
  # that matters is this part's own blocks, not everything under files/chunks.
  echo "part $PART" > "$1"
  adb shell run-as $PKG ls files/chunks/$PART 2>/dev/null | tr -d '\r' | wc -l >> "$1" 2>&1 || true
  adb shell run-as $PKG du -sk files/chunks/$PART 2>/dev/null >> "$1" 2>&1 || true
  adb shell run-as $PKG ls files/chunks 2>/dev/null | tr -d '\r' >> "$1" 2>&1 || true
  adb shell run-as $PKG ls -l files 2>/dev/null >> "$1" 2>&1 || true
}

shot() { adb exec-out screencap -p > "$OUT/$1.png" 2>/dev/null || true; }

# The setup page is taller than the screen: its last row sits at y=1908 on a 1920 display and the
# Start button is below that, so a dump of the visible screen never contains it (proof run 52611280955,
# 29 Dec 2026 - the dump ended at "Total size" and the run reported no button). The page is scrolled
# until the button exists in the dump, and only then is it tapped.
find_start_button() {
  i=0
  while [ "$i" -lt 8 ]; do
    C=$(dump | grep 'text="' | grep -iF "start the download" | bounds_to_center | head -1)
    [ -n "$C" ] && { echo "$C"; return 0; }
    # A label that is short and says start or download, in case the wording is not the one I know.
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

# Every entry in this app is drawn as an icon, so a label is a content-desc and never a text node.
# Matching only text="..." found nothing at all on the first attempt (run 30 Dec, 14:56).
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
if not hits:
    print('MISS', pat.pattern); sys.exit(3)
hits.sort(key=lambda h: (-h[0], -h[1]))
_, _, x1, y1, x2, y2, label = hits[0]
x, y = (x1 + x2) // 2, (y1 + y2) // 2
subprocess.run(['adb', 'shell', 'input', 'tap', str(x), str(y)], check=False)
print('TAP', pat.pattern, x, y, label[:70])
PYTAP

# uiautomator's file is one XML document. Splitting it on '>' (which the greps below need) makes it
# unparseable, and the tap helper was reading that split copy: every tap failed with PARSE_FAIL, and
# the run reported "no entry on screen" while the entry was there (run 52776382143). So the raw
# document goes to /tmp/ui.xml for the helper, and the split copy is only ever grepped.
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

tap_re() {  # $1 regex over text, content-desc and resource-id; exact and clickable win
  dump_raw || return 1
  python3 /tmp/tap_re.py "$1"
}

# The offer is not on the home screen: the settings page carries the banner
# ("Data update available · <size> · <names> · installed: X · available: Y"), and the Updates page
# behind it carries the per-pack button ("Update"). That is the route the phone takes, and it is the
# only one: the bar this run looked for first does not exist on home (run 30 Dec, 14:56).
wait_offer() {  # $1 label for the dump name
  i=0
  while [ "$i" -lt 12 ]; do
    dump_raw >/dev/null 2>&1 || true
    if grep -qE 'text="[^"]*(تحديث بيانات متاح|Data update available)' /tmp/ui.xml 2>/dev/null; then
      return 0
    fi
    sleep 3
    i=$((i + 1))
  done
  echo "SETUP MISS: no update banner on the settings page, so no offer was built" >> "$OUT/misses.txt"
  cp /tmp/ui.xml "$OUT/${1:-offer}-no-banner.xml" 2>/dev/null || true
  return 1
}

open_updates_page() {
  # The banner I looked for lives on the Updates screen, not on Settings & Data (that page has
  # language, theme and the notification switches, no update card at all - run 30 Dec, 15:39). The
  # route the phone itself takes is the row the app wrote: tap it and it opens the Updates page,
  # because a data_update row routes to "updates" (MainActivity).
  tap_re 'nav-notifications|Notifications|التنبيهات|Alerts' >/dev/null 2>&1 || true
  sleep 8
  shot "$1-notifications"
  if tap_re 'تحديث بيانات جديد|New data update'; then
    sleep 8
  else
    echo "SETUP MISS: no data update row in the notifications list" >> "$OUT/misses.txt"
    cp /tmp/ui.xml "$OUT/$1-notifications-dump.xml" 2>/dev/null || true
    return 1
  fi
  grep -o 'text="[^"]*\(تحديث بيانات جديد\|New data update\)[^"]*"' /tmp/ui.xml | head -3 > "$OUT/$1-row.txt" 2>/dev/null || true
  shot "$1-updates-page"
  return 0
}

# The per-pack button on the Updates page. Only the pack with an update is labelled Update; the
# others are Current.
take_update() {  # $1 label for the dump name
  if ! tap_re 'تحديث|Update'; then
    echo "SETUP MISS: the Updates page has no Update button" >> "$OUT/misses.txt"
    dump > "$OUT/$1-updates-dump.xml" 2>/dev/null || true
    return 1
  fi
  sleep 5
  shot "$1-started"
  return 0
}

echo "== first run: $PART is downloaded whole and the cache fills from it"
adb logcat -c >/dev/null 2>&1 || true
launch
shot first-launch
signin
sleep 3
shot setup-before
if [ "$PART" = "images" ]; then
  # The photo pack is the part under test here, so it stays on and the other optional parts go off,
  # leaving the required search index plus the photos.
  switch_off_row "Interactions"
  switch_off_row "Dose rules"
else
  switch_off_row "Product photos"
  switch_off_row "Interactions"
  switch_off_row "Dose rules"
fi
shot setup-optional-off
start_download setup-started
shot setup-started
i=0
while [ "$i" -lt 60 ]; do
  trace | grep -qE "$(installed_re)" && break
  sleep 10
  i=$((i + 1))
done
trace | grep -qE "$(installed_re)" || echo "PACK MISS: the $PART part was not installed on the first run" >> "$OUT/misses.txt"
trace > "$OUT/trace-1-first-install.txt"
cache_state "$OUT/cache-1.txt"

echo "== repair: the cache is emptied, and the app has to fill it from the pack already on the phone"
# The seed after a whole-file install is one shot: cut short by the app closing, it used to stay short
# for the life of that install and every later update took the whole pack. This empties the cache on
# purpose - the state a killed seed leaves - and relaunches: the repair runs at launch, before the
# pack is encrypted, and cuts the blocks back out of the file the phone already holds. No network.
adb shell run-as $PKG rm -rf files/chunks/$PART >> "$OUT/repair.txt" 2>&1 || true
cache_state "$OUT/cache-repair-before.txt"
adb logcat -c >/dev/null 2>&1 || true
launch
sleep 25
trace > "$OUT/trace-repair.txt"
cache_state "$OUT/cache-repair-after.txt"
grep -E "cache repair|cache already covers|repair skipped|seeded [0-9]+ blocks" "$OUT/trace-repair.txt" > "$OUT/repair-verdict.txt" 2>/dev/null \
  || echo "REPAIR MISS: no repair line in the trace after the cache was emptied" >> "$OUT/misses.txt"

# The pre-download repair, on its own: the cache is emptied again, so the update below has to
# reconcile it from the installed pack itself before it decides what to fetch. This is the step the
# owner asked for - the one that makes the downloaded number honest - and the launch repair above
# would otherwise hide it.
adb shell run-as $PKG rm -rf files/chunks/$PART >> "$OUT/repair.txt" 2>&1 || true
cache_state "$OUT/cache-predownload-before.txt"
adb shell run-as $PKG ls -l "files/$PART" > "$OUT/pack-before-download.txt" 2>&1 || true

echo "== second run: the phone is put one version behind, so the published pack is an update"
# What his phone does is an UPDATE, not a first install: it holds the pack and a newer one is
# published. Removing the installed copy does not reproduce that - the app treats an absent part as
# "not installed", not as an update, and never offers it (proof run 30 Dec, 14:20: "the images part
# was not installed on the second run", and the app's own selfcheck said "images v0 installed=false").
# So the installed copy stays and only the version file on the phone is set one number back: the
# quiet check at start then sees the published version as newer, exactly as it would on his phone
# the day after a pack is published. The block cache from the first run is untouched - it is the
# thing under test.
HELD=$(adb shell run-as $PKG cat "files/$PART.version.txt" 2>/dev/null | tr -d '\r\n')
if [ -z "$HELD" ]; then
  echo "SETUP MISS: no stored $PART version on the phone, so no update could be offered" >> "$OUT/misses.txt"
  BEHIND=0
else
  BEHIND=$((HELD - 1))
  adb shell "run-as $PKG sh -c 'echo $BEHIND > files/$PART.version.txt'" >> "$OUT/removed.txt" 2>&1 || true
fi
# The quiet check runs once an hour, and the first launch already stamped it, so the stamp goes too -
# otherwise the second run would wait an hour for the offer it is here to take.
adb shell run-as $PKG rm -f shared_prefs/catalogue_auto_update.xml >> "$OUT/removed.txt" 2>&1 || true
echo "stored $PART version was $HELD, set to $(adb shell run-as $PKG cat files/$PART.version.txt 2>/dev/null | tr -d '\r\n')" >> "$OUT/removed.txt"
adb shell run-as $PKG ls -l files >> "$OUT/removed.txt" 2>&1 || true
cache_state "$OUT/cache-2-before.txt"
adb logcat -c >/dev/null 2>&1 || true
launch
sleep 12
shot second-before
# The offer is taken the way the phone takes it: settings -> the banner -> the Updates page -> the
# pack's own Update button. The setup page's "Start the download" does not exist on this launch.
open_updates_page second
take_update second
i=0
while [ "$i" -lt 60 ]; do
  trace | grep -qE "$(installed_re)" && break
  sleep 10
  i=$((i + 1))
done
trace | grep -qE "$(installed_re)" || echo "PACK MISS: the $PART part was not installed on the second run" >> "$OUT/misses.txt"
trace > "$OUT/trace-2-after-removal.txt"
cache_state "$OUT/cache-2-after.txt"

echo "== verdict"
{
  echo "--- first run (downloaded whole, cache fills)"
  cat "$OUT/trace-1-first-install.txt"
  echo "--- second run (installed copy removed, cache kept)"
  cat "$OUT/trace-2-after-removal.txt"
  echo "--- cache before the second run"
  cat "$OUT/cache-2-before.txt"
  echo "--- cache after the second run"
  cat "$OUT/cache-2-after.txt"
  echo "--- the repair after the cache was emptied"
  cat "$OUT/repair-verdict.txt" 2>/dev/null || echo none
  echo "--- cache before the repair"
  cat "$OUT/cache-repair-before.txt" 2>/dev/null || echo none
  echo "--- cache after the repair"
  cat "$OUT/cache-repair-after.txt" 2>/dev/null || echo none
  echo "--- cache before the update downloaded anything (emptied on purpose)"
  cat "$OUT/cache-predownload-before.txt" 2>/dev/null || echo none
  echo "--- the pack on disk when the update started (encrypted or plain)"
  cat "$OUT/pack-before-download.txt" 2>/dev/null || echo none
  echo "--- the block route on the second run"
  {
    grep -E "assembled from blocks|did not assemble|seed skipped|seed kept its own blocks|hash ok in .* bytes=" "$OUT/trace-2-after-removal.txt" 2>/dev/null || echo "none"
  }
  echo "--- the whole-file route on the first run, for comparison"
  {
    grep -E "assembled from blocks|hash ok in .* bytes=|seeded [0-9]+ blocks" "$OUT/trace-1-first-install.txt" 2>/dev/null || echo "none"
  }
  echo "--- misses"
  cat "$OUT/misses.txt" 2>/dev/null || echo none
} > "$OUT/verdict.txt" 2>&1
cat "$OUT/verdict.txt"
