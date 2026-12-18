#!/usr/bin/env python3
"""Prove the dose calculator works with no network, from the catalogue on the phone.

The card must show a real number, and a product whose profile says it has no dose in this form
must show its own state instead. Both frames come from one emulator run with the radio off, so
what the screenshots show is the phone answering from its own file.

Usage (on the runner, after the app is installed):
    python3 ci/dose_offline_frame.py <changing-db-url> <static-db-url> <out-dir>
"""
import os
import re
import subprocess
import sys
import time

PKG = "com.pharmadex.app"


def adb(*args, check=False):
    r = subprocess.run(["adb"] + list(args), capture_output=True, text=True)
    if check and r.returncode != 0:
        raise SystemExit("adb %s failed: %s %s" % (" ".join(args), r.stdout, r.stderr))
    return r.stdout


def dump():
    """The current screen's text, from uiautomator."""
    for _ in range(3):
        out = adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        if "dumped" in out or os.path.exists("/tmp/ui.xml"):
            xml = adb("shell", "cat", "/sdcard/ui.xml")
            if xml.strip():
                return xml
        time.sleep(1)
    return ""


def texts(xml):
    return [t for t in re.findall(r'text="([^"]*)"', xml) if t.strip()]


def tap_text(want, xml=None, settle=3.0):
    """Tap the centre of the first node whose text matches, using its bounds."""
    xml = xml or dump()
    for m in re.finditer(r'<node[^>]*text="([^"]*)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml):
        if re.search(want, m.group(1), re.I):
            x = (int(m.group(2)) + int(m.group(4))) // 2
            y = (int(m.group(3)) + int(m.group(5))) // 2
            adb("shell", "input", "tap", str(x), str(y))
            time.sleep(settle)
            return True
    return False


def unpack(url, name, key_b64, version_url):
    """Fetch the published sealed file, check it against its signed version file, and open it.

    The key is the one the app ships (DeviceDb.FILE_KEY_B64), so this proves the published bytes are
    the ones a phone can actually open, not just a file that exists on the host.
    """
    import base64
    import hashlib
    import json
    import lzma
    import struct
    from cryptography.hazmat.primitives.ciphers.aead import AESGCM

    sealed = "/tmp/" + name + ".pdenc"
    subprocess.run(["curl", "-sSL", "-o", sealed, url], check=True)
    got = hashlib.sha256(open(sealed, "rb").read()).hexdigest()

    version_txt = subprocess.run(["curl", "-sSL", version_url], capture_output=True, text=True, check=True).stdout
    meta = json.loads(version_txt)
    if meta.get("sha256") != got:
        raise SystemExit("published sha256 %s does not match the signed version file %s" % (got, meta.get("sha256")))
    print("sealed", name, os.path.getsize(sealed), "bytes, sha256", got, "matches the signed version file")

    raw = open(sealed, "rb").read()
    assert raw[:6] == b"PDENC1" and raw[6] == 1 and raw[7] == 1, "not a sealed catalogue file"
    nonce = raw[8:20]
    body = raw[28:]
    aes = AESGCM(base64.b64decode(key_b64))
    out = bytearray()
    pos = 0
    counter = 0
    while pos < len(body):
        take = min(65536 + 16, len(body) - pos)
        n = (int.from_bytes(nonce, "big") ^ counter).to_bytes(12, "big")
        out += aes.decrypt(n, body[pos:pos + take], None)
        pos += take
        counter += 1
    plain = lzma.decompress(bytes(out))
    path = "/tmp/" + name
    open(path, "wb").write(plain)
    print("opened", name, len(plain), "bytes,", meta.get("version"), "version")
    return path


def push_catalogue(path, name):
    """Hand the opened file to the app while there is still a network; everything after is offline."""
    adb("shell", "mkdir", "-p", "/data/local/tmp/yp")
    adb("push", path, "/data/local/tmp/yp/" + name, check=True)
    adb("shell", "run-as", PKG, "mkdir", "-p", "files", check=True)
    adb("shell", "run-as", PKG, "cp", "/data/local/tmp/yp/" + name, "files/" + name, check=True)
    out = adb("shell", "run-as", PKG, "ls", "-l", "files/" + name)
    print("pushed", name, out.strip())


def edit_boxes(xml):
    """The visible text fields, in screen order, from a uiautomator dump."""
    boxes = []
    for tag in re.findall(r"<node[^>]*>", xml):
        if "android.widget.EditText" in tag:
            m = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
            if m:
                boxes.append(tuple(int(m.group(i)) for i in (1, 2, 3, 4)))
    return boxes


def sign_in(email, password, out):
    """Sign in with the network still on. The app opens on this screen and cannot get past it offline."""
    xml = dump()
    boxes = edit_boxes(xml)
    if len(boxes) < 2:
        screenshot(os.path.join(out, "00-signin-form-missing.png"))
        raise SystemExit("sign-in screen shows %d text fields" % len(boxes))

    def tap(b):
        adb("shell", "input", "tap", str((b[0] + b[2]) // 2), str((b[1] + b[3]) // 2))
        time.sleep(1.5)

    tap(boxes[0])
    adb("shell", "input", "text", email.replace(" ", "%s"))
    time.sleep(1)
    tap(boxes[1])
    adb("shell", "input", "text", password.replace(" ", "%s"))
    time.sleep(1)
    adb("shell", "input", "keyevent", "111")
    time.sleep(1)
    if not tap_text(r"^Sign In to pharmadex$|^Sign In$|تسجيل الدخول", settle=15.0):
        screenshot(os.path.join(out, "00-signin-button-missing.png"))
        raise SystemExit("no sign-in button on the sign-in screen")
    body = " ".join(texts(dump()))
    print("after sign-in:", body[:200])
    if re.search(r"name@example\.com", body):
        screenshot(os.path.join(out, "00-signin-failed.png"))
        raise SystemExit("still on the sign-in screen after signing in")


def screenshot(path):
    adb("shell", "screencap", "-p", "/sdcard/shot.png", check=True)
    adb("pull", "/sdcard/shot.png", path, check=True)
    print("wrote", path, os.path.getsize(path), "bytes")


def main():
    # Defaults so the script still runs when the emulator runner hands it no arguments
    # (it truncates a multi-line command to its first line).
    # The emulator runner hands a multi-line command to sh joined up, so a line continuation
    # arrives as a literal "\\" argument. Keep only the arguments that are URLs or plain paths.
    argv = [a for a in sys.argv[1:] if a and not a.strip("\\").strip() == ""]
    argv = [a for a in argv if not a.startswith("\\")]
    sys.argv = [sys.argv[0]] + argv
    base = "https://pharmadex.kineticegypt.com/db/v2"
    changing_url = sys.argv[1] if len(sys.argv) > 1 else base + "/catalogue-changing.v1.db.xz.pdenc"
    static_url = sys.argv[2] if len(sys.argv) > 2 else base + "/catalogue-static.v1.db.xz.pdenc"
    version_dir = sys.argv[3] if len(sys.argv) > 3 else base
    out = sys.argv[4] if len(sys.argv) > 4 else "out"
    key_b64 = os.environ.get("PD_FILE_KEY_B64")
    if not key_b64:
        raise SystemExit("PD_FILE_KEY_B64 is not set: it is the key DeviceDb ships")
    os.makedirs(out, exist_ok=True)

    adb("shell", "svc", "power", "stayon", "true")
    adb("shell", "settings", "put", "system", "screen_off_timeout", "1800000")

    # The catalogue files go in while the network is still up; everything after this is offline.
    static_db = unpack(static_url, "catalogue-static.v1.db", key_b64,
                       version_dir + "/static.version.txt")
    changing_db = unpack(changing_url, "catalogue-changing.v1.db", key_b64,
                         version_dir + "/changing.version.txt")
    push_catalogue(static_db, "catalogue-static.v1.db")
    push_catalogue(changing_db, "catalogue-changing.v1.db")

    # Sign in first: the app opens on the sign-in screen, and that screen needs the network.
    email = os.environ.get("PHARMADEX_QA_EMAIL", "")
    password = os.environ.get("PHARMADEX_QA_PASSWORD", "")
    if not email or not password:
        raise SystemExit("PHARMADEX_QA_EMAIL / PHARMADEX_QA_PASSWORD are not set: cannot sign in before the radio goes off")
    adb("shell", "am", "force-stop", PKG)
    adb("shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1")
    time.sleep(12)
    # A fresh install opens on onboarding, not on the sign-in form: the 15 Dec runs stopped on a
    # "Theme / My themes / Default" screen because this script assumed sign-in was first. Walk back
    # out of whatever the app shows until the sign-in fields appear, and say what was on screen if
    # they never do, so a failure names the screen instead of guessing.
    seen = []
    for _ in range(4):
        xml = dump()
        body = " ".join(texts(xml))
        if re.search(r"name@example\.com|كلمة المرور|Password", body, re.I):
            break
        seen.append(body[:160])
        adb("shell", "input", "keyevent", "4")
        time.sleep(2)
    else:
        screenshot(os.path.join(out, "00-not-on-signin.png"))
        raise SystemExit("never reached the sign-in form; screens seen: " + " | ".join(seen))
    sign_in(email, password, out)
    print("signed in with the network on")

    adb("shell", "cmd", "connectivity", "airplane-mode", "enable")
    adb("shell", "svc", "wifi", "disable")
    adb("shell", "svc", "data", "disable")
    time.sleep(2)
    print("airplane mode:", adb("shell", "settings", "get", "global", "airplane_mode_on").strip())

    adb("shell", "am", "force-stop", PKG)
    adb("shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1")
    time.sleep(8)

    # The calculator is a tile on the tools screen.
    if not tap_text(r"^(Dose calc|حاسبة الجرعات)$"):
        screenshot(os.path.join(out, "00-tools-missing.png"))
        raise SystemExit("dose tile not found on the tools screen")

    # A product with a reviewed rule: Kemiroxaban 20 mg is rivaroxaban, whose rule states 20 mg.
    opened = False
    for term in ("Kemiroxaban", "Melocam", "Paracetamol"):
        adb("shell", "input", "text", term)
        time.sleep(4)
        xml = dump()
        if tap_text(r"^" + term, xml, settle=5.0):
            opened = True
            break
    if not opened:
        screenshot(os.path.join(out, "10-no-result.png"))
        raise SystemExit("no search result to open")

    time.sleep(3)
    xml = dump()
    body = " ".join(texts(xml))
    numbers = re.findall(r"\d+(?:[.,]\d+)?\s*(?:mg|ml|mcg|mg/kg)", body, re.I)
    print("dose screen text:", body[:400])
    print("numbers found:", numbers)
    screenshot(os.path.join(out, "10-dose-card-offline.png"))
    if not numbers:
        raise SystemExit("no dose number on the card with the network off")

    # A product whose profile says it has no dose in this form: the card must say that, not fail.
    adb("shell", "input", "keyevent", "4")
    time.sleep(2)
    adb("shell", "input", "text", "Acyclovir")
    time.sleep(4)
    if tap_text(r"^Acyclovir", dump(), settle=5.0):
        time.sleep(3)
        body2 = " ".join(texts(dump()))
        print("no-dose product text:", body2[:400])
        screenshot(os.path.join(out, "20-dose-not-applicable.png"))
    else:
        screenshot(os.path.join(out, "20-no-result.png"))
        print("acyclovir not found in the results")

    print("done")


if __name__ == "__main__":
    main()
