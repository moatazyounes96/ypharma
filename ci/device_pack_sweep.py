#!/usr/bin/env python3
"""The four legs the owner asked for that the walking sweep never had.

Runs inside reactivecircus/android-emulator-runner on the same branch as device_sweep.py, and reuses
its helpers, so a fix to one walk benefits both. What it adds:

  1. fresh install: clear the app, download every pack from the worker, photograph the progress, time
     it, and assert on the device that each pack arrived and opens.
  2. relaunch with the packs present: the path every real user takes after the first day.
  3. cold and warm search: the same query on a cold start and again straight after, from the app's
     own YpPerf spans, so the two numbers are not confused with each other.
  4. dark mode over the walking screens, because the walking sweep only ever ran in light.

  5. the schema audit: pull the unpacked packs off the device and check every SQL string in the
     source against them (ci/pack_schema_audit.py). On 18 December this is the leg that would have
     caught three silent reads before a user did.

Nothing here publishes anything. A dead process or a crash-buffer entry fails the run, like the walk.

Usage: python3 ci/device_pack_sweep.py <outdir>
"""
import json
import os
import shutil
import tempfile
import re
import subprocess
import sys
import time

sys.argv = [sys.argv[0], sys.argv[1] if len(sys.argv) > 1 else "screens"]
from device_sweep import PKG, OUT, adb, shot, ui, find, tap, step, back, check_alive, WARN  # noqa: E402

# What a complete set looks like on the phone. The first two are the pre-migration single files; they
# are optional now, so their absence is not a failure.
# The first run installs only the required part; the rest come from the updates page. On this build
# that is the medicines pack alone (DeviceDb.Part.Medicines, optional = false), which is why the
# first-run screen shows one file and its size.
FIRST_RUN = ["medicines.v1.db"]

PACKS = [
    ("medicines.v1.db", True),
    ("doses.v1.db", True),
    ("interactions.v1.db", True),
    ("prices.v1.db", True),
    ("leaflets.v1.db", True),
    ("logos.v1.db", False),
    ("catalogue-static.v1.db", False),
    ("catalogue-changing.v1.db", False),
]

REPORT = {}


def files_listing():
    return adb("shell", "run-as", PKG, "ls", "-l", "files")


def pack_sizes():
    """name -> byte size for every file in the app's private files dir, from the device itself.

    Parsed by shape, not by a fixed field count: Android's ls prints perms, links, owner, group,
    size, date, time, name, and owner and group are names (u0_a123), not numbers. Run 50207990043
    reported an empty size map for a listing that was never empty, because the first pattern here
    expected numbers in those two fields and matched nothing - which read downstream as "no files
    arrived". A listing that yields no entries now warns instead of passing quietly.
    """
    out = {}
    listing = files_listing()
    for line in listing.splitlines():
        line = line.strip()
        if not line or not line[0] in "-dl":
            continue
        m = re.match(r"\S+\s+\S+\s+\S+\s+\S+\s+(\d+)\s+.+?\s(\S+)$", line)
        if m and not m.group(2).startswith("."):
            out[m.group(2)] = int(m.group(1))
    if listing.strip() and not out:
        WARN.append("the files listing could not be parsed; sizes read as empty. First line: "
                    + listing.strip().splitlines()[0][:120])
    return out


def app_pid():
    """The app's own process id, so its log can be read without the system's noise.

    Run 50222037409 classified a stall as "the app logged" off a line from system_server that
    happened to contain the package name: the download log was the whole buffer filtered by the
    word "download", which also matches Tenor GIF traffic from the messaging app. Reading the log
    by pid is the only way an empty result means the app said nothing.
    """
    for probe in (("pidof", PKG), ("pgrep", "-f", PKG)):
        out = (adb("shell", *probe) or "").strip()
        pids = [p for p in out.split() if p.isdigit()]
        if pids:
            return pids[0]
    return ""


def app_log(pid, keep=2000):
    """Everything the app process itself logged, and nothing else."""
    if not pid:
        return ""
    out = adb("shell", "logcat", "-d", "-v", "time", "--pid", pid) or ""
    return "\n".join(out.splitlines()[-keep:])


def app_io(pid):
    """Bytes the app process has read, from /proc/<pid>/io.

    rchar counts every read the process made - files and sockets both - so if the app opened a
    connection after the tap, this number moves even when it logs nothing. It separates "the app
    never made a request" from "the app made a request and said nothing about it".
    """
    if not pid:
        return None
    out = adb("shell", "cat", "/proc/%s/io" % pid) or ""
    m = re.search(r"^rchar:\s*(\d+)$", out, re.M)
    return int(m.group(1)) if m else None


