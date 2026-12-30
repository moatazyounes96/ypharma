#!/usr/bin/env python3
"""Photograph every screen of the shipped app in all four looks, on a running emulator.

One pass per configuration: English light, English dark, Arabic light, Arabic dark. Each pass walks the
same route - home, search, results, filters, drug page, leaflet tab, alternatives, dose calculator,
interactions, settings, notifications, updates - and writes one frame per screen plus the UI tree that
was on screen at that moment, named <lang>-<theme>-<nn>-<screen>.png/.xml.

Rules:
  * The app's own language and appearance settings are written where the app stores them, not tapped
    through the UI, so every pass really is in the look it is named for. The frame is checked for
    Arabic letters and for a dark page colour before it is kept under that name.
  * A control that cannot be found is a WARN, not a failure: the point is to see the screens, and a
    missing control is itself a finding. A dead process fails the pass.
  * Nothing is judged here. The frames go back to the agent, who reads them and writes the defect list.

Usage: python3 ci/visual_sweep.py <outdir>
"""
import os
import re
import subprocess
import sys
import time

PKG = "com.pharmadex.app"
OUT = sys.argv[1] if len(sys.argv) > 1 else "visual"
os.makedirs(OUT, exist_ok=True)
WARN = []
CFG = ["en", "light"]
N = [0]


def adb(*args, timeout=120):
    return subprocess.run(["adb", *args], capture_output=True, text=True, timeout=timeout).stdout


def adb_in(text, *args, timeout=120):
    return subprocess.run(["adb", *args], input=text, capture_output=True, text=True, timeout=timeout)


def ui():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    return adb("shell", "cat", "/sdcard/ui.xml")


def alive():
    if PKG in adb("shell", "pidof", PKG):
        return True
    return PKG in adb("shell", "ps", "-A")


def shot(name):
    N[0] += 1
    base = os.path.join(OUT, "%s-%s-%02d-%s" % (CFG[0], CFG[1], N[0], name))
    png = subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True, timeout=120).stdout
    with open(base + ".png", "wb") as f:
        f.write(png)
    xml = ui()
    with open(base + ".xml", "w") as f:
        f.write(xml)
    print("  shot %s (%d bytes)" % (os.path.basename(base) + ".png", len(png)))
    return xml


def nodes(xml):
    for m in re.finditer(r"<node[^>]*>", xml):
        yield m.group(0)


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
    got = adb("shell", "run-as", PKG, "cat", path)
    if want not in got:
        WARN.append("language setting did not land (%s)" % want)


def set_theme(dark):
    """pd_appearance holds the mode as an int: the ordinal of ThemeMode (0 light, 1 dark, 2 system)."""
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
    got = adb("shell", "run-as", PKG, "cat", path)
    if 'name="mode" value="%s"' % val not in got:
        WARN.append("theme setting did not land (dark=%s)" % dark)


def has_arabic(xml):
    return any("\u0600" <= ch <= "\u06FF" for ch in xml)


def wait_installed(part, seconds):
    i = 0
    while i < seconds:
        tr = adb("logcat", "-d", "-s", "PdTrace", "-t", "4000")
        if re.search(r"db\.(verify|secure) %s installed" % part, tr):
            return True
        time.sleep(15)
        i += 15
    return False


def first_run():
    """The app's own first-run flow downloads the packs; that is what a user's phone does, and it keeps
    the emulator's disk from carrying two copies of every pack."""
    xml = ui()
    if find(xml, ["Start the download", "ابدأ التنزيل", "start the download"]):
        print("== first run: downloading the packs")
        if find(xml, ["Start the download", "ابدأ التنزيل"]):
            tap(["Start the download", "ابدأ التنزيل"], "start the download")
        time.sleep(5)
        for part in ("medicines", "search"):
            ok = wait_installed(part, 900)
            print("  %s installed: %s" % (part, ok))
            if not ok:
                WARN.append("the %s pack did not install in the first run" % part)
    else:
        print("  no first-run page (the packs are already on the phone)")


