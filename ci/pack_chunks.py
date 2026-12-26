#!/usr/bin/env python3
"""Publish a pack's chunk index and its chunks, so an update downloads only what changed.

Why (26 Dec 2026): every pack update re-downloads the whole file - 337 MB for the leaflets. The
owner asked for the missing or changed part only. This module is the pack side of that; the app
side reads it in 1.0.185.

What it writes
--------------
1. The database, cut into fixed 4 MiB blocks. Each block is uploaded once, under a name that is
   its own sha256, so a block that did not change is never uploaded twice and never downloaded
   twice. Blocks are immutable objects: the same key always has the same bytes.
2. `<part>.chunks.<version>.json` - the index for one version: the block size, the block count,
   the database's own sha256 and length, and the sha256 of every block in order. Signed with the
   part's key, ES256 over the same canonical shape the version file uses, so the app can verify
   the block list before it trusts a single byte of it.

Why blocks of the plain database and not of the published file
--------------------------------------------------------------
The published object is xz-compressed and then sealed. One changed page shifts the whole compressed
stream, so a block delta on it saves nothing. The blocks are the plain database; each block object
is served gzip-encoded by the Worker, which recovers most of the transfer, and the app still seals
the assembled file on the phone exactly as it does today.

Each block is stored sealed, in the same PDENC1 shape the whole file already uses and with the same
key the app carries, so a block object is no more readable than the pack is today. The seal's nonce
is derived from the block's own plaintext hash instead of at random: identical content therefore
seals to identical bytes, which is what makes "upload once, dedup everywhere" true.

The version file is untouched by all of this: it keeps its own fields and signature, so a build
that predates chunks keeps verifying and downloading whole files.
"""
import gzip
import hashlib
import json
import os
import struct
import sys

FILE_KEY_HEX = "9730e4fa6456e8ffd80c488ff66340524aa58d7f29f700d47fb6be7fcc598a6f"
MAGIC = b"PDENC1"

CHUNK = 4 * 1024 * 1024
SCHEME = "pd-chunk-index-v1"
FIELDS = ["part", "version", "chunk_size", "chunk_count", "db_bytes", "db_sha256", "encoding", "chunks"]
# v2 adds each block's own sealed size, so the app can say exactly how many bytes an update will
# download before it starts, and move its bar in that same number instead of in database bytes.
SCHEME2 = "pd-chunk-index-v2"
FIELDS2 = FIELDS + ["chunk_sizes"]


def sha256_bytes(b):
    return hashlib.sha256(b).hexdigest()


def seal_block(plain):
    """One PDENC1 block, sealed with the app's file key and a nonce taken from the plaintext hash.

    Same header and AES-256-GCM body shape as ci/pack_file.py, which the app already reads. The
    nonce is deterministic on purpose: the same block must seal to the same bytes, or an unchanged
    block would look new on every build and chunked delivery would save nothing.
    """
    from cryptography.hazmat.primitives.ciphers.aead import AESGCM

    key = bytes.fromhex(FILE_KEY_HEX)
    nonce = hashlib.sha256(plain).digest()[:12]
    # Compress first, then seal: a sealed block is ciphertext and compresses no further, so the other
    # order would put six times the pack's size on the wire for a first, block-only download. The app
    # unseals and then inflates, and checks the result against the block's own hash.
    packed = gzip.compress(plain, 6)
    header = MAGIC + bytes([1, 1]) + nonce + struct.pack(">Q", len(packed))
    return header + AESGCM(key).encrypt(nonce, packed, None)


def chunk_list(db_path, size=CHUNK):
    """(sha256, length) for every block of the file, in order."""
    out = []
    with open(db_path, "rb") as f:
        while True:
            block = f.read(size)
            if not block:
                break
            out.append((sha256_bytes(block), len(block)))
    return out


def index_values(part, version, db_path, chunks, size=CHUNK):
    return {
        "part": part,
        "version": version,
        "chunk_size": size,
        "chunk_count": len(chunks),
        "db_bytes": os.path.getsize(db_path),
        "db_sha256": sha256_file(db_path),
        "encoding": "sealed+gzip",
        "chunks": ",".join(h for h, _ in chunks),
    }


