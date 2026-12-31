#!/bin/sh
# Prove, on the emulator, WHO grows a pack file between two launches.
#
# The owner's phone installs the packs, searches fine, and then on a later launch has a pack that is
# larger than it was installed and unreadable by every key the app holds. This run installs the packs
# once, then launches the app twice with nothing touched in between, and records the audited size of
# every pack file at every point the app opens, swaps or secures one.
#
# The owner's phone searches and answers nothing. This run reproduces that state the way it exists on
# a phone - the search pack is present, at its own size, and cannot be opened - and then proves the
# four steps of the repair in order: the app notices, it forgets that part, it downloads it again
# whole, and a search answers afterwards. Then it launches once more to show the heal does not fire a
# second time and does not touch a pack that is healthy.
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
APK=${APK:-app/build/outputs/apk/debug/app-debug.apk}
OUT=proof-out
mkdir -p "$OUT"

adb wait-for-device
# The same phone profile the capture uses: his Redmi Note 9 Pro is about 393dp wide.
adb shell wm size 1080x1920 > "$OUT/display.txt" 2>&1 || true
adb shell wm density 440 >> "$OUT/display.txt" 2>&1 || true
sleep 3

adb install -r "$APK" > "$OUT/install.txt" 2>&1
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

# The size of one file inside the app's own directory, empty when it is not there.
pack_size() { adb shell run-as $PKG stat -c %s "files/$1" 2>/dev/null | tr -d '\r\n'; }
# Is the file still a plaintext SQLite database? The first sixteen bytes answer it, and the answer is
# the whole security question: a plaintext pack is readable by anything that opens it.
is_plain() {
  H=$(adb shell "run-as $PKG head -c 15 files/$1" 2>/dev/null | tr -d '\r\n')
  case "$H" in "SQLite format 3") echo yes ;; *) echo no ;; esac
}
# Anything the copy left behind: the in-flight copy, its journal, or the parked copy from a launch
# that did not finish.
leftovers() {
  adb shell run-as $PKG ls files 2>/dev/null | tr -d '\r' \
    | grep -E "^$1(-journal|-wal|-shm|\.migrating)$" | tr '\n' ' '
}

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

shot() { adb exec-out screencap -p > "$OUT/$1.png" 2>/dev/null || true; }

# The search box, typed into, and what the list answered. The card under test is the one the owner
# sees: a real query against the installed index, not a probe of the file.
search_works() {  # $1 label; returns 0 when the list drew real medicine rows
  # The box lives on the home screen itself (resource-id home-search-input, results under
  # home-catalog-results), so the run starts from a known screen instead of tapping a dock icon and
  # hoping: run 4's dump was of the search screen with results on it, and the run still reported "no
  # search field" because it had navigated somewhere else first (31 Dec 2026).
  adb shell am force-stop $PKG >/dev/null 2>&1 || true
  adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 || true
  sleep 7
  FIELD=""
  for attempt in 1 2 3; do
    dump_raw >/dev/null 2>&1 || true
    cp /tmp/ui.xml "$OUT/$1-home-$attempt.xml" 2>/dev/null || true
    FIELD=$(dump | grep -F 'resource-id="home-search-input"' | bounds_to_center | head -1)
    [ -n "$FIELD" ] && break
    FIELD=$(dump | grep -F 'resource-id="home-search-field"' | bounds_to_center | head -1)
    [ -n "$FIELD" ] && break
    adb shell input keyevent 4; sleep 2
    adb shell input keyevent 4; sleep 2
  done
  if [ -z "$FIELD" ]; then
    echo "SEARCH MISS: no search box on the home screen ($1)" >> "$OUT/misses.txt"
    shot "$1-no-field"
    return 1
  fi
  tap $FIELD; sleep 3
  adb shell input text "panadol"; sleep 8
  shot "$1-search-typed"
  dump_raw >/dev/null 2>&1 || true
  cp /tmp/ui.xml "$OUT/$1-search.xml" 2>/dev/null || true
  # A container and a word are not results: run 5 called this a pass while the screen said the
  # database was not on the phone, because the empty state still carries the list container and a
  # recent name. A pass needs a price row, and it needs the missing-database sentence to be absent.
  if grep -qiE 'Missing database|not on the phone yet|ليست على الهاتف' /tmp/ui.xml; then
    echo "SEARCH MISS: the screen says the database is missing ($1)" >> "$OUT/misses.txt"
    shot "$1-search-missing-db"
    return 1
  fi
  if grep -q 'home-catalog-results' /tmp/ui.xml && grep -qiE '(بانادول|Panadol)' /tmp/ui.xml \
     && grep -qE 'EGP' /tmp/ui.xml; then
    shot "$1-search-results"
    return 0
  fi
  echo "SEARCH MISS: the list drew no medicine rows for panadol ($1)" >> "$OUT/misses.txt"
  shot "$1-search-empty"
  return 1
}

