#!/usr/bin/env python3
"""Photograph every screen of the app in all four looks, on a running emulator.

One pass per configuration: English light, English dark, Arabic light, Arabic dark. Each pass walks the
same route - home, search typed, results, filters, drug page (top, middle, bottom), dose calculator,
interactions, alternatives, settings, notifications, the inbox's Updates tab - and writes one frame and
the UI tree that was on screen at that moment, named <lang>-<theme>-<nn>-<screen>.png/.xml.

The run signs in with the test account, because the first-run setup page (which is where the packs come
from) only exists behind it, and because the tool cards and the inbox are the signed-in ones. The packs
are the live ones: the app downloads them itself, exactly as a phone does.

Frames are committed to ci/visual-frames after every pass, so the first look is readable while the rest
of the sweep is still running.

Usage: python3 ci/visual_sweep.py
"""
import os
import re
import subprocess
import sys
import time

PKG = "com.pharmadex.app"
OUT = "sweep-frames"
os.makedirs(OUT, exist_ok=True)
WARN = []
CFG = ["en", "light"]
N = [0]


def adb(*args, timeout=120):
    try:
        return subprocess.run(["adb", *args], capture_output=True, text=True, timeout=timeout).stdout
    except subprocess.TimeoutExpired:
        return ""


def adb_in(text, *args, timeout=120):
    try:
        return subprocess.run(["adb", *args], input=text, capture_output=True, text=True,
                              timeout=timeout).stdout
    except subprocess.TimeoutExpired:
        return ""


def ui():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    return adb("shell", "cat", "/sdcard/ui.xml")


def nodes(xml):
    return re.findall(r"<node[^>]*>", xml)


def centre(tag):
    b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
    if not b:
        return None
    x1, y1, x2, y2 = map(int, b.groups())
    if x2 <= x1 or y2 <= y1:
        return None
    return (x1 + x2) // 2, (y1 + y2) // 2


def find(xml, needles, skip_input=False):
    if isinstance(needles, str):
        needles = [needles]
    for tag in nodes(xml):
        if not any(n in tag for n in needles):
            continue
        if skip_input and "EditText" in tag:
            continue
        c = centre(tag)
        if c:
            return c
    return None


def find_all(xml, needles, skip_input=False):
    if isinstance(needles, str):
        needles = [needles]
    out = []
    for tag in nodes(xml):
        if not any(n in tag for n in needles):
            continue
        if skip_input and "EditText" in tag:
            continue
        c = centre(tag)
        if c:
            out.append(c)
    return out


def top_point(xml, needles):
    """A point just inside the top edge of the first matching node: where its first child sits."""
    if isinstance(needles, str):
        needles = [needles]
    for tag in nodes(xml):
        if not any(n in tag for n in needles):
            continue
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
        if not b:
            continue
        x1, y1, x2, y2 = map(int, b.groups())
        if x2 <= x1 or y2 <= y1:
            continue
        return (x1 + x2) // 2, min(y1 + 140, y2 - 10)
    return None


def tap_xy(c):
    adb("shell", "input", "tap", str(c[0]), str(c[1]))
    time.sleep(1.5)


def tap(needles, what, tries=6, skip_input=False):
    for _ in range(tries):
        c = find(ui(), needles, skip_input=skip_input)
        if c:
            tap_xy(c)
            return True
        time.sleep(1)
    WARN.append("no control for %s (%r)" % (what, needles))
    print("  WARN: no control for %s" % what)
    return False


def back():
    adb("shell", "input", "keyevent", "KEYCODE_BACK")
    time.sleep(2)


def restart(wait=14):
    adb("shell", "am", "force-stop", PKG)
    time.sleep(2)
    adb("shell", "am", "start", "-n", PKG + "/com.younes.pharmadex.MainActivity")
    time.sleep(wait)


