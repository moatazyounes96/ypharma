#!/usr/bin/env python3
"""Recreate the search pack's product_fts with the ingredient column in it.

The search box reads ingredients through product_fts: the app's ingredient stage joins product_fts
and matches there. Until 27 Dec 2026 that index carried only name_key and name_key_ar, so an
ingredient that is not in a product's name - "clavulanic", "trimethoprim", "lumefantrine" - answered
nothing at all, however complete the card's ingredient line was. The ingredient text was always in
search_row.ing_key; it simply was not indexed.

Nothing in this repository created product_fts before this script (ci/normalize_search_order.py only
rebuilds an existing one), so a rebuild from an older definition would silently drop the column and
put the defect back. Run this on a search db before ci/build_pack.py:

    python3 ci/rebuild_search_fts.py <search.db>
    python3 ci/build_pack.py search <search.db> <version>

It is idempotent: running it on a pack that already has the column rebuilds the same index.

Cost measured on the 27 Dec 2026 pack (96,745 rows): db +1,073,152 bytes, sealed +389,696 bytes.
"""
import os
import sqlite3
import sys

COLUMNS = ("name_key", "name_key_ar", "ing_key")
TOKENIZE = "unicode61 remove_diacritics 2"

# A query of each kind: an ingredient word that is in no product name, a second one, two words in
# the order a leaflet prints them, and two plain names that must keep answering as they did.
INGREDIENT_QUERIES = ("clavulanic", "trimethoprim", "acid clavulanic")
NAME_QUERIES = ("panadol", "augmentin")


def create(db):
    db.execute("DROP TABLE IF EXISTS product_fts")
    db.execute(
        "CREATE VIRTUAL TABLE product_fts USING fts5(%s, content='search_row', content_rowid='rowid', "
        "tokenize=\"%s\")" % (", ".join(COLUMNS), TOKENIZE)
    )
    db.execute(
        "INSERT INTO product_fts(rowid, %s) SELECT rowid, %s FROM search_row"
        % (", ".join(COLUMNS), ", ".join(COLUMNS))
    )
    db.execute("INSERT INTO product_fts(product_fts) VALUES('optimize')")


def count(db, query):
    return db.execute("SELECT COUNT(*) FROM product_fts WHERE product_fts MATCH ?", (query,)).fetchone()[0]


def ids(db, query, limit=6):
    return [
        r[0]
        for r in db.execute(
            "SELECT s.pd_med FROM product_fts f JOIN search_row s ON s.rowid = f.rowid "
            "WHERE product_fts MATCH ? ORDER BY s.pd_med LIMIT %d" % limit,
            (query,),
        )
    ]


def main(path):
    if not os.path.exists(path):
        sys.exit("no such db: %s" % path)
    db = sqlite3.connect(path)
    db.execute("PRAGMA journal_mode=OFF")
    db.execute("PRAGMA synchronous=OFF")

    columns = [r[1] for r in db.execute("PRAGMA table_info(search_row)")]
    missing = [c for c in COLUMNS if c not in columns]
    if missing:
        sys.exit("search_row has no %s column, so the index cannot carry it" % ", ".join(missing))

    rows = db.execute("SELECT COUNT(*) FROM search_row").fetchone()[0]
    before = count(db, INGREDIENT_QUERIES[0]) if "product_fts" in [
        r[0] for r in db.execute("SELECT name FROM sqlite_master WHERE name='product_fts'")
    ] else None
    create(db)
    db.commit()
    db.execute("VACUUM")
    db.commit()

    indexed = db.execute("SELECT COUNT(*) FROM product_fts").fetchone()[0]
    print("search_row %d rows, product_fts %d rows, columns %s" % (rows, indexed, ", ".join(COLUMNS)))
    if indexed != rows:
        sys.exit("the index holds %d rows but search_row holds %d" % (indexed, rows))

    failed = []
    for q in INGREDIENT_QUERIES:
        n = count(db, q)
        print("  ingredient %-18s %6d rows  %s" % (q, n, ", ".join(ids(db, q))))
        if n == 0:
            failed.append(q)
    for q in NAME_QUERIES:
        print("  name       %-18s %6d rows" % (q, count(db, q)))
    if before is not None:
        print("  '%s' before this rebuild: %d rows" % (INGREDIENT_QUERIES[0], before))
    if failed:
        sys.exit("these queries still answer nothing: %s" % ", ".join(failed))
    print("db bytes", os.path.getsize(path))


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    main(sys.argv[1])
