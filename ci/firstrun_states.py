#!/usr/bin/env python3
"""Drive the first-run screen through its states on the emulator and keep a frame of each.

States, in order: before the download, downloading, paused, and connection lost. The last leg
turns the radio off mid-download, which is the only way to reach that state honestly. Every step
writes a frame, so a failure still leaves the screen that failed on disk.
"""
import os, re, subprocess, sys, time

PKG = "com.ypharma.app"
OUT = sys.argv[1] if len(sys.argv) > 1 else "out/firstrun"


def adb(*args):
    r = subprocess.run(["adb"] + list(args), capture_output=True, text=True)
    return r.stdout


def dump():
    for _ in range(3):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        xml = adb("shell", "cat", "/sdcard/ui.xml")
        if xml.strip():
            return xml
        time.sleep(1)
    return ""


def texts(xml):
    return [t for t in re.findall(r'text="([^"]*)"', xml) if t.strip()]


def tap(want, xml=None, settle=2.0):
    xml = xml or dump()
    for m in re.finditer(r'<node[^>]*text="([^"]*)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml):
        if re.search(want, m.group(1), re.I):
            x = (int(m.group(2)) + int(m.group(4))) // 2
            y = (int(m.group(3)) + int(m.group(5))) // 2
            adb("shell", "input", "tap", str(x), str(y))
            time.sleep(settle)
            return True
    return False


def shot(name):
    os.makedirs(OUT, exist_ok=True)
    path = os.path.join(OUT, name)
    adb("shell", "screencap", "-p", "/sdcard/s.png")
    adb("pull", "/sdcard/s.png", path)
    print("wrote", path, os.path.getsize(path) if os.path.exists(path) else "MISSING")
    print("  screen:", " | ".join(texts(dump()))[:300])


def launch():
    adb("shell", "am", "force-stop", PKG)
    adb("shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1")
    time.sleep(10)


def main():
    adb("shell", "svc", "power", "stayon", "true")
    adb("shell", "settings", "put", "system", "screen_off_timeout", "1800000")
    launch()
    # A fresh install opens on onboarding or the sign-in form; walk forward until the setup screen
    # shows its start button, and keep the frame of whatever it was on if it never does.
    # A fresh install opens on the login screen. Its guest link is the way in without an account:
    # "تصفح كضيف بدون تسجيل دخول ←" in Arabic, "Continue as Guest / Offline Browse →" in English.
    # Each attempt keeps a frame, so a run that never gets past this screen still says what it saw.
    for attempt in range(1, 7):
        body = " ".join(texts(dump()))
        if re.search(r"بدء التنزيل|Start the download", body):
            break
        shot("00-attempt-%d.png" % attempt)
        if tap(r"تصفح كضيف|Continue as Guest|متابعة كزائر|Skip|تخطي", settle=4.0):
            time.sleep(3)
            continue
        if tap(r"^(العربية|English)$", settle=2.0):
            continue
        if not tap(r"كلمة المرور|Password", settle=1.0):
            launch()
            continue
        email = os.environ.get("QA_EMAIL", "")
        pw = os.environ.get("QA_PW", "")
        if email:
            adb("shell", "input", "text", email); time.sleep(1)
            adb("shell", "input", "tap", "540", "900"); time.sleep(1)
            adb("shell", "input", "text", pw); time.sleep(1)
            tap(r"تسجيل الدخول|Sign In|Sign in", settle=6.0)
        time.sleep(2)
    shot("01-before-download.png")
    if not tap(r"^(بدء التنزيل|Start the download)$", settle=4.0):
        print("start button not found; stopping after the before frame")
        return
    time.sleep(6)
    shot("02-downloading.png")
    if tap(r"^(إيقاف مؤقت|Pause)$", settle=3.0):
        shot("03-paused.png")
        tap(r"^(استئناف التنزيل|Resume the download)$", settle=2.0)
    else:
        print("pause button not found")
    # Connection lost: the radio goes off while bytes are still arriving.
    adb("shell", "cmd", "connectivity", "airplane-mode", "enable")
    adb("shell", "svc", "wifi", "disable")
    adb("shell", "svc", "data", "disable")
    time.sleep(12)
    shot("04-connection-lost.png")
    adb("shell", "cmd", "connectivity", "airplane-mode", "disable")
    adb("shell", "svc", "wifi", "enable")
    time.sleep(3)
    # The download resumes from the byte it reached and finishes; then the dose card leg, on a
    # product that got one of the 397 new rules (Holdiprotect, atorvastatin 80 mg tablets).
    if tap(r"^(استئناف التنزيل|Resume the download)$", settle=3.0):
        for _ in range(60):
            body = " ".join(texts(dump()))
            if not re.search(r"بدء التنزيل|Start the download|جارٍ تنزيل|Downloading|استئناف التنزيل", body):
                break
            time.sleep(5)
    shot("05-after-download.png")
    opened = False
    for _ in range(3):
        if tap(r"^(الأدوات|Tools|المزيد|More)$", settle=3.0):
            if tap(r"^(حاسبة الجرعات|Dose calc|حاسبة الجرعة)$", settle=4.0):
                opened = True
                break
        launch()
    if opened:
        adb("shell", "input", "text", "Holdiprotect"); time.sleep(5)
        if tap(r"^Holdiprotect", settle=5.0):
            time.sleep(3)
            body = " ".join(texts(dump()))
            print("DOSE CARD TEXT:", body[:600])
            print("LEAK CHECK '@':", "LEAKED" if "@" in body else "clean")
            shot("06-dose-card-new-rule.png")
        else:
            shot("06-no-result.png")
            print("Holdiprotect not in the results")
    else:
        print("dose calculator not reachable after the download")
    print("done")


if __name__ == "__main__":
    main()
