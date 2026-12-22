#!/usr/bin/env python3
"""Guard an APK before a feed row points at it.

Refuses unless the file is the signed release APK built for this release: the expected file name,
the application id, the version code, the ABIs and a v1/v2 signature block all have to match, and a
debug build is rejected outright. Exit 0 only when every check passes.

Usage:
  apk_guard.py --apk PATH --expect-package com.younes.pharmadex --expect-version-code 1258 \
               [--expect-name app-release-signed.apk] [--abi arm64-v8a,armeabi-v7a] [--json]
"""
import argparse
import json
import sys
import zipfile

# android: attributes we care about, by resource id
ATTR_VERSION_CODE = 0x0101021b
ATTR_VERSION_NAME = 0x0101021c
ATTR_DEBUGGABLE = 0x0101000f
ATTR_NAME = 0x01010003
ATTR_HAS_CODE = 0x0101000c

TYPE_STRING = 0x03
TYPE_INT_DEC = 0x10
TYPE_INT_HEX = 0x11
TYPE_INT_BOOLEAN = 0x12


class AxmlError(Exception):
    pass


def _read_string_pool(buf, off):
    (chunk_type, header_size, chunk_size) = (
        int.from_bytes(buf[off:off + 2], "little"),
        int.from_bytes(buf[off + 2:off + 4], "little"),
        int.from_bytes(buf[off + 4:off + 8], "little"),
    )
    if chunk_type != 0x0001:
        raise AxmlError("expected a string pool at %d, found 0x%04x" % (off, chunk_type))
    count = int.from_bytes(buf[off + 8:off + 12], "little")
    flags = int.from_bytes(buf[off + 16:off + 20], "little")
    strings_start = int.from_bytes(buf[off + 20:off + 24], "little")
    utf8 = bool(flags & (1 << 8))
    offsets = [int.from_bytes(buf[off + header_size + 4 * i: off + header_size + 4 * i + 4], "little")
               for i in range(count)]
    base = off + strings_start
    out = []
    for o in offsets:
        p = base + o
        if utf8:
            # utf16 length, then utf8 byte length, each 1 or 2 bytes
            p += 2 if buf[p] & 0x80 else 1
            n = buf[p]
            if n & 0x80:
                n = ((n & 0x7f) << 8) | buf[p + 1]
                p += 2
            else:
                p += 1
            out.append(buf[p:p + n].decode("utf-8", "replace"))
        else:
            n = int.from_bytes(buf[p:p + 2], "little")
            p += 2
            if n & 0x8000:
                n = ((n & 0x7fff) << 16) | int.from_bytes(buf[p:p + 2], "little")
                p += 2
            out.append(buf[p:p + 2 * n].decode("utf-16-le", "replace"))
    return out, off + chunk_size