def sha256_file(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for block in iter(lambda: f.read(1 << 20), b""):
            h.update(block)
    return h.hexdigest()


def canonical(values):
    return (SCHEME + "\n" + "".join("%s=%s\n" % (f, values[f]) for f in FIELDS)).encode()


def signed_doc(values, key_path, key_id, scheme=SCHEME, fields=None):
    from cryptography.hazmat.primitives import hashes, serialization
    from cryptography.hazmat.primitives.asymmetric import ec

    fields = fields or FIELDS
    key = serialization.load_pem_private_key(key_path.read_bytes(), password=None)
    body = (scheme + "\n" + "".join("%s=%s\n" % (f, values[f]) for f in fields)).encode()
    sig = key.sign(body, ec.ECDSA(hashes.SHA256()))
    key.public_key().verify(sig, body, ec.ECDSA(hashes.SHA256()))
    doc = dict(values)
    doc.update({
        "key_id": key_id,
        "alg": "ES256",
        "sig": __import__("base64").urlsafe_b64encode(sig).rstrip(b"=").decode(),
    })
    return doc


def signed_index(values, key_path, key_id):
    return signed_doc(values, key_path, key_id)


def publish(s3, bucket, part, version, db_path, key_path, key_id, cdn=None, dry_run=False, log=print):
    """Upload the blocks this pack needs that the bucket does not already hold, then the index.

    Returns a summary dict: block count, how many were already there, how many were uploaded,
    bytes uploaded and the index key.
    """
    chunks = chunk_list(db_path)
    values = index_values(part, version, db_path, chunks)
    doc = signed_index(values, key_path, key_id)
    index_key = "%s.chunks.%s.json" % (part, version)

    have, missing = 0, []
    if dry_run:
        # Without the bucket we cannot know what is already there; report the worst case.
        missing = list(chunks)
    else:
        for h, _n in chunks:
            key = "chunks/%s" % h
            try:
                s3.head_object(Bucket=bucket, Key=key)
                have += 1
            except Exception:
                missing.append((h, _n))

    uploaded = 0
    uploaded_bytes = 0
    index_key_v2 = None
    wire_bytes = None
    if not dry_run:
        # Read the file once, in order, uploading only the blocks the bucket does not hold.
        wanted = {h for h, _ in missing}
        with open(db_path, "rb") as f:
            while True:
                block = f.read(CHUNK)
                if not block:
                    break
                h = sha256_bytes(block)
                if h in wanted:
                    s3.put_object(Bucket=bucket, Key="chunks/%s" % h, Body=seal_block(block),
                                  ContentType="application/octet-stream")
                    uploaded += 1
                    uploaded_bytes += len(block)
                    wanted.discard(h)
        s3.put_object(Bucket=bucket, Key=index_key,
                      Body=(json.dumps(doc, indent=1, sort_keys=True) + "\n").encode(),
                      ContentType="application/json")

        # The same index again, v2: every block's sealed size, so the app can quote the exact
        # number of bytes an update will pull and move its bar in that number. A build that only
        # knows v1 keeps reading the v1 index above, unchanged.
        sizes = []
        for h, _n in chunks:
            sizes.append(int(s3.head_object(Bucket=bucket, Key="chunks/%s" % h)["ContentLength"]))
        values2 = dict(values)
        values2["chunk_sizes"] = ",".join(str(n) for n in sizes)
        doc2 = signed_doc(values2, key_path, key_id, SCHEME2, FIELDS2)
        s3.put_object(Bucket=bucket, Key="%s.chunks2.%s.json" % (part, version),
                      Body=(json.dumps(doc2, indent=1, sort_keys=True) + "\n").encode(),
                      ContentType="application/json")
        index_key_v2 = "%s.chunks2.%s.json" % (part, version)
        wire_bytes = sum(sizes)

    summary = {
        "part": part,
        "version": version,
        "chunk_size": CHUNK,
        "chunk_count": len(chunks),
        "chunks_already_there": have,
        "chunks_uploaded": uploaded,
        "bytes_uploaded": uploaded_bytes,
        "index_key": index_key,
        "index_key_v2": index_key_v2,
        "wire_bytes": wire_bytes,
        "db_sha256": values["db_sha256"],
        "dry_run": dry_run,
    }
    log(json.dumps(summary, indent=1, sort_keys=True))
    return summary


if __name__ == "__main__":
    # CLI for a one-off re-index: python3 ci/pack_chunks.py <part> <db> <version> <key_id> [--dry-run]
    import argparse
    from pathlib import Path

    ap = argparse.ArgumentParser()
    ap.add_argument("part")
    ap.add_argument("db")
    ap.add_argument("version", type=int)
    ap.add_argument("key_id")
    ap.add_argument("--key-dir", default="/workspace/keys")
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args()
    key_file = Path(a.key_dir) / (a.key_id + ".private.pem")
    if not key_file.is_file():
        sys.exit("missing signing key %s" % key_file)
    if a.dry_run:
        publish(None, "ypharma-leaflet", a.part, a.version, a.db, key_file, a.key_id, dry_run=True)
    else:
        import boto3

        env = {}
        for line in open("/workspace/creds/r2.env"):
            line = line.strip()
            if line and "=" in line:
                k, v = line.split("=", 1)
                env[k.strip()] = v.strip()
        s3 = boto3.client("s3", endpoint_url=env["R2_ENDPOINT"],
                          aws_access_key_id=env["R2_ACCESS_KEY_ID"],
                          aws_secret_access_key=env["R2_SECRET_ACCESS_KEY"], region_name="auto")
        publish(s3, env.get("R2_BUCKET", "ypharma-leaflet"), a.part, a.version, a.db, key_file, a.key_id)