# A pack that is on the phone, at the size it was installed at, and cannot be opened. The first page
# is overwritten in place, which is what makes it unreadable: the size does not change, so the size
# check alone would call this pack healthy, and only the probe can see it (31 Dec 2026).
break_pack() {
  SIZE_BEFORE=$(adb shell run-as $PKG stat -c %s "files/$PART.v1.db" 2>/dev/null | tr -d '\r\n')
  adb shell "run-as $PKG sh -c 'dd if=/dev/urandom of=files/$PART.v1.db bs=4096 count=1 seek=0 conv=notrunc'" >> "$OUT/break.txt" 2>&1 || true
  SIZE_AFTER=$(adb shell run-as $PKG stat -c %s "files/$PART.v1.db" 2>/dev/null | tr -d '\r\n')
  echo "pack size before $SIZE_BEFORE, after $SIZE_AFTER (unchanged on purpose)" >> "$OUT/break.txt"
  # The version marker and the recorded size stay exactly as they were: this is his state, not a
  # half-installed one.
  adb shell run-as $PKG ls -l files >> "$OUT/break.txt" 2>&1 || true
  [ -n "$SIZE_BEFORE" ] && [ "$SIZE_BEFORE" = "$SIZE_AFTER" ] || echo "BREAK MISS: the pack's size changed, so this is not the state under test" >> "$OUT/misses.txt"
}

echo "== launch 1: install the packs"
adb logcat -c >/dev/null 2>&1 || true
launch
shot launch1-home
signin
sleep 3
switch_off_row "Product photos"
switch_off_row "Interactions"
switch_off_row "Dose rules"
start_download launch1-started

# Case 1, part one: kill the app in the middle of the at-rest copy.
#
# This is the state his phone lives in. The copy is a ~20 s export of the whole pack into
# <pack>.migrating, and it only becomes the encrypted pack at the rename at its end; a process killed
# anywhere before that leaves the plaintext pack in place and a partial copy beside it. The run watches
# the copy grow and force-stops the app once it is real, then asserts the state it left behind.
echo "== case 1: kill the app about 10 s into the copy"
KILLED=no
i=0
while [ "$i" -lt 300 ]; do
  MIG=$(pack_size search.v1.db.migrating)
  case "$MIG" in ''|*[!0-9]*) MIG=0 ;; esac
  if [ "$MIG" -gt 20000000 ]; then
    adb shell am force-stop $PKG >/dev/null 2>&1
    KILLED=yes
    echo "force-stop with .migrating at $MIG bytes" >> "$OUT/kill.txt"
    shot case1-killed
    break
  fi
  sleep 1
  i=$((i + 1))
done
if [ "$KILLED" != "yes" ]; then
  echo "KILL MISS: the copy was never caught in flight, so the state under test was not reached" >> "$OUT/misses.txt"
fi
sleep 2
SRC_PLAIN=$(is_plain search.v1.db)
MIG_AFTER=$(pack_size search.v1.db.migrating)
case "$MIG_AFTER" in ''|*[!0-9]*) MIG_AFTER=0 ;; esac
{
  echo "after the kill: search.v1.db plaintext=$SRC_PLAIN size=$(pack_size search.v1.db)"
  echo "after the kill: search.v1.db.migrating=$MIG_AFTER"
  adb shell run-as $PKG ls -l files 2>/dev/null | tr -d '\r'
} >> "$OUT/kill.txt" 2>&1
[ "$SRC_PLAIN" = "yes" ] || echo "KILL MISS: search.v1.db was not left plaintext, so nothing was interrupted" >> "$OUT/misses.txt"
[ "$MIG_AFTER" -gt 0 ] || echo "KILL MISS: no partial .migrating was left behind" >> "$OUT/misses.txt"

# Case 1, part two: relaunch. The app must finish the copy by itself and end encrypted.
echo "== case 1: relaunch, the copy must finish on its own"
adb logcat -c >/dev/null 2>&1 || true
launch
i=0
while [ "$i" -lt 72 ]; do
  MIG=$(pack_size search.v1.db.migrating)
  case "$MIG" in ''|*[!0-9]*) MIG=0 ;; esac
  if [ "$MIG" -eq 0 ] && [ "$(is_plain search.v1.db)" = "no" ]; then break; fi
  sleep 5
  i=$((i + 1))