def shot(name):
    N[0] += 1
    base = os.path.join(OUT, "%s-%s-%02d-%s" % (CFG[0], CFG[1], N[0], name))
    png = subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True, timeout=120).stdout
    with open(base + ".png", "wb") as f:
        f.write(png)
    xml = ui()
    with open(base + ".xml", "w") as f:
        f.write(xml)
    print("  shot %s.png (%d bytes)" % (os.path.basename(base), len(png)))
    return xml


def diagnostics(tag):
    """The app's own record, written beside the frames.

    A frame shows a card, not a cause: on 30 Dec the search failure read on screen as a database
    connection problem while the question that mattered was whether the search index pack was on
    the phone at all. The app keeps a trace of exactly that, so every run carries it out.
    """
    for name, cmd in (
        ("trace", ("shell", "run-as", PKG, "cat", "cache/diagnostics/trace.log")),
        ("errors", ("shell", "run-as", PKG, "cat", "shared_prefs/error_reports_queue.xml")),
    ):
        try:
            text = adb(*cmd)
        except Exception as e:
            WARN.append("no %s for %s (%s)" % (name, tag, e))
            continue
        with open(os.path.join(OUT, "%s-%s.log" % (name, tag)), "w") as f:
            f.write(text or "")
    try:
        with open(os.path.join(OUT, "logcat-%s.log" % tag), "w") as f:
            f.write(adb("logcat", "-d", "-v", "time", "-t", "3000") or "")
    except Exception as e:
        WARN.append("no logcat for %s (%s)" % (tag, e))


def has_arabic(xml):
    return any("\u0600" <= ch <= "\u06FF" for ch in xml)


def commit(tag):
    """Push the frames so far, so the first look is readable before the sweep ends."""
    for cmd in (["git", "add", "-A", OUT],
                ["git", "-c", "user.name=sweep", "-c", "user.email=sweep@pharmadex",
                 "commit", "-m", "visual sweep: " + tag],
                ["git", "push", "-f", "origin", "HEAD:ci/visual-frames"]):
        r = subprocess.run(cmd, capture_output=True, text=True)
        print("  git %s -> %s" % (cmd[1], r.returncode))


def signin():
    """The login screen: email, password, then the Sign In button (the pack harness's walk, proven)."""
    email = None
    for _ in range(8):
        for tag in nodes(ui()):
            if "EditText" in tag:
                email = centre(tag)
                break
        if email:
            break
        time.sleep(5)
    if not email:
        WARN.append("no email field on the login screen")
        return False
    tap_xy(email)
    time.sleep(2)
    adb("shell", "input", "text", "test@pharmadex.app")
    time.sleep(2)
    fields = [centre(t) for t in nodes(ui()) if "EditText" in t]
    fields = [f for f in fields if f]
    if len(fields) < 2:
        WARN.append("no password field on the login screen")
        return False
    tap_xy(fields[1])
    time.sleep(2)
    adb("shell", "input", "text", "123456")
    time.sleep(2)
    adb("shell", "input", "keyevent", "4")
    time.sleep(2)
    btn = find_all(ui(), ['text="Sign In"'])
    if not btn:
        WARN.append("no Sign In button")
        return False
    tap_xy(btn[-1])
    time.sleep(12)
    return True


def switch_off(label):
    lbl = find(ui(), [label])
    if not lbl:
        WARN.append("no row labelled %s on the setup page" % label)
        return
    ly = lbl[1]
    best = None
    for tag in nodes(ui()):
        if 'checkable="true"' not in tag:
            continue
        c = centre(tag)
        if not c:
            continue
        d = abs(c[1] - ly)
        if best is None or d < best[0]:
            best = (d, c)
    if best:
        tap_xy(best[1])


def start_download():
    """The setup page is taller than the screen; the button is found by scrolling to it."""
    for _ in range(8):
        c = find(ui(), ["Start the download", "ابدأ التنزيل", "ابدأ التحميل"])
        if c:
            tap_xy(c)
            time.sleep(4)
            return True
        adb("shell", "input", "swipe", "540", "1700", "540", "800", "250")
        time.sleep(2)
    WARN.append("no Start the download button on the setup page")
    return False


