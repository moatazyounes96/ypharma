#!/usr/bin/env bash
# The alpha-fit proof, photographed on a phone: the same two cut-out Centrum photos on the pack of
# the build before the fit (1.0.291) and of the build that carries it (1.0.292), beside an ordinary
# row that must look exactly the same in both. Device only: nothing is built and nothing is published.
#
# Why the photos are put on the phone by hand: the result card reads its picture from
# filesDir/product_images/<pd_med>.webp (ProductImageStore.cardBitmap, synced file first, the pack's
# product_image table second), so a cut-out can be shown on a device that has not had the pack
# published yet by writing that one file. Nothing else on the phone is touched.
set -uo pipefail
PKG="${PKG:-com.pharmadex.app}"
OUT="${OUT:-proof-out-ui}"
VER_BEFORE="${VER_BEFORE:-1.0.291}"
VER_AFTER="${VER_AFTER:-1.0.292}"
BASE="${BASE:-https://cdn.pharmadex.workers.dev}"
CUT_DIR="${CUT_DIR:-ci/alphafit}"
CUTS="${CUTS:-PD-MED-14053 PD-MED-14060}"
mkdir -p "$OUT"
echo "before=$VER_BEFORE after=$VER_AFTER cuts=$CUTS" | tee "$OUT/plan.txt"

# The runner's AVD is not always the same screen: run 53260593619 came up 320x640 while every earlier
# run was 1080x1920, and every tap and swipe written for 1080 landed somewhere else. So nothing below
# carries a pixel coordinate of its own: W and H are read off the device and everything is a fraction.
screen() {
  SZ=$(adb shell wm size 2>/dev/null | tr -d '\r' | sed -n 's/.*: *\([0-9]*\)x\([0-9]*\)/\1 \2/p' | tail -1)
  W=$(echo "$SZ" | awk '{print $1}'); H=$(echo "$SZ" | awk '{print $2}')
  [ -z "${W:-}" ] && { W=1080; H=1920; }
  MX=$((W / 2))
  echo "screen ${W}x${H}" | tee -a "$OUT/plan.txt"
}
screen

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
by_text_prefix() { dump | grep -F "text=\"$1" | centers | head -1; }
settle_text() {  # $1 prefix, $2 tries (3s apart)
  i=0
  while [ "$i" -lt "${2:-8}" ]; do
    L=$(by_text_prefix "$1"); [ -n "$L" ] && { echo "$L"; return 0; }
    sleep 3; i=$((i+1))
  done
  return 1
}
fields() { dump | grep -F 'class="android.widget.EditText"' | centers; }
wait_field() {  # $1 tries, 3s apart
  i=0
  while [ "$i" -lt "${1:-10}" ]; do
    F=$(fields | sed -n 1p); [ -n "$F" ] && { echo "$F"; return 0; }
    sleep 3; i=$((i+1))
  done
  return 1
}
front() { adb shell dumpsys window 2>/dev/null | grep -E 'mCurrentFocus' | head -1; }
app_foreground() { adb shell dumpsys window 2>/dev/null | grep -E 'mCurrentFocus|mFocusedApp' | grep -q "$PKG"; }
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
shot() { adb exec-out screencap -p > "$OUT/$1.png" 2>/dev/null || true; echo "shot $1"; }
miss() { echo "$1" >> "$OUT/misses.txt"; }
home_showing() { dump | grep -qE 'text="(All sections|كل الأقسام|Quick tools|All tools|الأدوات السريعة)"'; }
# The pack, not the home screen, is what the proof needs: home draws over an empty database.
pack_ready() {
  D=$(dump)
  echo "$D" | grep -qiE 'missing database|not on the phone yet|قاعدة البيانات غير' && return 1
  echo "$D" | grep -q 'class="android.widget.EditText"' && return 0
  return 1
}
go_home() {
  i=0
  while [ "$i" -lt 6 ]; do
    home_showing && return 0
    adb shell input keyevent 4 >/dev/null 2>&1; sleep 2
    i=$((i+1))
  done
  adb shell am start -n "$PKG/com.younes.pharmadex.MainActivity" >/dev/null 2>&1 || true
  sleep 6
  home_showing
}
card() {
  dump | grep 'clickable="true"' | grep -F 'text=""' \
    | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' \
    | awk -v wmin="$((W*6/10))" -v ymin="$((H*20/100))" -v ymax="$((H*88/100))" '{w=$3-$1; if (w>=wmin && $2>=ymin && $4<=ymax) {print int(($1+$3)/2) " " int(($2+$4)/2); exit}}'
}

