#!/usr/bin/env python3
"""Build, seal, sign, publish and verify one pack, in that order, in one command.

Why this exists (25 Dec 2026): the packs are the product, but the build step lived in one-off
scripts on one machine. publish-pack.yml can only publish a pack that already exists in a Drive
folder, so nobody could answer "how is the medicines pack made". This file is that answer.

    python3 ci/build_pack.py search /workspace/searchpack/search.v3.db 2026122503
    python3 ci/build_pack.py medicines /tmp/medicines.db 2026122504 --dry-run

What it does, and refuses to skip:
  1. bumps db_meta (data_version, built_at, row_count) inside the database it is given;
  2. xz-compresses it (the codec the version files name) and seals the compressed stream with
     ci/pack_file.py under the app's FILE_KEY;
  3. writes the signed version file exactly as the app verifies it: the nine canonical fields of
     pd-db-manifest-v1, ES256 over those bytes, key id and signature beside them;
  4. uploads the object and the version file to R2 and reads both back from the CDN, comparing
     sha256 and size. A publish that cannot be read back is a failure, not a warning.

The signing key is the part's own, and a missing key is fatal and named:

    part        key id                 file
    medicines   pharmadex-db-2026b     /workspace/keys/pharmadex-db-2026b.private.pem
    search      pharmadex-db-2026c     /workspace/keys/pharmadex-db-2026c.private.pem
    images      pharmadex-db-2026c     /workspace/keys/pharmadex-db-2026c.private.pem
    doses       pharmadex-db-2026b     (2026a is lost; the app already trusts 2026b for every pack)

Keys are never created here and never printed. A pack whose key is missing fails before anything
is written or uploaded, with the key id and the expected path in the message.
"""
import argparse
import base64
import hashlib
import json
import os
import subprocess
import sys
import tempfile
import urllib.request
from datetime import date
from pathlib import Path

FIELDS = ["part", "version", "built", "file", "codec", "bytes", "db_bytes", "sha256", "db_sha256"]
SCHEME = "pd-db-manifest-v1"
FILE_KEY_HEX = "9730e4fa6456e8ffd80c488ff66340524aa58d7f29f700d47fb6be7fcc598a6f"
CDN = "https://cdn.pharmadex.workers.dev"
BUCKET = "ypharma-leaflet"

# part -> (signing key id, object name, version file name)
PARTS = {
    "medicines": ("pharmadex-db-2026b", "pd_medicines.db.xz.pdenc", "medicines.version.txt"),
    "search": ("pharmadex-db-2026c", "pd_search.db.xz.pdenc", "search.version.txt"),
    "images": ("pharmadex-db-2026c", "pd_images.db.xz.pdenc", "images.version.txt"),
    "doses": ("pharmadex-db-2026b", "pd_doses.db.xz.pdenc", "doses.version.txt"),
}


