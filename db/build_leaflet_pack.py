#!/usr/bin/env python3
"""Build the leaflet pack: the third local file, the one that holds the leaflet text.

    ./db/build_leaflet_pack.py <dir-of-merged-csvs> <out-dir> [version]

Reads the 163 `merged_NNNNN-NNNNN.csv` shards and writes `leaflet.v1.db` plus
`leaflet.version.txt`. One row per product, holding that product's sections in both languages as a
single zlib blob:

    leaflet(product_id TEXT PRIMARY KEY, blob BLOB)
    blob = zlib( "section\\x1f lang \\x1f text"  joined by "\\x1e" )

Why blobs and not a plain text table
------------------------------------
Measured on the 2026-12-14 data:

| form | on disk | gzip -9 (what the phone downloads) | read one product |
| --- | ---: | ---: | ---: |
| plain rows (product_id, section, lang, text) | 1.14 GiB | 297.3 MiB | 0.04 ms |
| per-product zlib blob (this file) | 317.8 MiB | 301.5 MiB | 0.11 ms |

The download is the same within 4 MiB, the phone holds a third as much, and a leaflet read costs
about 0.07 ms more on a desktop: a phone pays a multiple of that and it is still far below one
frame. The blob is the size of one product's leaflet (mean 4.6 KB, largest 103 KB), so a read
inflates one product and never the file.

Both languages live in the same blob on purpose: the language switch must not be a second read or
a second download.
"""
import csv
import glob
import os
import sqlite3
import sys
import zlib

SECTIONS = [
    "indications", "contraindications", "dosage", "warnings", "driving_machines",
    "pregnancy", "side_effects", "interactions", "overdose", "storage", "claims",
    "description", "pharmacology",
]
LANGS = ("ar", "en")


def main(argv):
    if len(argv) < 3:
        print(__doc__)
        return 2
    src_dir, out_dir = argv[1], argv[2]
    version = argv[3] if len(argv) > 3 else "2026121401"
    files = sorted(glob.glob(os.path.join(src_dir, "merged_*.csv")))
    if not files:
        print("no merged_*.csv in", src_dir)
        return 1

    out = os.path.join(out_dir, "leaflet.v1.db")
    if os.path.exists(out):
        os.remove(out)
    db = sqlite3.connect(out)
    db.execute("PRAGMA journal_mode=OFF")
    db.execute("PRAGMA synchronous=OFF")
    db.execute("CREATE TABLE leaflet (product_id TEXT PRIMARY KEY, blob BLOB)")
    db.execute("CREATE TABLE build_info (key TEXT PRIMARY KEY, value TEXT)")

    cells = 0
    products = 0
    batch = []
    for path in files:
        with open(path, newline="", encoding="utf-8") as fh:
            for row in csv.DictReader(fh):
                pid = (row.get("product_id") or "").strip()
                if not pid:
                    continue
                parts = []
                for section in SECTIONS:
                    for lang in LANGS:
                        text = (row.get(f"{section}_{lang}") or "").strip()
                        if text:
                            parts.append(f"{section}\x1f{lang}\x1f{text}")
                            cells += 1
                if not parts:
                    # A product with no leaflet text gets no row: a reader can tell "no leaflet"
                    # from "empty leaflet", and the pack stays the size of the text it holds.
                    continue
                batch.append((pid, zlib.compress("\x1e".join(parts).encode("utf-8"), 9)))
                products += 1
                if len(batch) >= 2000:
                    db.executemany("INSERT INTO leaflet VALUES (?,?)", batch)
                    batch.clear()
    if batch:
        db.executemany("INSERT INTO leaflet VALUES (?,?)", batch)

    db.executemany("INSERT INTO build_info VALUES (?,?)", [
        ("format", "pd-leaflet"),
        ("format_version", "1"),
        ("version", version),
        ("products", str(products)),
        ("cells", str(cells)),
        ("sections", ",".join(SECTIONS)),
        ("encoding", "zlib per product; section\\x1f lang \\x1f text joined by \\x1e"),
    ])
    db.commit()
    db.execute("VACUUM")
    db.commit()
    db.close()

    size = os.path.getsize(out)
    print(f"products {products} cells {cells}")
    print(f"db_bytes {size}")
    print("next: gzip -9 the file and write its version file, sha256 over the gzip")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
