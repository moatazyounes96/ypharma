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
OUT=proof-out
mkdir -p "$OUT"

adb wait-for-device
# The same phone profile the capture uses: his Redmi Note 9 Pro is about 393dp wide.
adb shell wm size 1080x1920 > "$OUT/display.txt" 2>&1 || true
adb shell wm density 440 >> "$OUT/display.txt" 2>&1 || true
sleep 3

adb install -r app/build/outputs/apk/debug/app-debug.apk > "$OUT/install.txt" 2>&1
grep -q Success "$OUT/install.txt" || { echo "install failed"; cat "$OUT/install.txt"; exit 1; }

# Nothing is seeded, and that is the finding of run 52658068987: a seeded plaintext pack installs, but
# it installs WITHOUT cutting the file into blocks - files/chunks never appears - so the cache stays
# empty and the second run has nothing to reuse. The block cache is filled by the download path, which
# is the path the app takes on a fresh install with network. So the walk lets the app fetch the packs
# itself, and the run that did that (52636373092) is the one that ended with 24 blocks and 138,552 KB
# in files/chunks.
adb shell run-as $PKG ls -l files > "$OUT/seeded.txt" 2>&1 || true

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

trace() { adb logcat -d -s PdTrace -t 6000 2>/dev/null | grep -iE "medicines|search"; }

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
  adb shell run-as $PKG ls files/chunks 2>/dev/null | tr -d '\r' | wc -l > "$1" 2>&1 || true
  adb shell run-as $PKG du -sk files/chunks 2>/dev/null >> "$1" 2>&1 || true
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

# A run is not finished when the part it cares about installs: the optional photo part keeps
# downloading afterwards, and a second run started then measures the tail of the first one's
# download instead of its own (proof run 52674526393: images.v1.db.part grew by 533,688 bytes
# between the two cache snapshots). This waits until no .part file is left, so "before the second
# run" means a quiet phone.
wait_parts_settle() {
  i=0
  while [ "$i" -lt 60 ]; do
    P=$(adb shell run-as $PKG ls files 2>/dev/null | tr -d '\r' | grep -c '\.part$' || true)
    [ "${P:-0}" = "0" ] && return 0
    sleep 10
    i=$((i + 1))
  done
  echo "SETUP NOTE: a part file was still downloading after 10 minutes" >> "$OUT/misses.txt"
  return 0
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

# The workflow seeds the sealed pack into the app's files before this runs, so the app installs it on
# launch and, doing that, cuts it into the index's blocks and keeps them in files/chunks. That install
# is the cache-filling run: the trace from run 52636373092 shows it plainly -
#   db.verify search proved, installing
#   db.verify search seeded 24 blocks from the whole file
#   db.secure search installed encrypted 142655488B
# - and the cache held 24 entries and 138,552 KB afterwards. There is no download button to press and
# no optional part to switch off, which is why the earlier runs kept reporting "no Start the download
# button": the app already had a pack.

echo "== first run: the seeded pack installs and fills the block cache"
adb logcat -c >/dev/null 2>&1 || true
launch
sleep 10
shot first-launch
# The download only starts from the button on the app's own setup page, which sits below the fold.
# Nothing seeded and no tap means no download at all (run 52662286820: files/ empty, no chunks), and a
# seeded pack installs without ever filling the cache (run 52658068987). So the walk signs in, scrolls
# to the button, taps it, and only then waits for the install.
signin
sleep 3
shot setup-before
start_download setup-started
shot setup-started
i=0
while [ "$i" -lt 60 ]; do
  trace | grep -qE "db.secure search installed" && break
  sleep 10
  i=$((i + 1))
done
trace | grep -qE "db.secure search installed" || echo "PACK MISS: the search part did not install on the first run" >> "$OUT/misses.txt"
trace > "$OUT/trace-1-first-install.txt"
# The first run is only over when nothing is still downloading.
wait_parts_settle
cache_state "$OUT/cache-1.txt"

echo "== second run: the installed copy is removed, the block cache is kept"
# The installed copy is files/search.v1.db with its meta and version sidecars; the block cache is
# files/chunks. The earlier runs removed search.v1.db.part and search.v1.db.plain, which do not exist,
# so the app still had its installed copy and the second run measured nothing.
adb shell run-as $PKG ls -l files > "$OUT/files-before-remove.txt" 2>&1 || true
adb shell run-as $PKG rm -f files/search.v1.db files/search.meta files/search.version.txt > "$OUT/removed.txt" 2>&1 || true
adb shell run-as $PKG ls -l files >> "$OUT/removed.txt" 2>&1 || true
cache_state "$OUT/cache-2-before.txt"
adb logcat -c >/dev/null 2>&1 || true
launch
sleep 8
shot second-before
# The relaunched app opens on the same setup page, and nothing starts a download but that button
# (proof run 52674526393 waited ten minutes with "Start the download" on screen, untouched, and
# recorded a miss that was the harness's, not the app's). Press it, then wait.
if BTN2=$(find_start_button); then
  tap $BTN2
  echo "second run: pressed Start the download" >> "$OUT/pressed.txt"
  sleep 3
  shot second-started
else
  echo "second run: no Start the download button - the app may already be fetching" >> "$OUT/pressed.txt"
  dump > "$OUT/second-started-dump.txt"
fi
i=0
while [ "$i" -lt 60 ]; do
  trace | grep -qE "db.secure search installed" && break
  sleep 10
  i=$((i + 1))
done
trace | grep -qE "db.secure search installed" || echo "PACK MISS: the search part did not install on the second run" >> "$OUT/misses.txt"
trace > "$OUT/trace-2-after-removal.txt"
cache_state "$OUT/cache-2-after.txt"

# Which of the three things actually happened on the second run. The whole-file path leaves a
# trace of its own ("seeded N blocks from the whole file"); an install with no such line is the
# block path; no install at all is the third outcome.
if grep -qE "search seeded [0-9]+ blocks from the whole file" "$OUT/trace-2-after-removal.txt" 2>/dev/null; then
  OUTCOME="fell back to the whole file"
elif grep -qE "db.secure search installed" "$OUT/trace-2-after-removal.txt" 2>/dev/null; then
  OUTCOME="assembled the search index from the cached blocks"
else
  OUTCOME="the search part did not install on the second run"
fi
echo "second run outcome: $OUTCOME"

echo "== verdict"
{
  echo "--- second run outcome"
  echo "$OUTCOME"
  echo "--- was the Start button pressed on the second run"
  cat "$OUT/pressed.txt" 2>/dev/null || echo "no record"

  echo "--- first run: seeded pack installed, cache filled"
  cat "$OUT/trace-1-first-install.txt"
  echo "--- second run: installed copy removed, cache kept"
  cat "$OUT/trace-2-after-removal.txt"
  echo "--- cache before the second run"
  cat "$OUT/cache-2-before.txt"
  echo "--- cache after the second run"
  cat "$OUT/cache-2-after.txt"
  echo "--- misses"
  cat "$OUT/misses.txt" 2>/dev/null || echo none
} > "$OUT/verdict.txt" 2>&1
cat "$OUT/verdict.txt"