def wait_installed(part, seconds):
    i = 0
    while i < seconds:
        tr = adb("logcat", "-d", "-s", "PdTrace", "-t", "6000")
        if re.search(r"db\.(verify|secure) %s installed" % part, tr):
            return True
        time.sleep(15)
        i += 15
    return False


def first_run():
    """Signed in, the setup page is where the packs come from: photos stay on, the two heavy optional
    parts go off so the walk reaches the screens in time."""
    xml = ui()
    if not find(xml, ["Start the download", "ابدأ التنزيل", "ابدأ التحميل"]):
        print("  no setup page; the packs are already on the phone")
        return
    print("== setup: photos on, interactions and dose rules off")
    switch_off("Interactions")
    switch_off("Dose rules")
    if not start_download():
        return
    for part in ("medicines", "search", "images"):
        ok = wait_installed(part, 1200)
        print("  %s installed: %s" % (part, ok))
        if not ok:
            WARN.append("the %s pack did not install in the first run" % part)


def home_ready(wait=14):
    """Restart and make sure a screen with the search field is up (signing in again if asked)."""
    restart(wait)
    for _ in range(3):
        xml = ui()
        if find(xml, ['resource-id="home-search-field"', "EditText"]):
            return True
        if find(xml, ["Sign In", "تسجيل الدخول"]):
            print("  signed out; signing in again")
            signin()
            continue
        time.sleep(6)
    return False


def set_language(arabic):
    want = "arabic" if arabic else "english"
    path = "shared_prefs/pd_settings.xml"
    cur = adb("shell", "run-as", PKG, "cat", path)
    if 'name="pd_language"' in cur:
        new = re.sub(r'(<string name="pd_language">)[^<]*(</string>)',
                     lambda m: m.group(1) + want + m.group(2), cur)
    elif "</map>" in cur:
        new = cur.replace("</map>", '<string name="pd_language">%s</string></map>' % want)
    else:
        new = ('<?xml version="1.0" encoding="utf-8" standalone="yes" ?>'
               '<map><string name="pd_language">%s</string></map>' % want)
    adb_in(new, "shell", "run-as", PKG, "tee", path)
    if want not in adb("shell", "run-as", PKG, "cat", path):
        WARN.append("language setting did not land (%s)" % want)


def set_theme(dark):
    """pd_appearance holds the mode as an int: ThemeMode ordinal, 0 LIGHT, 1 DARK, 2 AUTO."""
    path = "shared_prefs/pd_appearance.xml"
    cur = adb("shell", "run-as", PKG, "cat", path)
    val = "1" if dark else "0"
    if 'name="mode"' in cur:
        new = re.sub(r'(<int name="mode" value=")[^"]*(")', lambda m: m.group(1) + val + m.group(2), cur)
    elif "</map>" in cur:
        new = cur.replace("</map>", '<int name="mode" value="%s" /></map>' % val)
    else:
        new = ('<?xml version="1.0" encoding="utf-8" standalone="yes" ?>'
               '<map><int name="mode" value="%s" /></map>' % val)
    adb_in(new, "shell", "run-as", PKG, "tee", path)
    if 'name="mode" value="%s"' % val not in adb("shell", "run-as", PKG, "cat", path):
        WARN.append("theme setting did not land (dark=%s)" % dark)


