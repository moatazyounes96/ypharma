#!/usr/bin/env python3
"""Recreate the search pack's product_fts: the ingredient column, and the trigram shape the near
stage needs.

Two things about this index were wrong, and both were invisible from the app:

1. It carried only name_key and name_key_ar, so an ingredient that is in no product name -
   "clavulanic", "trimethoprim" - answered nothing from the search box, however complete the card's
   ingredient line was. The text was always in search_row.ing_key; it was not indexed.
2. It used the unicode61 word tokenizer, so a misspelling was simply a different word and nothing
   could match it approximately. The app's near stage asks for the index one three-character run of
   the query at a time and then measures the edit distance itself - that only works when the index
   can answer a substring, which is what the trigram tokenizer does.

Nothing in this repository created product_fts before this script (ci/normalize_search_order.py only
rebuilds an existing one), so a rebuild from an older definition would silently drop both. Run this
on a search db before ci/build_pack.py:

    python3 ci/rebuild_search_fts.py <search.db>                 # trigram, the shape the app wants
    python3 ci/build_pack.py search <search.db> <version>

--tokenize word keeps the old word tokenizer, for a pack built against an app that has not learned
to send substrings yet.

Cost measured on the 27 Dec 2026 pack (96,745 rows), against the 84,328,448 db / 15,920,528 sealed
that was live before the trigram shape: db 107,667,456 (+23,339,008), sealed 25,036,276 (+9,115,748).
"""
import os
import sqlite3
import sys

COLUMNS = ("name_key", "name_key_ar", "ing_key")
WORD = "unicode61 remove_diacritics 2"
TRIGRAM = "trigram"

# An ingredient word that is in no product name, a second one, and two plain names.
#
# 28 Dec 2026: the plain-name check used to assert an exact row count (16 each) taken from the 27 Dec
# pack. That fails the moment the catalogue grows - the 28 Dec import carries 107,745 products and
# "panadol" legitimately answers 23 - and an exact count says nothing about whether the index holds
# the products the catalogue holds. So the number is now a floor (never fewer than the 27 Dec pack
# answered) and the real check is against the catalogue itself: every row whose name contains the
# word must come back from the index. A product the index cannot answer is what this is guarding
# against, and that check gets stricter as the catalogue grows, not looser.
INGREDIENT_QUERIES = ("clavulanic", "trimethoprim")
NAME_QUERIES = {"panadol": 16, "augmentin": 16}

# Misspellings the near stage has to reach. Each is (query, a product id it must find).
TYPO_QUERIES = (
    ("اوجمنتن", "PD-MED-21241"),
    ("اوجمنتيو", "PD-MED-21241"),
    ("اوجمنتينن", "PD-MED-21241"),
    ("باراسيتاموول", "PD-MED-05885"),
    ("augmentn", "PD-MED-01034"),
    ("paracetmol", "PD-MED-05885"),
)


def create(db, tokenize):
    db.execute("DROP TABLE IF EXISTS product_fts")
    db.execute(
        "CREATE VIRTUAL TABLE product_fts USING fts5(%s, content='search_row', content_rowid='rowid', "
        "tokenize='%s')" % (", ".join(COLUMNS), tokenize)
    )
    db.execute(
        "INSERT INTO product_fts(rowid, %s) SELECT rowid, %s FROM search_row"
        % (", ".join(COLUMNS), ", ".join(COLUMNS))
    )
    db.execute("INSERT INTO product_fts(product_fts) VALUES('optimize')")


def count(db, query):
    return db.execute("SELECT COUNT(*) FROM product_fts WHERE product_fts MATCH ?", (query,)).fetchone()[0]


def edit_distance(a, b, cap=3):
    if abs(len(a) - len(b)) > cap:
        return 99
    prev = list(range(len(b) + 1))
    for i, ca in enumerate(a, 1):
        cur = [i] + [0] * len(b)
        for j, cb in enumerate(b, 1):
            cur[j] = min(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + (ca != cb))
        prev = cur
    return prev[-1]