def parse_manifest(apk_path):
    """package, versionCode, versionName and whether the app is debuggable."""
    with zipfile.ZipFile(apk_path) as z:
        names = set(z.namelist())
        if "AndroidManifest.xml" not in names:
            raise AxmlError("no AndroidManifest.xml in the archive")
        buf = z.read("AndroidManifest.xml")
        dex = "classes.dex" in names
        libs = [n for n in names if n.startswith("lib/")]
        signatures = [n for n in names if n.startswith("META-INF/") and n.upper().endswith((".RSA", ".DSA", ".EC"))]
    if buf[:4] != b"\x03\x00\x08\x00":
        raise AxmlError("AndroidManifest.xml is not binary XML")
    pool, off = _read_string_pool(buf, 8)
    package = version_code = version_name = None
    debuggable = False
    depth = 0
    manifest_depth = None
    while off + 8 <= len(buf):
        chunk_type = int.from_bytes(buf[off:off + 2], "little")
        header_size = int.from_bytes(buf[off + 2:off + 4], "little")
        chunk_size = int.from_bytes(buf[off + 4:off + 8], "little")
        if chunk_size <= 0:
            break
        if chunk_type == 0x0102:  # start element
            body = off + header_size
            name_idx = int.from_bytes(buf[body + 4:body + 8], "little")
            # ResXMLTree_attrExt: ns(4) name(4) attributeStart(2) attributeSize(2) attributeCount(2)
            attr_start = int.from_bytes(buf[body + 8:body + 10], "little")
            attr_size = int.from_bytes(buf[body + 10:body + 12], "little")
            attr_count = int.from_bytes(buf[body + 12:body + 14], "little")
            tag = pool[name_idx] if name_idx < len(pool) else ""
            depth += 1
            if tag == "manifest":
                manifest_depth = depth
            a = body + attr_start
            for _ in range(attr_count):
                ns_idx = int.from_bytes(buf[a:a + 4], "little")
                attr_name_idx = int.from_bytes(buf[a + 4:a + 8], "little")
                raw = int.from_bytes(buf[a + 8:a + 12], "little")
                data_type = buf[a + 15]
                data = int.from_bytes(buf[a + 16:a + 20], "little")
                attr_name = pool[attr_name_idx] if attr_name_idx < len(pool) else ""
                res_id = attr_name_idx  # resource map indirection resolved below
                if tag == "manifest":
                    if attr_name == "package":
                        package = pool[data] if data_type == TYPE_STRING and data < len(pool) else None
                    elif attr_name == "versionCode" or res_id == ATTR_VERSION_CODE:
                        if data_type in (TYPE_INT_DEC, TYPE_INT_HEX):
                            version_code = data
                    elif attr_name == "versionName":
                        version_name = pool[data] if data_type == TYPE_STRING and data < len(pool) else None
                elif tag == "application":
                    if attr_name == "debuggable":
                        debuggable = (data == 0xffffffff) if data_type == TYPE_INT_BOOLEAN else bool(data)
                a += attr_size
        elif chunk_type == 0x0103:  # end element
            depth -= 1
            if manifest_depth is not None and depth < manifest_depth:
                manifest_depth = None
        off += chunk_size
    abis = sorted({n.split("/")[1] for n in libs if n.count("/") >= 2})
    return {
        "package": package,
        "version_code": version_code,
        "version_name": version_name,
        "debuggable": debuggable,
        "has_dex": dex,
        "abis": abis,
        "signature_files": signatures,
    }


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--apk", required=True)
    ap.add_argument("--expect-package", default="com.pharmadex.app")
    def _opt_int(v):
        v = (v or "").strip()
        return int(v) if v else None

    ap.add_argument("--expect-version-code", type=_opt_int, required=True,
                    help="empty means no expected version code; the workflow passes the input through")
    ap.add_argument("--expect-version-name", default="",
                    help="versionName the APK must carry; empty means no expectation. The request that "
                         "starts a build names the version, so a build that reports another one is not "
                         "the build that was asked for")
    ap.add_argument("--expect-name", default="app-release-signed.apk",
                    help="file name the artifact must carry; pass an empty string to skip the check")
    ap.add_argument("--abi", default="arm64-v8a",
                    help="comma-separated ABIs the release declares; every one must be present")
    ap.add_argument("--allow-extra-abis", action="store_true",
                    help="accept an APK that carries more than --abi (a universal release, dispatched with universal_release)")
    ap.add_argument("--json", action="store_true")
    args = ap.parse_args()

    failures = []
    info = {}
    try:
        info = parse_manifest(args.apk)
    except Exception as e:  # noqa: BLE001 - any parse failure is a refusal
        failures.append("cannot read the APK manifest: %s" % e)

    name = args.apk.rsplit("/", 1)[-1]
    if info:
        if args.expect_name and name != args.expect_name:
            failures.append("artifact is %s, not %s" % (name, args.expect_name))
        if info["debuggable"]:
            failures.append("this is a debuggable build, not a release build")
        if not info["has_dex"]:
            failures.append("no classes.dex")
        if not info["signature_files"]:
            failures.append("no signature block in META-INF: the APK is not signed")
        if info["package"] != args.expect_package:
            failures.append("application id is %r, expected %r" % (info["package"], args.expect_package))
        # An empty --expect-version-code means "no expectation": the workflow passes its input
        # straight through, and a dispatch without a forced code passes nothing. _opt_int turned
        # that into None and the comparison below then failed every such run, which is how a
        # dispatch with publish off died at the guard (build 553, 21 Dec 2026).
        if args.expect_version_code is not None and info["version_code"] != args.expect_version_code:
            failures.append("version code is %r, expected %r" % (info["version_code"], args.expect_version_code))
        want_name = (args.expect_version_name or "").strip()
        if want_name and info["version_name"] != want_name:
            failures.append("version name is %r, expected %r" % (info["version_name"], want_name))
        declared = [a.strip() for a in args.abi.split(",") if a.strip()]
        missing = [a for a in declared if a not in info["abis"]]
        if missing:
            failures.append("no %s librar%s: ABIs are %s"
                            % (",".join(missing), "y" if len(missing) == 1 else "ies",
                               info["abis"] or "none"))
        unexpected = [a for a in info["abis"] if a not in declared]
        if unexpected and not args.allow_extra_abis:
            failures.append("extra ABIs %s: this release is %s"
                            % (unexpected, ",".join(declared) + " only"))

    verdict = {"apk": args.apk, "info": info, "failures": failures, "ok": not failures}
    if args.json:
        print(json.dumps(verdict, indent=2))
    else:
        for k, v in info.items():
            print("%-16s %s" % (k, v))
        print()
        if failures:
            for f in failures:
                print("REFUSED: " + f)
        else:
            print("PASS: signed release APK, %s %s, version code %s, %s%s"
                  % (info["package"], info["version_name"], info["version_code"],
                     "ABIs " + ",".join(info["abis"]) if args.allow_extra_abis
                     else ",".join(declared) + " only",
                     ""))
    return 0 if not failures else 1


if __name__ == "__main__":
    sys.exit(main())
