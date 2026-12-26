#!/usr/bin/env python3
"""Rewrite the medicines pack with its tables in a canonical order, so the same data is the same file.

Why (26 Dec 2026): with chunked delivery an update downloads only the 4 MiB blocks that changed. The
medicines pack measured 18 of 54 blocks changed for a build that added 537 products, and part of
that is layout rather than content: rows sit in whatever order the build produced them, so an
unrelated change moves rows across pages. Ordering each table by its own key makes a row that did
not change stay where it was.

    python3 ci/normalize_medicines_order.py <in.db> <out.db>

Nothing about the content changes: same rows, same columns, same values. Only the order they sit in,
the free space the file carries, and the three SQLite header counters VACUUM bumps (change counter,
schema cookie, version-valid-for), which are pinned so two builds of the same data are identical.
"""
import os
import re
import shutil
import sqlite3
import sys

# table -> ORDER BY, in the order they are rewritten. The big ones first.
ORDER = [
    ("product", "pd_med"),
    ("search_row", "pd_med"),
    ("product_price", "pd_med"),
    ("product_price_summary", "pd_med"),
    ("product_identifier", "pd_med, scheme, value"),
    ("product_ingredient", "pd_med, position"),
    ("product_pack_price", "pd_med, pack_id"),
    ("classification", "code, cls"),
    ("ingredient", "pd_ing"),
    ("company", "company_id"),
    ("dosage_form", "dosage_form_id"),
    ("department", "department_id"),
    ("product_alias", "pd_med_old"),
    ("home_slide", "sort_order, slide_id"),
]


def rebuild(db, table, order_by):
    row = db.execute("SELECT sql FROM sqlite_master WHERE type='table' AND name=?", (table,)).fetchone()
    if not row or not row[0]:
        return None
    create_sql = row[0]
    cols = [r[1] for r in db.execute("PRAGMA table_info(%s)" % table)]
    before = db.execute("SELECT COUNT(*) FROM %s" % table).fetchone()[0]
    indexes = [r[0] for r in db.execute(
        "SELECT sql FROM sqlite_master WHERE type='index' AND tbl_name=? AND sql IS NOT NULL", (table,))]
    tmp = table + "__ordered"
    db.execute("DROP TABLE IF EXISTS %s" % tmp)
    create_tmp = re.sub(
        r"(CREATE\s+TABLE\s+(?:IF\s+NOT\s+EXISTS\s+)?)([\"']?)" + re.escape(table) + r"\2",
        lambda m: m.group(1) + '"' + tmp + '"',
        create_sql,
        count=1,
        flags=re.I,
    )
    if create_tmp == create_sql:
        raise SystemExit("could not rename %s in its CREATE statement: %s" % (table, create_sql[:80]))
    db.execute(create_tmp)
    db.execute(
        "INSERT INTO %s (%s) SELECT %s FROM %s ORDER BY %s"
        % (tmp, ", ".join('"%s"' % c for c in cols), ", ".join('"%s"' % c for c in cols), table, order_by)
    )
    after = db.execute("SELECT COUNT(*) FROM %s" % tmp).fetchone()[0]
    if before != after:
        raise SystemExit("%s: row count changed %d -> %d" % (table, before, after))
    db.execute("DROP TABLE %s" % table)
    db.execute("ALTER TABLE %s RENAME TO %s" % (tmp, table))
    for sql in indexes:
        db.execute(sql)
    return before


def main(argv):
    if len(argv) < 3:
        print(__doc__)
        return 2
    src, dst = argv[1], argv[2]
    if os.path.exists(dst):
        os.remove(dst)
    shutil.copyfile(src, dst)
    db = sqlite3.connect(dst)
    db.execute("PRAGMA foreign_keys=OFF")
    db.execute("PRAGMA journal_mode=OFF")
    db.execute("PRAGMA synchronous=OFF")
    tables = {r[0] for r in db.execute("SELECT name FROM sqlite_master WHERE type='table'")}
    done = []
    db.execute("BEGIN")
    for table, order_by in ORDER:
        if table not in tables:
            continue
        n = rebuild(db, table, order_by)
        if n is not None:
            done.append((table, n))
    db.commit()
    db.execute("VACUUM")
    db.commit()
    db.close()

    with open(dst, "r+b") as f:
        head = f.read(100)
        if head[:16] != b"SQLite format 3\x00":
            print("not a SQLite file:", dst)
            return 1
        for off in (24, 40, 92):
            f.seek(off)
            f.write((1).to_bytes(4, "big"))
        f.flush()
        os.fsync(f.fileno())

    print("reordered:", ", ".join("%s %d rows" % (t, n) for t, n in done))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