def search_and_open(query="panadol"):
    field = None
    for tag in nodes(ui()):
        if "EditText" in tag or "home-search-field" in tag:
            field = centre(tag)
            if field:
                break
    if not field:
        WARN.append("no search field on home")
        return
    tap_xy(field)
    time.sleep(1)
    for _ in range(2):
        adb("shell", "input", "text", query)
        time.sleep(3)
        if query in ui().lower():
            break
    shot("search-typed")
    # Wait for the list to actually draw before shooting it or aiming at it: a tap sent at the
    # skeleton placeholders lands on the search field or a chip, and the pass then photographs the
    # results screen twice and calls the second one the drug page (30 Dec 2026).
    ready = False
    for _ in range(20):
        cur = ui()
        if 'resource-id="pd-result-card"' in cur or 'Search results' in cur or 'نتائج البحث' in cur:
            ready = True
            break
        time.sleep(1)
    if not ready:
        WARN.append("the results list did not draw within 20s")
        diagnostics("search-failed")
    time.sleep(2)
    shot("search-results")

    # The filter screen: the control on the results list opens it. The sheet is confirmed open by its
    # own controls, not by the fact that a tap was sent.
    opened = False
    for attempt in range(2):
        if not tap(['resource-id="search-filters"', 'resource-id="home-search-filter"'], "the filter control"):
            break
        for _ in range(8):
            cur = ui()
            if ('resource-id="filter-apply"' in cur or 'resource-id="filter-close"' in cur
                    or 'Filters' in cur or 'الفلاتر' in cur):
                opened = True
                break
            time.sleep(1)
        if opened:
            break
    if opened:
        time.sleep(2)
        shot("filters")
        # The sheet is taller than the screen; one scroll shows the sort and the apply button.
        adb("shell", "input", "swipe", "540", "1500", "540", "700", "300")
        time.sleep(2)
        shot("filters-scrolled")
        back()
        time.sleep(2)
    else:
        WARN.append("the filter screen did not open")
        shot("filters-missing")

    # Only a result card opens the drug page. The old text fallback tapped the search field, because
    # the query text is in it, and the pass then photographed the results screen as the drug page.
    cards = []
    for _ in range(15):
        cards = find_all(ui(), ['resource-id="pd-result-card"'])
        if cards:
            break
        time.sleep(1)
    if not cards:
        # The results are drawn inline on home, where a card carries no test tag: this step found no
        # card on every pass, so the drug page was never opened and never photographed (30 Dec 2026).
        # The results block's own id is the anchor - tap just inside its top edge, which is the first
        # card - and the same check below still reports honestly if the page does not open.
        p = top_point(ui(), ['resource-id="home-catalog-results"'])
        if p:
            cards = [p]
            WARN.append("opened the drug page from the inline results block, not a tagged card")
    if cards:
        tap_xy(cards[0])
        time.sleep(9)
        cur = ui()
        on_results = ('Search results' in cur or 'نتائج البحث' in cur) and 'resource-id="pd-result-card"' in cur
        if on_results:
            WARN.append("the drug page did not open; the tap stayed on the results list")
            shot("drug-page-missing")
        else:
            shot("drug-page")
            adb("shell", "input", "swipe", "540", "1500", "540", "700", "300")
            time.sleep(3)
            shot("drug-page-middle")
            adb("shell", "input", "swipe", "540", "1500", "540", "700", "300")
            time.sleep(3)
            shot("drug-page-bottom")
        back()
        time.sleep(2)
    else:
        WARN.append("no result card to open for the drug page")


def walk_tools():
    if not home_ready():
        WARN.append("home was not reachable before the tool screens")
    shot("home")
    for name, needles in (
        ("dose", ['resource-id="pd-tool-dose"', "حساب الجرعة", "Dose calculator"]),
        ("interactions", ['resource-id="pd-tool-interact"', "التداخلات", "Drug interactions"]),
        ("alternatives", ['resource-id="pd-tool-alternatives"', "البدائل", "Alternatives"]),
    ):
        if tap(needles, name):
            time.sleep(7)
            shot(name)
            back()
            time.sleep(2)