def _nodes_with_ancestors(xml):
    """Every node with the chain of nodes above it, from uiautomator's flat tag stream."""
    stack = []
    for m in re.finditer(r"<node\b[^>]*?(/?)>|</node>", xml):
        tok = m.group(0)
        if tok.startswith("</"):
            if stack:
                stack.pop()
            continue
        attrs = dict(re.findall(r'([a-z-]+)="([^"]*)"', tok))
        yield attrs, list(stack)
        if not tok.endswith("/>"):
            stack.append(attrs)


def clickable_ancestor_center(xml, needles):
    """Centre of the clickable node that owns the text, not the text itself.

    Compose puts the text in a TextView with clickable="false" and the onClick on an ancestor. On
    1295 the download button's clickable ancestor is [132,984][948,1116] and the text sits inside
    it, so the centre is the same - but when a tap changes nothing, tapping the clickable ancestor
    is the one difference worth trying before blaming the app.
    """
    if isinstance(needles, str):
        needles = [needles]
    for attrs, ancestors in _nodes_with_ancestors(xml):
        hay = attrs.get("text", "") + " " + attrs.get("content-desc", "")
        if not (attrs.get("text") in needles or any(n in hay for n in needles)):
            continue
        for up in reversed(ancestors):
            if up.get("clickable") != "true":
                continue
            b = re.search(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", up.get("bounds", ""))
            if b:
                x1, y1, x2, y2 = map(int, b.groups())
                if x2 > x1 and y2 > y1:
                    return (x1 + x2) // 2, (y1 + y2) // 2
        return None
    return None


def find_node(xml, needles):
    """The node find() would press, with its own text and whether the match was exact."""
    if isinstance(needles, str):
        needles = [needles]
    loose = None
    for m in re.finditer(r"<node[^>]*>", xml):
        tag = m.group(0)
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
        if not b:
            continue
        x1, y1, x2, y2 = map(int, b.groups())
        if not (x2 > x1 and y2 > y1):
            continue
        centre = ((x1 + x2) // 2, (y1 + y2) // 2)
        t = re.search(r'text="([^"]*)"', tag)
        text = t.group(1) if t else ""
        if text.strip() in [n.strip() for n in needles]:
            return centre, text, True
        if loose is None and any(n in tag for n in needles):
            loose = (centre, text, False)
    return loose


def tap_and_verify(needles, label):
    """Tap the node a person would press, and refuse to go on if it is the wrong one.

    Two failures this records, both from tonight. Run 50229312682 could not tell "the button does
    nothing" from "the tap never landed", so the point, the screen change and the app's own log
    are recorded. Run 50233338740 then showed the tap had gone to the subtitle: the needle list
    held "Download the database" as a fallback label and the subtitle contains it, so the sweep
    pressed the wrong node for five runs and every one of them read as an app defect. So a tap whose
    node text is not exactly one of the needles now fails the leg with the text it did hit.
    """
    before = ui()
    hit = find_node(before, needles)
    if not hit:
        WARN.append("no control matching %r for %s" % (needles, label))
        return None
    xy, text, exact = hit
    if not exact:
        raise SystemExit(
            "%s: the tap would land on the wrong node - %r at %s, which no needle matches exactly "
            "(needles: %r). A tap on the wrong node is a harness fault, not an app finding, so the "
            "leg stops here." % (label, text[:120], xy, needles))
    adb("shell", "input", "tap", str(xy[0]), str(xy[1]))
    time.sleep(3)
    after = ui()
    rec = {"label": label, "node_text": text, "exact": True, "point": xy,
           "changed": _texts(after) != _texts(before)}
    # What the app said and what the screen says right after the press: the two things that tell a
    # download that started from a button that did nothing.
    own = app_log(app_pid())
    rec["app_lines"] = [l for l in own.splitlines()
                        if re.search(r"YpPackRead|YpDbRun|DbRun", l)][-8:]
    rec["screen_after"] = re.findall(r'text="([^"]+)"', after)[:8]
    if not rec["changed"]:
        alt = clickable_ancestor_center(before, needles)
        rec["clickable_ancestor"] = alt
        # Which window had focus when the tap did nothing: an overlay would explain it without the
        # app being at fault, and this is the one line that shows it.
        focus = adb("shell", "dumpsys", "window") or ""
        rec["focus"] = "; ".join(l.strip() for l in focus.splitlines()
                                 if "mCurrentFocus" in l or "mFocusedApp" in l)[:200]
        if alt and alt != xy:
            adb("shell", "input", "tap", str(alt[0]), str(alt[1]))
            time.sleep(3)
            rec["changed_after_ancestor_tap"] = _texts(ui()) != _texts(before)
    REPORT.setdefault("taps", []).append(rec)
    print("  tap %s -> %r at %s changed=%s app_lines=%d" % (
        label, text[:40], xy, rec["changed"], len(rec["app_lines"])))
    for line in rec["app_lines"]:
        print("    " + line[:200])
    return rec


def network(on):
    adb("shell", "cmd", "connectivity", "airplane-mode", "disable" if on else "enable")
    adb("shell", "svc", "wifi", "enable" if on else "disable")
    adb("shell", "svc", "data", "enable" if on else "disable")
    time.sleep(3)


def launch(wait=12):
    start = adb("shell", "am", "start", "-W", "-n", PKG + "/com.younes.ypharma.MainActivity")
    time.sleep(wait)
    check_alive("launch")
    return start


def enter_guest():
    if find(ui(), ["ضيف", "Guest", "guest", "زائر"]):
        tap(["ضيف", "Guest", "guest", "زائر"], "guest entry")
        time.sleep(6)
        check_alive("guest entry")


def open_updates():
    """The updates page.

    A fresh install with no packs already opens it: the first-run screen says "Database update" and
    carries its own "Start the download" control (FirstRunSetup.kt:181), so there is nothing to
    navigate to. Run 50207990043 proved that the hard way - it looked for a Settings tab that this
    build does not show on that screen, found nothing, and then tapped whatever was left for twenty
    minutes. So: recognise the page by its own controls first, and only then go looking for Settings.
    """
    xml = ui()
    if any(n in xml for n in ("Start the download", "بدء التنزيل", "Download all", "تحميل الكل",
                              "Download the database", "تحميل قاعدة البيانات")):
        print("  the updates page is already in front")
        return shot("updates-page")
    for needles, what in (
        (['resource-id="nav-more"', "Settings", "الإعدادات"], "Settings"),
        (["Updates", "التحديثات"], "the Updates row"),
    ):
        if tap(needles, what, tries=6):
            time.sleep(4)
            if any(n in ui() for n in ("Start the download", "Download all", "تحميل الكل",
                                       "Download the database", "تحميل قاعدة البيانات")):
                return shot("updates-page")
            if what == "Settings":
                tap(["Updates", "التحديثات"], "Updates inside Settings", tries=4)
                time.sleep(4)
                return shot("updates-page")
    return shot("updates-page-missing")


def _texts(xml):
    """Everything the screen says, for a before/after comparison that ignores layout churn."""
    return tuple(re.findall(r'text="([^"]*)"', xml)) + tuple(re.findall(r'content-desc="([^"]*)"', xml))


def _progress_text(xml):
    """The part of the tree that moves during a download: percentages and file sizes."""
    return " | ".join(t for t in re.findall(r"[^\n]{3,60}", xml) if "%" in t or ".db" in t)[:400]


def _capture_stall(tag):
    """Everything needed to tell a slow emulator from a frozen download, saved next to the frames."""
    shot(tag)
    with open(os.path.join(OUT, tag + "-files.txt"), "w") as f:
        f.write(files_listing())
    pid = app_pid()
    own = app_log(pid)
    REPORT.setdefault("stall", {})["app_pid"] = pid
    full = adb("shell", "logcat", "-d", "-v", "time") or ""
    if not own.strip():
        # Either the app really said nothing, or --pid cannot see it on this image. The tag lines
        # from the whole buffer settle which, and the classifier is told where they came from.
        tagged = [l for l in full.splitlines() if re.search(r"YpPackRead|YpDbRun|DbRun", l)]
        if tagged:
            own = ("# the pid filter read empty; these are the app's own tag lines from the full "
                   "buffer\n" + "\n".join(tagged[-400:]))
    with open(os.path.join(OUT, tag + "-logcat-app.txt"), "w") as f:
        f.write(own or "(the app process logged nothing)\n")
    keep = [l for l in own.splitlines()
            if re.search(r"(?i)download|\.part|IOException|DeviceDb|OkHttp|ypenc|seal|HTTP", l)]
    with open(os.path.join(OUT, tag + "-logcat-download.txt"), "w") as f:
        f.write("\n".join(keep[-800:]) or "(no download line in the app's own log)\n")
    with open(os.path.join(OUT, tag + "-logcat-full.txt"), "w") as f:
        f.write("\n".join(full.splitlines()[-2000:]))


def _classify_stall(tag):
    """Say which of the three log outcomes happened, so the run report is not a matter of reading.

    A: the app logged the download it was starting (DbRun, DeviceDb download, the served parts).
    B: the app logged a failure (an exception, an HTTP status, a refused or failed transfer).
    C: the app logged nothing at all between the tap and the stall.
    """
    # Only the app's own log counts. The full buffer belongs to the system, and matching the
    # package name in it produced a false A on run 50222037409.
    path = os.path.join(OUT, tag + "-logcat-app.txt")
    try:
        lines = open(path, encoding="utf-8", errors="ignore").read().splitlines()
    except OSError:
        return "unknown", []
    app = [l for l in lines if l.strip() and not l.startswith("(") and not l.startswith("#")]
    read_more = REPORT.get("stall", {}).get("app_read_bytes_during_stall")
    started = [l for l in app
               if re.search(r"(?i)YpPackRead|YpDbRun|DbRun|DeviceDb.*(start|download|part)|served", l)]
    failed = [l for l in app
              if re.search(r"(?i)IOException|SSL|UnknownHost|SocketTimeout|timed out|HTTP [45]\d\d|"
                           r"failed|refused|BadSignature|Rollback|Malformed|UnknownKey", l)]
    if failed:
        outcome = "B: the app logged a failure"
        evidence = failed[-6:]
    elif started:
        outcome = "A: the app logged the download starting"
        evidence = started[-6:]
    elif app:
        outcome = "A? the app logged, but nothing about the download"
        evidence = app[-6:]
    elif read_more:
        # Nothing logged, but the process read bytes: it did something, it just did not say so.
        outcome = ("C: the app logged nothing at all after the tap, though it read %d more bytes "
                   "while stalled") % read_more
        evidence = []
    else:
        # /proc/<pid>/io is not readable from an unprivileged adb shell, so say unknown rather than
        # claim the app read nothing.
        outcome = ("C: the app logged nothing at all after the tap; its read counter was not "
                   "readable, so whether it made a request is unknown")
        evidence = []
    print("  OUTCOME " + outcome)
    for line in evidence:
        print("    " + line[:200])
    REPORT["stall_outcome"] = {"outcome": outcome, "evidence": [e[:300] for e in evidence]}
    return outcome, evidence


def _write_samples(label, samples):
    with open(os.path.join(OUT, label + "-samples.txt"), "w") as f:
        f.write("t_seconds\tchanged\ttotal_bytes\tapp_read_bytes\tpart_files\n")
        for t, changed, total, rchar, parts in samples:
            f.write("%d\t%s\t%d\t%s\t%s\n" % (t, "yes" if changed else "no", total,
                                                "-" if rchar is None else rchar,
                                                ",".join("%s=%d" % (k, v) for k, v in sorted(parts.items()))))


def wait_for(names, label, budget=20 * 60, shot_every=3):
    """Wait until every named file is on the phone, and if it stops, find out why before failing.

    A working transfer grows a .part file every sample, so a sample where neither the screen nor the
    bytes move is worth investigating - but a slow emulator and a frozen download look the same from
    the outside for the first minute. So a stall is not a failure: it starts a 120-second
    observation, with the logcat, the full files listing and the .part sizes captured at that moment.
    If the transfer resumes, the run continues and the stall is recorded. If it never resumes, the
    run fails with the evidence in the frames directory.
    """
    started = time.time()
    samples = []
    shots = 0
    last = ""
    last_total = -1
    last_change = time.time()
    stalled_at = None
    stall_rchar = None
    while time.time() - started < budget:
        time.sleep(10)
        xml = ui()
        now = _progress_text(xml)
        sizes = pack_sizes()
        total = sum(sizes.values())
        parts = {n: v for n, v in sizes.items() if n.endswith(".part")}
        changed = (now != last) or (total != last_total)
        t = int(time.time() - started)
        pid = app_pid()
        rchar = app_io(pid)
        samples.append((t, changed, total, rchar, parts))
        print("  t=%4ds %7.1f MB %-10s%s" % (t, total / 1e6, "changed" if changed else "no change",
                                             (" part=" + str(parts)) if parts else ""))
        if changed:
            if stalled_at is not None:
                resumed = int(time.time() - stalled_at)
                print("  resumed after %ds of nothing" % resumed)
                REPORT.setdefault("stall", {})["resumed_after_seconds"] = resumed
                stalled_at = None
            last, last_total, last_change = now, total, time.time()
        else:
            quiet = int(time.time() - last_change)
            if stalled_at is None and quiet >= 60:
                stalled_at = time.time()
                stall_rchar = rchar
                print("  STALL: nothing moved for %ds. Watching 120s more before failing." % quiet)
                _capture_stall(label + "-stall")
            elif stalled_at is not None and time.time() - stalled_at >= 120:
                if rchar is not None and stall_rchar is not None and rchar > stall_rchar:
                    REPORT.setdefault("stall", {})["app_read_bytes_during_stall"] = rchar - stall_rchar
                _capture_stall(label + "-stall-final")
                _write_samples(label, samples)
                _classify_stall(label + "-stall-final")
                raise SystemExit(
                    "%s never resumed: %ds with no change on screen or on disk after the tap. "
                    "See %s-logcat-app.txt (the app's own log), %s-logcat-download.txt, "
                    "%s-files.txt and %s-samples.txt"
                    % (label, quiet, label, label, label, label))
        if shots < 12 and t % (10 * shot_every) < 10:
            shot("%s-%02d" % (label, shots))
            shots += 1
        if all(sizes.get(n, 0) > 0 for n in names):
            _write_samples(label, samples)
            return round(time.time() - started, 1), sizes
    _write_samples(label, samples)
    return None, pack_sizes()


def fresh_install_download():
    """Wipe the app, download what a first run takes, then the rest, and prove every pack landed.

    A first run installs only the required parts (FirstRunSetup.kt:63 filters out the optional ones,
    and on this build only medicines is required), so the first screen downloads one file, not five.
    The other four are fetched from the updates page afterwards, which is what a user does on the
    same day. Both steps are timed, because they are different experiences.
    """
    print("== fresh install: no packs on the phone")
    network(True)
    adb("shell", "pm", "clear", PKG)
    time.sleep(3)
    print("  files before: %s" % (sorted(pack_sizes()) or "none"))
    launch()
    shot("fresh-launch")
    enter_guest()
    open_updates()

    print("== first run: the required pack")
    # Prove the pid filter can see this app before relying on its silence later: the launch spans are
    # in the buffer now, and they are wiped by the logcat -c below.
    probe_pid = app_pid()
    probe = app_log(probe_pid)
    REPORT["app_log_probe"] = {
        "pid": probe_pid,
        "lines": len(probe.splitlines()),
        "sample": (probe.splitlines()[-1][:200] if probe.strip() else ""),
    }
    print("  app log probe: pid=%s lines=%d" % (probe_pid, len(probe.splitlines())))
    if not probe.strip():
        WARN.append("the app's log read empty right after a launch that wrote YpPerf spans; the "
                    "stall classifier will fall back to tag lines from the full buffer")
    adb("logcat", "-c")
    pressed = tap_and_verify(["Start the download", "بدء التنزيل", "Download all", "تحميل الكل",
                               "Download the database", "تحميل قاعدة البيانات"],
                              "the download button")
    if not pressed:
        WARN.append("fresh install: no download control was found on the first-run screen")
        REPORT["first_run"] = {"found": False}
        return
    # The card right after the press: on 1296 this is where the NotStarted or an error card shows,
    # and it is the frame that says whether the button did anything at all.
    shot("after-press")
    REPORT["press"] = {k: pressed.get(k) for k in
                       ("node_text", "point", "changed", "app_lines", "screen_after")}
    seconds, sizes = wait_for(FIRST_RUN, "download")
    print("  first run finished in %s s" % seconds)
    REPORT["first_run"] = {"seconds": seconds, "sizes": {n: sizes.get(n, 0) for n in FIRST_RUN}}
    if seconds is None:
        raise SystemExit("the first-run download did not finish in the budget; files: %s"
                         % sorted(sizes))

    print("== the rest, from the updates page")
    back()
    time.sleep(3)
    open_updates()
    rest = [n for n, _ in PACKS if n not in FIRST_RUN]
    if tap(["Download all", "تحميل الكل", "Download remaining", "تحميل الباقي"], "Download all", tries=6):
        seconds2, sizes = wait_for(rest, "download-rest")
        print("  the rest finished in %s s" % seconds2)
        REPORT["rest"] = {"seconds": seconds2, "sizes": {n: sizes.get(n, 0) for n in rest}}
    else:
        WARN.append("the updates page offered no Download all control for the optional packs")
        REPORT["rest"] = {"found": False}

    sizes = pack_sizes()
    shot("download-done")
    on_disk = sorted(n for n in sizes if n.endswith(".db"))
    print("  .db files on the device: %s" % (", ".join(on_disk) or "none"))
    missing = []
    for name, required in PACKS:
        size = sizes.get(name, 0)
        print("  %-28s %s" % (name, ("%d bytes" % size) if size else "MISSING"))
        if required and size == 0:
            missing.append(name)
    REPORT["download"] = {"sizes": sizes, "on_disk": on_disk, "missing": missing}
    if missing:
        # The names above are the files the app writes (DeviceDb's Part.dbName), which are not the
        # names the worker serves (yp_<pack>.db.xz.ypenc); the listing is printed so a naming change
        # shows up as the list of what did land rather than as a bare MISSING.
        raise SystemExit("the download left these packs missing: %s (files present: %s)"
                         % (", ".join(missing), ", ".join(on_disk) or "none"))


def relaunch_with_packs():
    """The second launch, with the packs already there: what almost every user actually does."""
    print("== relaunch with the packs present")
    adb("shell", "am", "force-stop", PKG)
    time.sleep(2)
    started = time.time()
    launch(wait=10)
    REPORT["relaunch_seconds"] = round(time.time() - started, 1)
    shot("relaunch-home")
    enter_guest()
    shot("relaunch-home-guest")


def perf_spans():
    marks = adb("logcat", "-d", "-s", "YpPerf:I")
    spans = {}
    for name, ms in re.findall(r"span (\S+) ([0-9.]+)ms", marks):
        spans[name] = float(ms)
    return spans


def search_once(query, tag):
    adb("logcat", "-c")
    if not tap(['resource-id="home-search-field"', "Trade name", "Medicine name", "Search", "بحث"],
               "the search field", tries=8):
        WARN.append("timing: no search field for " + tag)
        return None
    time.sleep(1)
    for _ in range(3):
        adb("shell", "input", "text", query)
        time.sleep(3)
        if query.lower() in ui().lower():
            break
    shot(tag)
    spans = perf_spans()
    print("  %s: %s" % (tag, spans or "no spans"))
    return spans


def cold_and_warm_search():
    """Cold: the first search after a force-stop. Warm: the same search again, nothing restarted."""
    print("== cold and warm search")
    adb("shell", "am", "force-stop", PKG)
    time.sleep(2)
    launch(wait=10)
    enter_guest()
    cold = search_once("panadol", "timing-cold")
    back()
    time.sleep(2)
    warm = search_once("panadol", "timing-warm")
    REPORT["search_cold"] = cold
    REPORT["search_warm"] = warm


def dark_pass():
    """The same screens in the dark theme. The walk itself only ever ran in light."""
    print("== dark mode")
    # The theme is an int in yp_appearance: ThemeMode is LIGHT, DARK, AUTO, so 1 is dark.
    prefs = ('<?xml version="1.0" encoding="utf-8" standalone="yes" ?>'
             '<map><int name="mode" value="1" /></map>')
    adb("shell", "am", "force-stop", PKG)
    adb("shell", "run-as", PKG, "mkdir", "-p", "shared_prefs")
    subprocess.run(["adb", "shell", "run-as", PKG, "tee", "shared_prefs/yp_appearance.xml"],
                   input=prefs, capture_output=True, text=True, timeout=90)
    launch(wait=10)
    enter_guest()
    shot("dark-home")
    search_once("panadol", "dark-search")
    for needles, name in (
        (["Panadol Extra", "Panadol"], "dark-detail"),
        (['resource-id="nav-more"', "Settings", "الإعدادات"], "dark-settings"),
    ):
        if tap(needles, name, tries=6):
            time.sleep(4)
            shot(name)
            back()
            time.sleep(2)
    # Put the light theme back so anything that runs after this starts from the default.
    light = prefs.replace('value="1"', 'value="0"')
    subprocess.run(["adb", "shell", "run-as", PKG, "tee", "shared_prefs/yp_appearance.xml"],
                   input=light, capture_output=True, text=True, timeout=90)


def schema_audit():
    """Pull the unpacked packs off the phone and check every SQL string in the source against them."""
    print("== schema audit")
    here = os.path.dirname(os.path.abspath(__file__))
    # Pulled into a scratch directory, not into OUT: the packs are hundreds of megabytes and OUT is
    # uploaded as the run's artifact, so a copy there would bloat every run.
    pulled = tempfile.mkdtemp(prefix="yp-packs-")
    got = []
    for name, _ in PACKS:
        target = os.path.join(pulled, name)
        with open(target, "wb") as f:
            r = subprocess.run(["adb", "exec-out", "run-as", PKG, "cat", "files/" + name],
                               stdout=f, timeout=180)
        if r.returncode != 0 or not os.path.exists(target) or os.path.getsize(target) == 0:
            if os.path.exists(target):
                os.unlink(target)
            continue
        with open(target, "rb") as f:
            head = f.read(16)
        if not head.startswith(b"SQLite format 3\x00"):
            # Two ways a non-database lands here: the app keeps its packs sealed at rest, and
            # `run-as cat` of a missing file writes its own error text into the file we made for it.
            # Run 50229312682 fed one of those to the audit, which crashed on "file is not a database"
            # and reddened the run for nothing.
            print("  skip %s: not plain SQLite (%r)" % (name, head[:8]))
            os.unlink(target)
            continue
        got.append(target)
    print("  pulled %d packs" % len(got))
    if not got:
        WARN.append("schema audit: no readable pack could be pulled off the device; the packs are "
                    "sealed at rest, so this leg only bites when the app leaves one in plain SQLite")
        print("  no readable pack on the device; the audit is skipped, not failed")
        return
    try:
        _run_audit(here, got)
    finally:
        shutil.rmtree(pulled, ignore_errors=True)


def _run_audit(here, got):
    audit = os.path.join(here, "pack_schema_audit.py")
    r = subprocess.run([sys.executable, audit] + got +
                       ["--source", os.path.join(here, "..", "app", "src", "main", "java")],
                       capture_output=True, text=True, timeout=300)
    with open(os.path.join(OUT, "schema-audit.txt"), "w") as f:
        f.write(r.stdout + r.stderr)
    print(r.stdout[-4000:])
    REPORT["schema_audit_exit"] = r.returncode
    if r.returncode != 0:
        raise SystemExit("the schema audit found a query the shipped packs cannot answer; "
                         "see schema-audit.txt")


def main():
    adb("logcat", "-c")
    failed = []
    legs = [
        ("fresh install and the packs", fresh_install_download),
        ("relaunch with the packs present", relaunch_with_packs),
        ("cold and warm search", cold_and_warm_search),
        ("dark pass", dark_pass),
        ("schema audit", schema_audit),
    ]
    try:
        for name, leg in legs:
            try:
                leg()
            except (SystemExit, Exception) as e:  # noqa: B014 - SystemExit is a BaseException
                # A failed leg must not hide the legs after it. The run is red either way, and a red
                # run that still carries the relaunch timing, the search numbers and the schema
                # audit is worth more than one that stops at the first defect. Run 50222037409 is
                # the reason: the download leg raised and the other four legs never ran.
                print("!! leg failed: %s: %s" % (name, e))
                failed.append(name)
                REPORT.setdefault("failed_legs", []).append({"leg": name, "reason": str(e)[:500]})
    finally:
        with open(os.path.join(OUT, "pack-sweep.json"), "w") as f:
            json.dump(REPORT, f, indent=2, ensure_ascii=False)
        with open(os.path.join(OUT, "logcat-full.txt"), "w") as f:
            f.write("\n".join((adb("shell", "logcat", "-d", "-v", "time") or "").splitlines()[-4000:]))
        crash = adb("logcat", "-d", "-b", "crash", "-t", "400")
        with open(os.path.join(OUT, "logcat-crash.txt"), "w") as f:
            f.write(crash)
        if PKG in crash:
            print("!! the crash buffer holds an entry for " + PKG)
            raise SystemExit("a crash was recorded during the pack sweep")
        if WARN:
            print("WARNINGS (%d):" % len(WARN))
            for w in WARN:
                print("  - " + w)
    if failed:
        # Red, but only after every leg has had its turn.
        raise SystemExit("these legs failed: %s (see pack-sweep.json)" % ", ".join(failed))


if __name__ == "__main__":
    main()
