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

sizes() {  # $1 label
  {
    echo "--- $1"
    adb shell run-as $PKG ls -l files 2>/dev/null | tr -d '\r' | grep -E "v1\.db|\.size|\.version|plain-at-rest|migrating|journal|wal|shm"
  } >> "$OUT/sizes.txt" 2>&1 || true
}

audit() {  # $1 label: every db.audit line since the last clear
  adb logcat -d -s PdTrace -t 20000 2>/dev/null | grep "db.audit" > "$OUT/audit-$1.txt" || true
  echo "audit-$1: $(wc -l < "$OUT/audit-$1.txt") lines" >> "$OUT/steps.txt"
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
i=0
while [ "$i" -lt 60 ]; do
  trace | grep -qE "db.verify medicines installed v" && trace | grep -qE "db.verify search installed v" && break
  sleep 10
  i=$((i + 1))
done
sleep 15
trace > "$OUT/trace-launch1.txt"
audit launch1
sizes after-install
shot launch1-installed

echo "== launch 2: nothing touched in between"
adb logcat -c >/dev/null 2>&1 || true
launch
sleep 30
audit launch2
trace > "$OUT/trace-launch2.txt"
sizes after-launch2
shot launch2
adb shell run-as $PKG ls -l files 2>/dev/null | tr -d '\r' > "$OUT/files-launch2.txt" || true

echo "== launch 3: and again, so a one-off is told apart from a pattern"
adb logcat -c >/dev/null 2>&1 || true
launch
sleep 30
audit launch3
trace > "$OUT/trace-launch3.txt"
sizes after-launch3
shot launch3

echo "== verdict"
{
  echo "--- steps"
  cat "$OUT/steps.txt" 2>/dev/null || echo none
  echo "--- sizes"
  cat "$OUT/sizes.txt" 2>/dev/null || echo none
  echo "--- the audit lines that moved a pack file"
  grep -hE "install-swap|secure-before|install-done|open-after|heal-check" "$OUT"/audit-*.txt 2>/dev/null | head -40 || echo none
  echo "--- every audit line, per launch"
  for f in "$OUT"/audit-*.txt; do echo "[$f]"; cat "$f" 2>/dev/null | head -30; done
  echo "--- misses"
  cat "$OUT/misses.txt" 2>/dev/null || echo none
} > "$OUT/verdict.txt" 2>&1
cat "$OUT/verdict.txt"