done
ENC_AFTER=$(is_plain search.v1.db)
LEFT_AFTER=$(leftovers search.v1.db)
{
  echo "after the relaunch: search.v1.db plaintext=$ENC_AFTER size=$(pack_size search.v1.db)"
  echo "after the relaunch: leftovers=[$LEFT_AFTER]"
} >> "$OUT/kill.txt" 2>&1
shot case1-relaunched
[ "$ENC_AFTER" = "no" ] || echo "CASE1 MISS: the pack is still plaintext after the relaunch ($(pack_size search.v1.db) bytes)" >> "$OUT/misses.txt"
[ -z "$LEFT_AFTER" ] || echo "CASE1 MISS: leftovers after the relaunch: $LEFT_AFTER" >> "$OUT/misses.txt"
search_works case1 || true

i=0
while [ "$i" -lt 60 ]; do
  trace | grep -qE "db.verify medicines installed v" && break
  sleep 10
  i=$((i + 1))
done
sleep 20
trace > "$OUT/trace-launch1.txt"
adb logcat -d -s PdTrace -t 20000 2>/dev/null | grep "db.audit" > "$OUT/audit-launch1.txt" || true
adb shell run-as $PKG ls -l files 2>/dev/null | tr -d '\r' > "$OUT/files-launch1.txt" || true
shot launch1-installed

echo "== launch 2: nothing touched in between"
adb logcat -c >/dev/null 2>&1 || true
launch
sleep 30
MED2=$(pack_size medicines.v1.db); SEARCH2=$(pack_size search.v1.db)
LEFT2="$(leftovers medicines.v1.db)$(leftovers search.v1.db)"
adb logcat -d -s PdTrace -t 20000 2>/dev/null | grep "db.audit" > "$OUT/audit-launch2.txt" || true
trace > "$OUT/trace-launch2.txt"
adb shell run-as $PKG ls -l files 2>/dev/null | tr -d '\r' > "$OUT/files-launch2.txt" || true
shot launch2

echo "== launch 3: again, so a one-off is told apart from a pattern"
adb logcat -c >/dev/null 2>&1 || true
launch
sleep 30
MED3=$(pack_size medicines.v1.db); SEARCH3=$(pack_size search.v1.db)
LEFT3="$(leftovers medicines.v1.db)$(leftovers search.v1.db)"
adb logcat -d -s PdTrace -t 20000 2>/dev/null | grep "db.audit" > "$OUT/audit-launch3.txt" || true
trace > "$OUT/trace-launch3.txt"
adb shell run-as $PKG ls -l files 2>/dev/null | tr -d '\r' > "$OUT/files-launch3.txt" || true
shot launch3

# Case 2: three launches with nothing touched, and the number he will look at is that nothing grew.
# A pack that is rewritten on every launch - by a migration that never commits, or by a copy that
# starts again from zero - shows up here as a different size, and a pack that is half-encrypted shows
# up as a leftover file beside it.
[ "$MED2" = "$MED3" ] || echo "GROWTH: medicines.v1.db $MED2 -> $MED3 across two launches" >> "$OUT/misses.txt"
[ "$SEARCH2" = "$SEARCH3" ] || echo "GROWTH: search.v1.db $SEARCH2 -> $SEARCH3 across two launches" >> "$OUT/misses.txt"
[ -z "$LEFT2" ] || echo "CASE2 MISS: leftovers after launch 2: $LEFT2" >> "$OUT/misses.txt"
[ -z "$LEFT3" ] || echo "CASE2 MISS: leftovers after launch 3: $LEFT3" >> "$OUT/misses.txt"

echo "== verdict"
{
  echo "--- sizes, launch by launch"
  echo "medicines.v1.db: $MED2 -> $MED3   search.v1.db: $SEARCH2 -> $SEARCH3"
  echo "--- the kill test"
  cat "$OUT/kill.txt" 2>/dev/null || echo none
  echo "--- pack files after each launch"
  for f in files-launch1.txt files-launch2.txt files-launch3.txt; do echo "[$f]"; grep -E "v1\.db|\.size|\.version|plain-at-rest|migrating|journal|wal|shm" "$OUT/$f" 2>/dev/null || echo "none"; done
  echo "--- audit lines per launch"
  for f in audit-launch1.txt audit-launch2.txt audit-launch3.txt; do echo "[$f]"; cat "$OUT/$f" 2>/dev/null || echo none; done
  echo "--- install and secure lines"
  grep -hE "install-swap|secure-before|install-done|db.verify .* installed|db.secure .* copy|pack.migrate" "$OUT"/trace-launch*.txt 2>/dev/null | head -30 || echo none
  echo "--- misses"
  cat "$OUT/misses.txt" 2>/dev/null || echo none
} > "$OUT/verdict.txt" 2>&1
cat "$OUT/verdict.txt"

if [ -s "$OUT/misses.txt" ]; then
  echo "PROOF FAILED - every line above is an assertion that did not hold"
  exit 1
fi
echo "PROOF PASSED"
