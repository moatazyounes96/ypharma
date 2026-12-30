#!/usr/bin/env python3
"""Write the plain blocks an earlier published index names into a directory, named by their hash.

Why (30 Dec 2026): the pack-cache proof has to start from the state the owner described - a phone
that already holds the PREVIOUS pack - and the previous sealed file is gone from the CDN the moment
the new one is published. Its blocks are not: block objects are immutable and keyed by their own
sha256, so the old index still names blocks that are still served. This rebuilds the plain blocks
from them, which is exactly what the app keeps in files/chunks/<part>/<hash>.

    python3 tools/seed-old-blocks.py <index-url> <out-dir>

Every block is opened with the app's own file key and inflated, then checked against the hash the
index names; a block that does not match is a failure, never a seed.
"""
import base64
import gzip
import hashlib
import json
import os
import struct
import sys
import urllib.request

FILE_KEY = bytes.fromhex("9730e4fa6456e8ffd80c488ff66340524aa58d7f29f700d47fb6be7fcc598a6f")
UA = {"User-Agent": "pharmadex-pack-build/1.0"}


def get(url):
    return urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=180).read()


def unseal(blob):
    from cryptography.hazmat.primitives.ciphers.aead import AESGCM
    assert blob[:6] == b"PDENC1", blob[:6]
    nonce = blob[8:20]
    n = struct.unpack(">Q", blob[20:28])[0]
    packed = AESGCM(FILE_KEY).decrypt(nonce, blob[28:], None)
    assert len(packed) == n, (len(packed), n)
    return gzip.decompress(packed)


def main(argv):
    index_url, out_dir = argv[1], argv[2]
    base = index_url.rsplit("/", 1)[0]
    doc = json.loads(get(index_url))
    hashes = doc["chunks"].split(",")
    os.makedirs(out_dir, exist_ok=True)
    ok = 0
    for h in hashes:
        path = os.path.join(out_dir, h)
        if os.path.isfile(path):
            ok += 1
            continue
        plain = unseal(get(base + "/chunks/" + h))
        if hashlib.sha256(plain).hexdigest() != h:
            sys.exit("block %s does not match its own hash" % h)
        with open(path, "wb") as fh:
            fh.write(plain)
        ok += 1
    print("seeded %d blocks for %s %s into %s" % (ok, doc["part"], doc["version"], out_dir))


if __name__ == "__main__":
    main(sys.argv)