# The photos, written where the card reads them, then the app restarted so its bitmap cache is empty.
seed_cuts() {  # $1 tag
  tag="$1"
  adb root >/dev/null 2>&1 || true
  adb wait-for-device
  sleep 3
  for c in $CUTS; do
    src="$CUT_DIR/$c.webp"
    [ -f "$src" ] || { miss "SEED MISS: $src is not in the repo"; continue; }
    adb push "$src" "/data/local/tmp/$c.webp" >/dev/null 2>&1 || { miss "SEED MISS: push $c failed"; continue; }
    adb shell "mkdir -p /data/data/$PKG/files/product_images" 2>/dev/null || true
    adb shell "cp /data/local/tmp/$c.webp /data/data/$PKG/files/product_images/$c.webp" 2>/dev/null || { miss "SEED MISS: copy $c failed"; continue; }
    adb shell "chmod 644 /data/data/$PKG/files/product_images/$c.webp" 2>/dev/null || true
    got=$(adb shell "stat -c %s /data/data/$PKG/files/product_images/$c.webp" 2>/dev/null | tr -d '\r')
    echo "seeded $c bytes=$got" | tee -a "$OUT/seed.txt"
  done
  adb shell am force-stop "$PKG" >/dev/null 2>&1 || true
  sleep 3
  adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 || true
  sleep 12
  shot "$tag-00-relaunch"
}

install_version() {  # $1 version
  v="$1"
  adb uninstall "$PKG" >/dev/null 2>&1 || true
  curl -sS -o /tmp/pharmadex.apk "$BASE/releases/pharmadex-$v.apk" || { miss "INSTALL MISS: download $v failed"; return 1; }
  echo "downloaded $v $(sha256sum /tmp/pharmadex.apk | cut -d' ' -f1) $(stat -c%s /tmp/pharmadex.apk) bytes" | tee -a "$OUT/manifest.txt"
  adb install -r /tmp/pharmadex.apk > "$OUT/install-$v.txt" 2>&1
  grep -q Success "$OUT/install-$v.txt" || { miss "INSTALL MISS: $v did not install"; return 1; }
  adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS >/dev/null 2>&1 || true
  adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 || true
  sleep 20
  shot "$v-01-first-screen"
  # Sign in, then let the first-run setup finish: the pack has to be on the phone before a search
  # returns rows, and before the images sync can write the files this proof replaces.
  E=$(fields | sed -n 1p)
  if [ -n "$E" ]; then
    tap $E; sleep 3
    adb shell input text "test@pharmadex.app"; sleep 2
    P=$(fields | sed -n 2p)
    [ -n "$P" ] && { tap $P; sleep 2; adb shell input text "123456"; sleep 2; }
    adb shell input keyevent 4; sleep 2
    B=$(dump | grep -F 'text="Sign In"' | centers | tail -1)
    [ -n "$B" ] && { tap $B; sleep 15; } || miss "SIGN-IN MISS: no Sign In button ($v)"
  else
    miss "SIGN-IN MISS: no email field on the first screen ($v)"
  fi
  # The screen a phone with no pack shows (run 53265286433, frame 1.0.291-en-centrum-01-rows.png):
  # a banner "Missing database: Medicine data, Search index" with a small Download link, and under it
  # a big green "Open the updates page". Tapping the small link did nothing; the big button is the
  # way in. Then the pack's own action on the updates page starts a ~100 MB download, which needs
  # minutes, so this waits for the pack itself instead of calling it missing after two.
  if ! pack_ready; then
    U=$(by_text "Open the updates page"); [ -z "$U" ] && U=$(by_text_prefix "Open the updates")
    [ -z "$U" ] && U=$(by_text "افتح صفحة التحديثات")
    if [ -n "$U" ]; then
      echo "opening the updates page at $U ($v)" >> "$OUT/steps.txt"
      tap $U; sleep 12
      shot "$v-02-updates"
      A=$(dump | grep 'text="' | grep -iE 'text="[^"]{0,60}(download|install|تنزيل|تحميل|تثبيت)' | centers | head -1)
      if [ -n "$A" ]; then echo "pack action at $A ($v)" >> "$OUT/steps.txt"; tap $A; sleep 10; fi
    else
      miss "SETUP MISS: no updates-page button and no pack ($v)"
    fi
    i=0
    while [ "$i" -lt 40 ]; do
      pack_ready && { echo "pack ready after $((i*15))s ($v)" >> "$OUT/steps.txt"; break; }
      if [ "$i" = 6 ] || [ "$i" = 16 ]; then go_home; sleep 5; fi
      sleep 15; i=$((i + 1))
    done
  fi
  pack_ready || miss "SETUP MISS: the pack never became ready ($v)"
  sleep 8
  return 0
}

