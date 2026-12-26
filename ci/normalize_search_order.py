#!/usr/bin/env python3
"""Rewrite the search pack in a canonical order so two builds of the same data are the same file.

Why (26 Dec 2026): with chunked delivery, an update downloads only the 4 MiB blocks that changed.
The search pack measured 18 of 18 blocks changed between two builds that differed by 537 rows,
because rows are inserted in whatever order the build produced them, so every page holds different
rows. Ordering the rows by product code - keeping every value, row_no included, exactly as it was -
makes the same data land on the same pages, and an unchanged row then costs nothing to keep.

    python3 ci/normalize_search_order.py <in.db> <out.db>

Nothing about the content changes: same rows, same columns, same row_no. Only the order they sit in,
the free space the file carries, and the full-text index that follows the rows.
"""
import os
import shutil
import sqlite3
import sys


def main(argv):
    if len(argv) < 3:
        print(__doc__)
        return 2
    src, dst = argv[1], argv[2]
    if os.path.exists(dst):
        os.remove(dst)
    shutil.copyfile(src, dst)

    db = sqlite3.connect(dst)
    tables = [r[0] for r in db.execute("SELECT name FROM sqlite_master WHERE type='table'")]
    if "search_row" not in tables:
        print("no search_row in", src, "- tables:", tables)
        return 1
    cols = [r[1] for r in db.execute("PRAGMA table_info(search_row)")]
    before = db.execute("SELECT COUNT(*) FROM search_row").fetchone()[0]
    rows = db.execute("SELECT %s FROM search_row ORDER BY pd_med" % ", ".join(cols)).fetchall()
    if len(rows) != before:
        print("read %d of %d rows" % (len(rows), before))
        return 1

    db.execute("PRAGMA journal_mode=OFF")
    db.execute("PRAGMA synchronous=OFF")
    db.execute("DELETE FROM search_row")
    db.executemany(
        "INSERT INTO search_row (%s) VALUES (%s)" % (", ".join(cols), ", ".join("?" * len(cols))),
        rows,
    )
    # The full-text table is external-content over search_row rowids, so it has to follow the rows.
    has_fts = any(t == "product_fts" for t in tables)
    if has_fts:
        db.execute("INSERT INTO product_fts(product_fts) VALUES('rebuild')")
    db.commit()
    db.execute("VACUUM")
    db.commit()

    db.close()

    # SQLite stamps a change counter and a "version valid for" number into the first page on every
    # write, which would keep one block different on every build even when no row changed. Both are
    # set to the same fixed value here: the pack is published read-only and never carries a journal,
    # so nothing reads them for correctness.
    with open(dst, "r+b") as f:
        head = f.read(100)
        if head[:16] != b"SQLite format 3\x00":
            print("not a SQLite file:", dst)
            return 1
        # 24: file change counter, 40: schema cookie, 92: version-valid-for. VACUUM bumps the schema
        # cookie by one on every run, which is the last byte that kept one block different.
        for off in (24, 40, 92):
            f.seek(off)
            f.write((1).to_bytes(4, "big"))
        f.flush()
        os.fsync(f.fileno())

    db = sqlite3.connect(dst)
    after = db.execute("SELECT COUNT(*) FROM search_row").fetchone()[0]
    mismatch = 0
    for row in rows[:200]:
        got = db.execute(
            "SELECT %s FROM search_row WHERE pd_med = ?" % ", ".join(cols),
            (row[cols.index("pd_med")],),
        ).fetchone()
        if got != row:
            mismatch += 1
    fts_ok = None
    if has_fts:
        try:
            n = db.execute("SELECT COUNT(*) FROM product_fts WHERE product_fts MATCH ?", ("panadol*",)).fetchone()[0]
            fts_ok = n
        except Exception as e:  # noqa: BLE001 - reported, not swallowed
            fts_ok = "error: %s" % e
    print("rows %d -> %d, spot-check mismatches %d, fts hits for panadol* %s, wrote %s"
          % (before, after, mismatch, fts_ok, dst))
    db.close()
    return 0 if mismatch == 0 and before == after else 1


if __name__ == "__main__":
    sys.exit(main(sys.argv))