def walk_settings_and_inbox():
    if not home_ready():
        WARN.append("home was not reachable before the settings screens")
    if tap(['resource-id="nav-more"', "Settings", "الإعدادات"], "settings"):
        time.sleep(5)
        shot("settings")
        adb("shell", "input", "swipe", "540", "1500", "540", "600", "300")
        time.sleep(2)
        shot("settings-scrolled")
    if tap(['resource-id="nav-notifications"', "Notifications", "التنبيهات"], "notifications"):
        time.sleep(5)
        shot("notifications")
        if tap(["Updates", "التحديثات"], "the updates tab"):
            time.sleep(4)
            shot("notifications-updates")


def slider_check():
    """Tap the home slide and photograph the screen it opens.

    The slider was built and never called until 30 Dec 2026, so a slide published on the panel
    reached nobody. A code reading is not proof: this taps the interactions slide the panel already
    carries and records the screen that comes up, so the wiring is either shown or reported missing.
    """
    for title in ("التفاعلات الدوائية", "التداخلات الدوائية", "Drug interactions"):
        c = find(ui(), [title])
        if not c:
            continue
        tap_xy(c)
        time.sleep(8)
        xml = shot("slider-open")
        opened = any(k in xml for k in ("فحص جديد", "New check", "التداخلات الدوائية", "Drug interactions"))
        if not opened:
            WARN.append("the home slide did not open the interactions screen")
        back()
        time.sleep(2)
        return
    WARN.append("no interactions slide on the home screen to tap")


def dock_check(tag):
    """Tap one dock item and confirm it navigates, so a zero-height dock slot cannot pass unseen.

    Seven screens had the dock in a zero-height Scaffold slot; Talk and Settings were converted on
    30 Dec 2026. This is the check that would have caught it on every screen at once.
    """
    before = ui()
    if not tap(['resource-id="nav-more"', "Settings", "الإعدادات"], "the dock's settings item"):
        WARN.append("%s: the dock did not answer a tap" % tag)
        return
    time.sleep(4)
    after = ui()
    moved = any(k in after for k in ("Appearance", "المظهر", "Settings", "الإعدادات"))
    if not moved:
        WARN.append("%s: tapping the dock did not navigate" % tag)
    shot("dock-%s" % tag)
    back()
    time.sleep(2)


def pass_for(arabic, dark):
    CFG[0] = "ar" if arabic else "en"
    CFG[1] = "dark" if dark else "light"
    print("== pass %s-%s" % (CFG[0], CFG[1]))
    set_language(arabic)
    set_theme(dark)
    if not home_ready():
        WARN.append("%s-%s: home was not reachable" % (CFG[0], CFG[1]))
        return
    xml = shot("home")
    if arabic and not has_arabic(xml):
        WARN.append("%s-%s: the home frame is not Arabic" % (CFG[0], CFG[1]))
    slider_check()
    dock_check("%s-%s" % (CFG[0], CFG[1]))
    search_and_open()
    walk_tools()
    walk_settings_and_inbox()
    commit("%s-%s" % (CFG[0], CFG[1]))


def main():
    adb("logcat", "-c")
    time.sleep(2)
    restart(18)
    if find(ui(), ["Sign In", "تسجيل الدخول"]):
        print("== sign in")
        signin()
    first_run()
    for arabic in (False, True):
        for dark in (False, True):
            pass_for(arabic, dark)
    diagnostics("end")
    print("OK: %d frames" % N[0])
    if WARN:
        print("WARNINGS (%d):" % len(WARN))
        for w in WARN:
            print("  - " + w)
    with open(os.path.join(OUT, "run.log"), "w") as f:
        f.write("frames: %d\n" % N[0])
        for w in WARN:
            f.write("WARN: " + w + "\n")


if __name__ == "__main__":
    main()

# sweep trigger: walk the chip fix, the card company mark and the home search timeout together (30 Dec 2026)

# sweep trigger: cold-start numbers on the build that traces every key attempt and skips an absent pack (30 Dec 2026)

# Walk the build that carries the two-line meta and the No data cell (30 Dec 2026).

# Walk the build that ships the availability wait (1.0.245), 30 Dec 2026.

# Walk the build that ships the label-sized availability cells (1.0.246), 30 Dec 2026.