# One search, the results list in frame, then scrolled so a second row of tiles is in frame too.
rows() {  # $1 tag, $2 query
  tag="$1"; q="$2"
  go_home >/dev/null 2>&1 || true
  F=$(wait_field 10)
  [ -z "$F" ] && F=$(by_text "Search")
  [ -z "$F" ] && F=$(by_desc "Search")
  [ -z "$F" ] && F=$(by_text "ابحث")
  if [ -z "$F" ]; then
    adb shell input swipe $MX $((H*47/100)) $MX $((H*78/100)) 250; sleep 2
    F=$(wait_field 4)
  fi
  if [ -z "$F" ]; then miss "ROWS MISS: no search field ($tag)"; return 1; fi
  tap $F; sleep 3
  adb shell input text "$q"; sleep 3
  adb shell input keyevent 4; sleep 4
  i=0; R=""
  while [ "$i" -lt 12 ]; do
    R=$(card); [ -n "$R" ] && break
    sleep 3; i=$((i+1))
  done
  shot "$tag-01-rows"
  dump > "$OUT/$tag-01-rows.xml"
  adb shell input swipe $MX $((H*78/100)) $MX $((H*47/100)) 300; sleep 3
  shot "$tag-02-rows-scrolled"
  dump > "$OUT/$tag-02-rows-scrolled.xml"
  [ -z "$R" ] && miss "ROWS MISS: no product card for $q ($tag)"
  return 0
}

set_lang_ar() {
  S=$(by_desc "Settings")
  if [ -z "$S" ]; then
    go_home >/dev/null 2>&1 || true
    sleep 4
    S=$(by_desc "Settings"); [ -z "$S" ] && S=$(by_desc "الإعدادات")
  fi
  if [ -z "$S" ]; then miss "LANG MISS: no Settings entry in the bottom bar"; return 1; fi
  tap $S; sleep 8
  dump > "$OUT/lang-settings.xml"
  A=$(by_text "عربي")
  if [ -z "$A" ]; then
    R=$(by_text "Language"); [ -n "$R" ] && { tap $R; sleep 6; A=$(by_text "عربي"); }
  fi
  if [ -z "$A" ]; then
    A=$(settle_text "عربي" 10)
    if [ -z "$A" ]; then
      adb shell input swipe $MX $((H*20/100)) $MX $((H*68/100)) 300; sleep 2
      A=$(settle_text "عربي" 8)
    fi
  fi
  if [ -n "$A" ]; then tap $A; sleep 10; else miss "LANG MISS: no عربي segment"; return 1; fi
  adb shell input keyevent 4; sleep 8
  echo "switched to Arabic" >> "$OUT/steps.txt"
}

for v in "$VER_BEFORE" "$VER_AFTER"; do
  echo "=== $v" | tee -a "$OUT/steps.txt"
  install_version "$v" || continue
  seed_cuts "$v-en"
  rows "$v-en-centrum" "centrum"
  rows "$v-en-panadol" "panadol"
  set_lang_ar
  rows "$v-ar-centrum" "centrum"
  rows "$v-ar-panadol" "panadol"
  adb shell input keyevent 4 >/dev/null 2>&1 || true
done

ls -l "$OUT" | tee "$OUT/listing.txt"