def near_rows(db, query, dept=None):
    """What the app's near stage does: three-character runs from the index, then edit distance <= 2."""
    runs = [query[i:i + 3] for i in range(len(query) - 2)][:6]
    seen = {}
    for run in runs:
        for pd, nk, nka in db.execute(
            "SELECT s.pd_med, s.name_key, s.name_key_ar FROM product_fts f "
            "JOIN search_row s ON s.rowid = f.rowid WHERE product_fts MATCH ? LIMIT 4000",
            ('"%s"' % run,),
        ):
            if pd in seen:
                continue
            best = 0
            for w in ((nk or "") + " " + (nka or "")).split(" "):
                if len(w) < 4 or abs(len(w) - len(query)) > 2:
                    continue
                d = edit_distance(query, w)
                if d <= 2 and (best == 0 or d < best):
                    best = d
            if best:
                seen[pd] = best
    return sorted((d, pd) for pd, d in seen.items())


def main(path, tokenize):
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
    before = {}
    if db.execute("SELECT name FROM sqlite_master WHERE name='product_fts'").fetchone():
        for q in INGREDIENT_QUERIES:
            before[q] = count(db, q)

    create(db, tokenize)
    db.commit()
    db.execute("VACUUM")
    db.commit()

    indexed = db.execute("SELECT COUNT(*) FROM product_fts").fetchone()[0]
    print("search_row %d rows, product_fts %d rows, columns %s, tokenize %s"
          % (rows, indexed, ", ".join(COLUMNS), tokenize))
    if indexed != rows:
        sys.exit("the index holds %d rows but search_row holds %d" % (indexed, rows))

    failed = []
    for q in INGREDIENT_QUERIES:
        n = count(db, q)
        was = before.get(q)
        print("  ingredient %-16s %6d rows (was %s)" % (q, n, was))
        if n == 0:
            failed.append(q)
    for q, floor in NAME_QUERIES.items():
        n = count(db, q)
        answered = {r[0] for r in db.execute(
            "SELECT s.pd_med FROM product_fts f JOIN search_row s ON s.rowid = f.rowid "
            "WHERE product_fts MATCH ?", (q,))}
        in_catalogue = {r[0] for r in db.execute(
            "SELECT pd_med FROM search_row WHERE IFNULL(name_key,'') LIKE ? "
            "OR IFNULL(name_key_ar,'') LIKE ?", ('%' + q + '%', '%' + q + '%'))}
        missing = sorted(in_catalogue - answered)
        print("  name       %-16s %6d rows (floor %d, catalogue has %d carrying the word)"
              % (q, n, floor, len(in_catalogue)))
        if n < floor:
            failed.append("%s (%d rows, the 27 Dec pack answered %d)" % (q, n, floor))
        if missing:
            failed.append("%s: %d product(s) carry the word and the index does not answer them (%s)"
                          % (q, len(missing), ", ".join(missing[:5])))

    if tokenize == TRIGRAM:
        for q, must in TYPO_QUERIES:
            found = near_rows(db, q)
            ids = [pd for _, pd in found[:4]]
            print("  typo       %-16s %6d near rows, closest %s" % (q, len(found), ", ".join(ids)))
            if must not in [pd for _, pd in found]:
                failed.append("typo %s does not reach %s" % (q, must))
    else:
        print("  word tokenizer: misspellings are left to the app's first-letter fallback")

    if failed:
        sys.exit("the rebuilt index does not answer: %s" % "; ".join(failed))
    print("db bytes", os.path.getsize(path))


if __name__ == "__main__":
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    tokenize = WORD if "--tokenize" in sys.argv and "word" in sys.argv else TRIGRAM
    if len(args) != 1:
        sys.exit(__doc__)
    main(args[0], tokenize)
