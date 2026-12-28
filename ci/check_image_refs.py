#!/usr/bin/env python3
"""Every photo in the images pack must belong to a product the catalogue carries.

A photo whose product code is not in the catalogue can never be shown: no card, no product page and
no search result can reach it. It is dead weight in a pack the phone downloads. This check makes that
visible and, wired into ci/build_pack.py, stops an images build that would ship one.

    python3 ci/check_image_refs.py <images.db> <medicines.db>     # exit 1 when anything dangles
    python3 ci/check_image_refs.py <images.db> <medicines.db> --list out.csv

28 Dec 2026: the live pack carried 528 such rows, all codes the catalogue import retired. They are
reported here, not deleted - deleting a photo is the owner's decision.
"""
import csv
import sqlite3
import sys


def _codes(path, table, column="pd_med"):
    db = sqlite3.connect("file:%s?mode=ro" % path, uri=True)
    try:
        return {r[0] for r in db.execute('SELECT "%s" FROM "%s"' % (column, table))}
    finally:
        db.close()


def count(images_db):
    db = sqlite3.connect("file:%s?mode=ro" % images_db, uri=True)
    try:
        return db.execute("SELECT COUNT(*) FROM product_image").fetchone()[0]
    finally:
        db.close()


def dangling(images_db, catalogue_db):
    """Return [(pd_med, bytes)] for every photo whose product the catalogue does not carry."""
    photos = _codes(images_db, "product_image")
    products = _codes(catalogue_db, "product")
    missing = sorted(photos - products)
    if not missing:
        return []
    db = sqlite3.connect("file:%s?mode=ro" % images_db, uri=True)
    try:
        sizes = dict(db.execute("SELECT pd_med, length(webp) FROM product_image").fetchall())
    finally:
        db.close()
    return [(code, sizes.get(code, 0)) for code in missing]


def main(argv):
    if len(argv) < 3:
        sys.exit(__doc__)
    images_db, catalogue_db = argv[1], argv[2]
    rows = dangling(images_db, catalogue_db)
    total = count(images_db)
    print("photos %d, catalogue products %d, dangling %d"
          % (total, len(_codes(catalogue_db, "product")), len(rows)))
    if "--list" in argv:
        out = argv[argv.index("--list") + 1]
        with open(out, "w", newline="", encoding="utf-8") as fh:
            w = csv.writer(fh)
            w.writerow(["code", "image_bytes"])
            for code, size in rows:
                w.writerow([code, size])
        print("wrote", out)
    for code, size in rows[:10]:
        print("  dangling %s (%d bytes)" % (code, size))
    if rows:
        print("REFUSING: %d photo(s) belong to no product in the catalogue" % len(rows))
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