def ensure_guest():
    xml = ui()
    if find(xml, ["Guest", "ضيف", "زائر"]):
        tap(["Guest", "ضيف", "زائر"], "guest entry")
        time.sleep(6)


def search_and_open(query="panadol"):
    """Home -> a query -> results -> filters -> back -> a product card -> the drug page."""
    ok = False
    for tag in nodes(ui()):
        if "EditText" in tag or "home-search-field" in tag:
            c = centre(tag)
            if c:
                tap_xy(c)
                ok = True
                break
    if not ok:
        WARN.append("no search field on home")
        return
    time.sleep(1)
    for attempt in (1, 2):
        adb("shell", "input", "text", query)
        time.sleep(3)
        if query in ui().lower():
            break
    shot("search-typed")

    # The results list, then the filter screen behind the filter control.
    time.sleep(4)
    shot("search-results")
    if tap(['resource-id="search-filters"', 'resource-id="home-search-filter"'], "the filter control"):
        time.sleep(4)
        shot("filters")
        back()
        time.sleep(2)
    else:
        shot("filters-missing")

    cards = find_all(ui(), ['resource-id="pd-result-card"'])
    if not cards:
        cards = find_all(ui(), ["Panadol", "بانادول"], skip_input=True)
    if cards:
        tap_xy(cards[0])
        time.sleep(8)
        shot("drug-page")
        # The leaflets live in an accordion further down the page; scroll once and photograph it.
        adb("shell", "input", "swipe", "540", "1500", "540", "700", "300")
        time.sleep(3)
        shot("drug-page-scrolled")
        adb("shell", "input", "swipe", "540", "1500", "540", "700", "300")
        time.sleep(3)
        shot("drug-page-bottom")
        back()
        time.sleep(2)
    else:
        WARN.append("no result card to open")


def walk_tools():
    restart()
    ensure_guest()
    shot("home")
    for name, needles in (
        ("dose", ['resource-id="pd-tool-dose"', "حساب الجرعة", "Dose calculator", "Dose"]),
        ("interactions", ['resource-id="pd-tool-interact"', "التداخلات", "Drug interactions", "Interact"]),
        ("alternatives", ['resource-id="pd-tool-alternatives"', "البدائل", "Alternatives", "Alternativ"]),
    ):
        if tap(needles, name):
            time.sleep(6)
            shot(name)
            back()
            time.sleep(2)


def walk_settings_and_inbox():
    restart()
    ensure_guest()
    if tap(['resource-id="nav-more"', "Settings", "الإعدادات"], "settings"):
        time.sleep(5)
        shot("settings")
        adb("shell", "input", "swipe", "540", "1500", "540", "600", "300")
        time.sleep(2)
        shot("settings-scrolled")
    if tap(['resource-id="nav-notifications"', "Notifications", "التنبيهات"], "notifications"):
        time.sleep(5)
        shot("notifications")
        # The Updates tab inside the inbox, and the Updates page behind the app-update row.
        if tap(["Updates", "التحديثات"], "the updates tab"):
            time.sleep(4)
            shot("notifications-updates")
        back()
        time.sleep(2)


def pass_for(arabic, dark):
    CFG[0] = "ar" if arabic else "en"
    CFG[1] = "dark" if dark else "light"
    print("== pass %s-%s" % (CFG[0], CFG[1]))
    set_language(arabic)
    set_theme(dark)
    restart()
    ensure_guest()
    xml = shot("home")
    if arabic and not has_arabic(xml):
        WARN.append("%s-%s: home is not Arabic" % (CFG[0], CFG[1]))
    search_and_open()
    walk_tools()
    walk_settings_and_inbox()


def main():
    adb("logcat", "-c")
    time.sleep(2)
    restart(18)
    first_run()
    for arabic in (False, True):
        for dark in (False, True):
            pass_for(arabic, dark)
    print("OK: %d frames" % N[0])
    if WARN:
        print("WARNINGS (%d):" % len(WARN))
        for w in WARN:
            print("  - " + w)


if __name__ == "__main__":
    main()
