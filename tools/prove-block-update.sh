#!/bin/sh
# Prove, on the emulator, that the app assembles the pack from blocks it already holds instead of
# downloading it again.
#
# Why this shape (29 Dec 2026): the owner reports that every pack update re-downloads the whole file.
# The measurement on the published indexes says the blocks never matched between versions, and the
# fix cuts them by content. This run proves the other half on the device: that the phone keeps the
# blocks it has, fills its cache when a pack lands whole, and assembles a 227 MB database out of that
# cache without fetching new blocks. It is not a whole-version update - that needs two published
# versions - but it is the mechanism the update depends on, measured rather than assumed.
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

# No seed this time. The first run must download the pack the way a fresh install does, because that
# is the run that fills the block cache: seed() cuts the whole file at the index's own block lengths
# and keeps the blocks. The last attempt seeded the database into files/ instead, and the app found it
# already installed (selfcheck.pack installed=true), so nothing was ever downloaded, no cache was
# ever written, and the run proved nothing (proof run 52572090731, 29 Dec 2026).

# No sign-in: the app prepares and installs the pack on launch, before the form. That is also why the
# capture walk now waits for preparation before it types anything.

# The sign-in form, by position on the display that is actually there: the override size, not the
# physical one. The app does not download the pack before it is signed in - a run without this showed
# selfcheck.pack installed=false, bytes=0, problem=not installed, and nothing downloaded at all.
screen_size() { adb shell wm size | tr -d '\r' | grep -oE '[0-9]+x[0-9]+' | tail -1; }

signin() {
  SIZE=$(screen_size); W=${SIZE%x*}; H=${SIZE#*x}
  MID=$((W / 2))
  adb shell input tap "$MID" "$((H * 547 / 1000))"; sleep 2
  adb shell input text "test@pharmadex.app"; sleep 2
  adb shell input tap "$MID" "$((H * 677 / 1000))"; sleep 2
  adb shell input text "123456"; sleep 2
  adb shell input keyevent 4; sleep 2
  adb shell input tap "$MID" "$((H * 844 / 1000))"; sleep 12
}

launch() {
  adb shell am force-stop $PKG >/dev/null 2>&1 || true
  adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 || true
  sleep 8
}

trace() { adb logcat -d -s PdTrace -t 6000 2>/dev/null | grep -iE "medicines|search"; }

wait_pack() {
  i=0
  while [ "$i" -lt 40 ]; do
    trace | grep -qE "(medicines|search) (proved, installing|seeded|assembled from blocks|hash ok)|db.secure (medicines|search) installed|selfcheck.pack (medicines|search)" && return 0
    sleep 10
    i=$((i + 1))
  done
  return 1
}

cache_state() {
  adb shell run-as $PKG sh -c 'ls files/chunks 2>/dev/null | wc -l' > "$1" 2>&1 || true
  adb shell run-as $PKG sh -c 'du -sk files/chunks 2>/dev/null' >> "$1" 2>&1 || true
  adb shell run-as $PKG sh -c 'ls -l files 2>/dev/null' >> "$1" 2>&1 || true
}

shot() { adb exec-out screencap -p > "$OUT/$1.png" 2>/dev/null || true; }

# The first-run page offers five parts and the search index is the required one. The optional three
# are switched off so the number this run reports is the search index alone (main, 29 Dec 2026).
setup_optional_off() {
  SIZE=$(screen_size); W=${SIZE%x*}; H=${SIZE#*x}
  X=$((W * 80 / 100))
  adb shell input tap "$X" "$((H * 566 / 1000))"; sleep 1   # product photos
  adb shell input tap "$X" "$((H * 654 / 1000))"; sleep 1   # interactions
  adb shell input tap "$X" "$((H * 741 / 1000))"; sleep 1   # dose rules
}

start_download() {
  SIZE=$(screen_size); W=${SIZE%x*}; H=${SIZE#*x}
  adb shell input tap "$((W / 2))" "$((H * 937 / 1000))"; sleep 3
}

echo "== first run: the search index is downloaded and the cache fills from it"
adb logcat -c >/dev/null 2>&1 || true
launch
signin
sleep 5
shot setup-before
setup_optional_off
shot setup-optional-off
start_download
shot setup-started
wait_pack || echo "PACK MISS: no install trace on the first run" >> "$OUT/misses.txt"
trace > "$OUT/trace-1-first-install.txt"
cache_state "$OUT/cache-1.txt"

echo "== second run: the installed copy is removed, the block cache is kept"
# The app keeps the installed pack as files/medicines.v1.db.part with a .part.sha beside it, and the
# version it holds in a sidecar. All of those go; files/chunks stays, because the cache is the thing
# under test.
adb shell run-as $PKG sh -c 'rm -f files/search.v1.db.part files/search.v1.db.part.sha files/search.v1.db.plain files/search.v1.version' > "$OUT/removed.txt" 2>&1 || true
adb shell run-as $PKG sh -c 'ls -l files' >> "$OUT/removed.txt" 2>&1 || true
cache_state "$OUT/cache-2-before.txt"
adb logcat -c >/dev/null 2>&1 || true
# No sign-in here: "Keep me signed in" is on by default and the session survives the relaunch. Tapping
# the form's positions on a screen that is already past the form would open something else entirely.
launch
sleep 8
shot second-before
# The same setup page, or the Updates page it becomes once the first run is done; the button is in
# the same place on both, and the frame taken here shows which one it was.
start_download
shot second-started
wait_pack || echo "PACK MISS: no install trace on the second run" >> "$OUT/misses.txt"
trace > "$OUT/trace-2-after-removal.txt"
cache_state "$OUT/cache-2-after.txt"

echo "== verdict"
{
  echo "--- first run (whole file seeded, cache should fill)"
  cat "$OUT/trace-1-first-install.txt"
  echo "--- second run (db removed, cache kept)"
  cat "$OUT/trace-2-after-removal.txt"
  echo "--- cache before the second run"
  cat "$OUT/cache-2-before.txt"
  echo "--- cache after the second run"
  cat "$OUT/cache-2-after.txt"
} > "$OUT/verdict.txt" 2>&1
cat "$OUT/verdict.txt"
