#!/usr/bin/env python3
"""Sign one catalogue file for the pharmadex app.

This is the release-side half of the check the app runs (CatalogueManifest.kt). It reads the file,
hashes the compressed bytes and the unpacked database, writes the field list the app rebuilds, signs
it, and prints the version-file JSON that goes beside the file.

The private key is deliberately not created here. It belongs in an HSM/KMS or an encrypted offline
signing machine, and only the release owner signs with it. Run this with --key pointing at the key you
control, or with --generate only to make a throwaway pair for testing.

    ./sign-manifest.py --part static --file catalogue-static.v1.db.xz --db static.db \\
        --version 2026121401 --built 2026-12-14 --key pharmadex-db-2026a --alg ES256 \\
        --private-key release-key.pem --out catalogue-static.version.txt

The output is the version file the app already downloads: the same fields as before (version, bytes,
db_bytes, sha256, built, file, codec) plus key_id, alg and sig. An older app ignores the three new
fields and keeps working on the hash, which is why this can ship before the app that verifies it.
"""
import argparse, base64, hashlib, json, sys
from pathlib import Path

from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import ec, ed25519

FIELDS = ["part", "version", "built", "file", "codec", "bytes", "db_bytes", "sha256", "db_sha256"]
SCHEME = "pd-db-manifest-v1"


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for block in iter(lambda: f.read(1 << 20), b""):
            h.update(block)
    return h.hexdigest()


def canonical(values: dict) -> bytes:
    """The bytes that get signed: scheme line, then the fields in this order, one per line."""
    body = "".join(f"{f}={values[f]}\n" for f in FIELDS)
    return (SCHEME + "\n" + body).encode("utf-8")


def b64url(raw: bytes) -> str:
    return base64.urlsafe_b64encode(raw).rstrip(b"=").decode("ascii")


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--part", required=True, choices=["static", "changing", "leaflet"])
    ap.add_argument("--file", required=True, type=Path, help="the compressed file that is served")
    ap.add_argument("--db", required=True, type=Path, help="the unpacked database it becomes")
    ap.add_argument("--version", required=True, type=int)
    ap.add_argument("--built", required=True, help="build date, YYYY-MM-DD")
    ap.add_argument("--codec", default=None, help="xz or gzip; taken from the file name when omitted")
    ap.add_argument("--key", required=True, help="key id the app pins, e.g. pharmadex-db-2026a")
    ap.add_argument("--alg", default="ES256", choices=["ES256", "Ed25519"])
    ap.add_argument("--private-key", type=Path, help="PEM private key; without it, only the unsigned fields are printed")
    ap.add_argument("--generate", type=Path, help="write a throwaway private key here and use it (testing only)")
    ap.add_argument("--out", type=Path, help="write the version file here")
    args = ap.parse_args()

    codec = args.codec or ("gzip" if args.file.name.endswith(".gz") else "xz")
    values = {
        "part": args.part,
        "version": args.version,
        "built": args.built,
        "file": args.file.name,
        "codec": codec,
        "bytes": args.file.stat().st_size,
        "db_bytes": args.db.stat().st_size,
        "sha256": sha256_file(args.file),
        "db_sha256": sha256_file(args.db),
    }

    manifest = dict(values, key_id=args.key, alg=args.alg)
    # Include informational row counts from the unpacked SQLite file (outside signed FIELDS for v1 compatibility).
    try:
        import sqlite3
        con = sqlite3.connect(str(args.db))
        try:
            cur = con.cursor()
            if args.part == "static":
                manifest["products"] = cur.execute("SELECT count(*) FROM product").fetchone()[0]
            elif args.part == "changing":
                manifest["pairs"] = cur.execute("SELECT count(*) FROM interaction_pair").fetchone()[0]
                manifest["dose_rules"] = cur.execute("SELECT count(*) FROM dose_rule").fetchone()[0]
        finally:
            con.close()
    except Exception:
        pass

    if args.generate:
        key = ed25519.Ed25519PrivateKey.generate() if args.alg == "Ed25519" else ec.generate_private_key(ec.SECP256R1())
        args.generate.write_bytes(key.private_bytes(
            serialization.Encoding.PEM, serialization.PrivateFormat.PKCS8, serialization.NoEncryption()))
        args.generate.chmod(0o600)
        print(f"wrote a throwaway {args.alg} key to {args.generate}; it is for testing, not for release", file=sys.stderr)
        args.private_key = args.generate

    if args.private_key:
        key = serialization.load_pem_private_key(args.private_key.read_bytes(), password=None)
        signed = canonical(values)
        if args.alg == "Ed25519":
            sig = key.sign(signed)
        else:
            sig = key.sign(signed, ec.ECDSA(hashes.SHA256()))
        manifest["sig"] = b64url(sig)

    text = json.dumps(manifest, separators=(",", ":"), sort_keys=True)
    if args.out:
        args.out.write_text(json.dumps(manifest, indent=1, sort_keys=True) + "\n")
    print(text)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