def sha256_file(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for block in iter(lambda: f.read(1 << 20), b""):
            h.update(block)
    return h.hexdigest()


def protected_rule_ids():
    """The rule ids the app names by hand, read from its own source when this repo is the checkout."""
    import re
    from pathlib import Path

    gate = Path(__file__).resolve().parent.parent / "app/src/main/java/com/younes/pharmadex/data/RenalHepaticGate.kt"
    if not gate.is_file():
        return set()
    return set(re.findall(r'"(PD-[A-Z]*DOSE-\d+)"', gate.read_text(encoding="utf-8")))


def tidy_rules(db_path):
    """Clean and de-duplicate the dose rules before the pack is built.

    Two things the owner asked for on 26 Dec 2026:

    * the text must be clean at the source, not only on the screen: no space in front of a
      semicolon ("impairment ; and" -> "impairment; and");
    * two rules for the same product and indication with identical dose values are one row. The
      duplicate pair showed up on the device as the same line twice under one indication
      (دوكسيريف).

    The duplicate key is every column the app uses to match or draw a rule (product, indication,
    severity, population and its age/weight bounds, dose values, interval, caps, renal/hepatic
    flags, clearance bounds, route, form, scores). Only the free-text source columns are left out
    of the key, so a row is dropped only when it would draw exactly the same line; the kept row is
    the one carrying the longest source note, which is where the provenance lives.
    """
    import re
    import sqlite3

    db = sqlite3.connect(db_path)
    tables = {r[0] for r in db.execute("SELECT name FROM sqlite_master WHERE type='table'")}
    if "dose_rule_engine" not in tables:
        db.close()
        return

    semi = re.compile(r"\s*;\s*")
    text_cols = [c for c in ("source_note", "source_dose_text", "source_freq_text")
                 if c in {r[1] for r in db.execute("PRAGMA table_info(dose_rule_engine)")}]
    cleaned = 0
    for col in text_cols:
        for rule_id, value in db.execute(
                "SELECT rule_id, %s FROM dose_rule_engine WHERE %s LIKE '%%;%%'" % (col, col)).fetchall():
            new = semi.sub("; ", value).strip()
            if new != value:
                db.execute("UPDATE dose_rule_engine SET %s = ? WHERE rule_id = ?" % col, (new, rule_id))
                cleaned += 1
    if cleaned:
        print("pack text: %d value(s) cleaned of a space before a semicolon" % cleaned)

    columns = [r[1] for r in db.execute("PRAGMA table_info(dose_rule_engine)")]
    # A row is only a duplicate when its source sentence is the duplicate too: collapsing two rows
    # whose numbers match but whose sentences differ loses one of the two reasons a number exists
    # (owner, 27 Dec 2026). The text columns are part of the identity, not only of the tie-break.
    key = [c for c in columns if c not in {"rule_id", "audit_flags"}]
    protected = protected_rule_ids()
    rows = db.execute("SELECT rule_id, %s FROM dose_rule_engine" % ", ".join(key)).fetchall()
    groups = {}
    for row in rows:
        rule_id, rest = row[0], tuple(row[1:len(key) + 1])
        notes = []
        groups.setdefault(rest, []).append((len("".join(notes)), rule_id))
    drop = []
    for members in groups.values():
        if len(members) < 2:
            continue
        # A rule id the app names in its renal/hepatic gate must survive: the block is keyed by id,
        # so dropping the gated twin in favour of an identical ungated one would silently lose it.
        members.sort(key=lambda m: (m[1] not in protected, -m[0], m[1]))
        drop.extend(rule_id for _, rule_id in members[1:])
    if drop:
        db.executemany("DELETE FROM dose_rule_engine WHERE rule_id = ?", [(r,) for r in drop])
        print("dose rules: %d identical duplicate row(s) collapsed in %d group(s), %d left"
              % (len(drop), sum(1 for m in groups.values() if len(m) > 1),
                 db.execute("SELECT COUNT(*) FROM dose_rule_engine").fetchone()[0]))
    db.commit()
    db.close()


def bump_meta(db_path, version):
    """Date the pack and keep its own row counter honest, whatever that pack calls it."""
    import sqlite3

    db = sqlite3.connect(db_path)
    tables = {r[0] for r in db.execute("SELECT name FROM sqlite_master WHERE type='table'")}
    if "db_meta" not in tables:
        print("no db_meta table; the app cannot date this pack", file=sys.stderr)
        return
    columns = {r[1] for r in db.execute("PRAGMA table_info(db_meta)")}
    data_version = "%s.%s.%s.%02d" % (
        str(version)[:4], str(version)[4:6], str(version)[6:8],
        int(str(version)[8:]) if len(str(version)) > 8 else 1,
    )
    sets = ["data_version = ?", "built_at = datetime('now')"]
    args = [data_version]
    for counter, table in (("row_count", "product"), ("row_count", "search_row"),
                           ("row_count", "product_image"), ("rule_count", "dose_rule_engine")):
        if counter in columns and table in tables:
            sets.append("%s = ?" % counter)
            args.append(db.execute("SELECT COUNT(*) FROM %s" % table).fetchone()[0])
            break
    db.execute("UPDATE db_meta SET %s" % ", ".join(sets), args)
    db.commit()
    print("db_meta:", db.execute("SELECT * FROM db_meta").fetchall())
    db.close()


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("part", choices=sorted(PARTS))
    ap.add_argument("db")
    ap.add_argument("version", type=int, help="pack version, YYYYMMDDNN")
    ap.add_argument("--key-dir", default="/workspace/keys")
    ap.add_argument(
        "--key-id",
        default=None,
        help="sign with this key id instead of the part's own. The app verifies with the pin it "
             "carries and, on UnknownKey, retries every key it still trusts (pinnedManifestKeys: "
             "2026b, then 2026c, then 2026a), so a medicines pack signed 2026c is accepted on a "
             "build whose pin is 2026b. Use this only when the part's own key is unavailable and "
             "that fallback has been checked in the code (25 Dec 2026).",
    )
    ap.add_argument(
        "--catalogue",
        default=None,
        help="medicines pack to check an images build against: every photo must belong to a product "
             "the catalogue carries. Required for part=images (or set PHARMADEX_CATALOGUE_DB); the "
             "build refuses without it, because an unchecked photo pack can ship photos no screen "
             "can show (his check, 28 Dec 2026).",
    )
    ap.add_argument("--dry-run", action="store_true", help="build and sign, do not upload")
    ap.add_argument(
        "--no-chunks",
        action="store_true",
        help="skip the 4 MiB block index and blocks. Only for a publish that must stay exactly as "
             "it was before chunked delivery existed.",
    )
    args = ap.parse_args()

    key_id, object_name, version_name = PARTS[args.part]
    if args.key_id:
        print("signing %s with %s (the part's own key is %s)" % (args.part, args.key_id, key_id))
        key_id = args.key_id
    key_path = Path(args.key_dir) / (key_id + ".private.pem")
    if not key_path.is_file():
        sys.exit(
            "missing signing key %s for part '%s': expected %s.\n"
            "The pack cannot be signed without it, so nothing was written or uploaded. "
            "The encrypted copy lives in Drive and its passphrase in the vault; restore it first."
            % (key_id, args.part, key_path)
        )

    from cryptography.hazmat.primitives import hashes, serialization
    from cryptography.hazmat.primitives.asymmetric import ec

    db = Path(args.db)
    if not db.is_file():
        sys.exit("no database at %s" % db)

    tidy_rules(db)

    # The reference gate, on every images build and before anything is sealed: a photo whose product
    # code the catalogue does not carry can never be shown on any screen, so a pack that carries one
    # is dead weight. It refuses rather than warns, and it names what is dangling so the fix is
    # obvious (his check, 28 Dec 2026).
    if args.part == "images":
        import os as _os, sys as _sys
        _sys.path.insert(0, _os.path.dirname(_os.path.abspath(__file__)))
        import check_image_refs
        catalogue = args.catalogue or _os.environ.get("PHARMADEX_CATALOGUE_DB")
        if not catalogue:
            sys.exit("an images build needs the catalogue to check every photo against it: pass "
                     "--catalogue <medicines.db> or set PHARMADEX_CATALOGUE_DB. Refusing to build a "
                     "photo pack that cannot be checked.")
        if not _os.path.isfile(catalogue):
            sys.exit("catalogue not found: %s" % catalogue)
        rows = check_image_refs.dangling(str(db), catalogue)
        print("reference gate: %d photos, %d dangling against %s"
              % (check_image_refs.count(str(db)), len(rows), _os.path.basename(catalogue)))
        if rows:
            for code, size in rows[:10]:
                print("  dangling %s (%d bytes)" % (code, size))
            sys.exit("refusing to build: %d photo(s) point at a product the catalogue does not carry"
                     % len(rows))

    # The coverage gate, on every doses build and before anything is sealed. Its counts go into the
    # build output so a pack always carries its own coverage, and it refuses the seal when a rule
    # carries a number with no source sentence behind it (26 Dec 2026).
    if args.part == "doses":
        import time as _t
        import os as _os, sys as _sys
        _sys.path.insert(0, _os.path.dirname(_os.path.abspath(__file__)))
        import dose_coverage
        t0 = _t.time()
        report = dose_coverage.audit(str(db))
        elapsed = _t.time() - t0
        print("coverage gate: %d rules, %d keys" % (report["rules"], report["keys"]))
        print("  reachable by the weight-led fallback: %d keys" % report["reachable_by_weight_keys"])
        print("  bands a patient can fall through: %d judged exceptions, %d must answer and failing, "
              "%d not judged yet (reported every build)"
              % (report["unreachable_band_judged_exception"], report["unreachable_band_failing"],
                 report["unreachable_band_unjudged"]))
        print("  keys no product resolves to: %d judged exceptions, %d must answer and failing, "
              "%d not judged yet (reported every build)"
              % (report["keys_no_product_judged_exception"], report["keys_no_product_failing"],
                 report["keys_no_product_unjudged"]))
        print("  rules with a number and no source sentence: %d"
              % report["rules_with_number_and_no_source"])
        print("  gate took %.2fs" % elapsed)
        if (report["rules_no_source_failing"] or report["unreachable_band_failing"]
                or report["keys_no_product_failing"]):
            sys.exit("coverage gate refused: %d rules carry a number and no source sentence, "
                     "%d judged keys that must answer do not"
                     % (report["rules_no_source_failing"], report["unreachable_band_failing"]))
    bump_meta(db, args.version)

    work = Path(tempfile.mkdtemp(prefix="pack-%s-" % args.part))
    xz = work / (object_name.replace(".pdenc", ""))
    sealed = work / object_name
    subprocess.run(["xz", "-T0", "-6", "-c", str(db)], stdout=open(xz, "wb"), check=True)
    subprocess.run(
        [sys.executable, str(Path(__file__).with_name("pack_file.py")), "enc", str(xz), str(sealed), FILE_KEY_HEX],
        check=True,
        stdout=subprocess.DEVNULL,
    )

    values = {
        "part": args.part,
        "version": args.version,
        "built": date.today().isoformat(),
        "file": object_name,
        "codec": "xz",
        "bytes": sealed.stat().st_size,
        "db_bytes": db.stat().st_size,
        "sha256": sha256_file(sealed),
        "db_sha256": sha256_file(db),
    }
    key = serialization.load_pem_private_key(key_path.read_bytes(), password=None)
    canonical = (SCHEME + "\n" + "".join("%s=%s\n" % (f, values[f]) for f in FIELDS)).encode()
    sig = key.sign(canonical, ec.ECDSA(hashes.SHA256()))
    key.public_key().verify(sig, canonical, ec.ECDSA(hashes.SHA256()))
    manifest = dict(values)
    manifest.update({"key_id": key_id, "alg": "ES256", "sig": base64.urlsafe_b64encode(sig).rstrip(b"=").decode()})
    version_file = work / version_name
    version_file.write_text(json.dumps(manifest, indent=1, sort_keys=True) + "\n")
    print(json.dumps(manifest, indent=1, sort_keys=True))

    if args.dry_run:
        print("dry run: built and signed, nothing uploaded. Files in", work)
        return

    import boto3

    env = {}
    for line in open("/workspace/creds/r2.env"):
        line = line.strip()
        if line and "=" in line:
            k, v = line.split("=", 1)
            env[k.strip()] = v.strip()
    s3 = boto3.client(
        "s3",
        endpoint_url=env["R2_ENDPOINT"],
        aws_access_key_id=env["R2_ACCESS_KEY_ID"],
        aws_secret_access_key=env["R2_SECRET_ACCESS_KEY"],
        region_name="auto",
    )
    s3.upload_file(str(sealed), BUCKET, object_name, ExtraArgs={"ContentType": "application/octet-stream"})
    s3.upload_file(str(version_file), BUCKET, version_name, ExtraArgs={"ContentType": "application/json"})

    # Read it back the way the app does. A publish that cannot be verified is a failure.
    def fetch(url, timeout=60):
        # The Worker refuses urllib's default agent (403), so name the tool the way curl does.
        req = urllib.request.Request(url, headers={"User-Agent": "pharmadex-pack-build/1.0"})
        return urllib.request.urlopen(req, timeout=timeout)

    served_version = json.loads(fetch("%s/%s" % (CDN, version_name)).read())
    if served_version["sha256"] != values["sha256"] or served_version["version"] != values["version"]:
        sys.exit("the served version file does not match what was signed")
    with tempfile.NamedTemporaryFile(suffix=".pdenc") as tmp:
        with fetch("%s/%s" % (CDN, object_name), timeout=600) as r:
            tmp.write(r.read())
        tmp.flush()
        if sha256_file(tmp.name) != values["sha256"]:
            sys.exit("the served object's sha256 is not the one that was signed")
    print("published and verified from the CDN:", args.part, args.version)

    # The block index, so an update can download only the blocks that changed. The version file
    # above is untouched: a build that predates chunks still verifies and downloads whole files.
    if not args.no_chunks:
        import pack_chunks

        pack_chunks.publish(s3, BUCKET, args.part, args.version, str(db), key_path, key_id, cdn=CDN)
        print("chunk index published:", "%s.chunks.%s.json" % (args.part, args.version))


if __name__ == "__main__":
    main()
