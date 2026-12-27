#!/usr/bin/env python3
"""Refresh the search pack's search_row from the current medicines pack, so the index carries every
product the catalogue carries.

The 27 Dec 2026 pack was 536 products short: a contiguous block of drugs (PD-MED-23628 to
PD-MED-24163, legacy row numbers 9917 to 10136) never made it into the index, so those products were
in the catalogue and on the sheet but could not be found by search. Rebuilding from the current
medicines pack is what stops that recurring.

The previous search pack is the template on purpose: it carries the column set the app reads, the
migration tables the app applies, and the legacy row_no values that older rows still route by. Only
search_row's contents are replaced; a row the catalogue has and the old index did not gets a NULL
row_no, because the catalogue has no legacy row number for it and inventing one would be a value
nothing in the data supports.

    python3 ci/build_search_from_catalogue.py <medicines.db> <previous-search.db> <out-search.db>
    python3 ci/rebuild_search_fts.py <out-search.db>
    python3 ci/build_pack.py search <out-search.db> <version>

It prints the row counts before and after, and the products that were missing, so the difference is
visible in the log rather than assumed.
"""
import os
import shutil
import sqlite3
import sys

INDEXES = (
    "CREATE INDEX idx_sr_name_key ON search_row(name_key)",
    "CREATE INDEX idx_sr_name_key_ar ON search_row(name_key_ar)",
    "CREATE INDEX idx_sr_squash ON search_row(name_squash)",
    "CREATE INDEX idx_sr_squash_ar ON search_row(name_squash_ar)",
    "CREATE INDEX idx_sr_dept_name_key ON search_row(dept, name_key)",
    "CREATE INDEX idx_sr_dept_name_key_ar ON search_row(dept, name_key_ar)",
)


def main(medicines, previous, out):
    for path in (medicines, previous):
        if not os.path.exists(path):
            sys.exit("no such db: %s" % path)
    if os.path.exists(out):
        os.remove(out)
    shutil.copy(previous, out)

    db = sqlite3.connect(out)
    db.execute("PRAGMA journal_mode=OFF")
    db.execute("PRAGMA synchronous=OFF")
    db.execute("ATTACH DATABASE ? AS med", (medicines,))

    wanted = [r[1] for r in db.execute("PRAGMA table_info(search_row)")]
    offered = {r[1] for r in db.execute("PRAGMA med.table_info(search_row)")}
    carried = [c for c in wanted if c in offered]
    absent = [c for c in wanted if c not in offered]
    if "pd_med" not in carried:
        sys.exit("the medicines pack has no pd_med column")
    print("search_row columns carried from the catalogue: %d of %d (%s)"
          % (len(carried), len(wanted), ", ".join(absent) if absent else "none missing"))

    before = db.execute("SELECT COUNT(*) FROM search_row").fetchone()[0]
    catalogue = db.execute("SELECT COUNT(*) FROM med.search_row").fetchone()[0]

    # The legacy row_no values stay with the rows that already had them.
    db.execute("CREATE TEMP TABLE keep_row_no AS SELECT pd_med, row_no FROM search_row")
    missing = [
        r[0]
        for r in db.execute(
            "SELECT m.pd_med FROM med.search_row m LEFT JOIN search_row s ON s.pd_med = m.pd_med "
            "WHERE s.pd_med IS NULL ORDER BY m.pd_med"
        )
    ]
    db.execute("DELETE FROM search_row")
    # row_no is the one column the catalogue does not offer: it rides along from the row that already
    # had it, and stays NULL for a product the old index never held.
    insert_cols = list(carried)
    insert_exprs = ["m.%s" % c for c in carried]
    if "row_no" in wanted:
        insert_cols.append("row_no")
        insert_exprs.append("k.row_no")
    db.execute(
        "INSERT INTO search_row (%s) SELECT %s FROM med.search_row m "
        "LEFT JOIN keep_row_no k ON k.pd_med = m.pd_med"
        % (", ".join(insert_cols), ", ".join(insert_exprs))
    )
    for sql in INDEXES:
        db.execute("DROP INDEX IF EXISTS %s" % sql.split()[2])
        db.execute(sql)
    # An fts5vocab table left behind by a measurement is not part of the pack.
    db.execute("DROP TABLE IF EXISTS vocab")
    db.commit()

    after = db.execute("SELECT COUNT(*) FROM search_row").fetchone()[0]
    null_row_no = db.execute("SELECT COUNT(*) FROM search_row WHERE row_no IS NULL").fetchone()[0]
    print("search_row: %d rows before, %d after, catalogue has %d" % (before, after, catalogue))
    print("rows without a legacy row_no: %d" % null_row_no)
    if after != catalogue:
        sys.exit("the rebuilt index holds %d rows but the catalogue holds %d" % (after, catalogue))
    if missing:
        print("products that were missing from the index and are now in it: %d" % len(missing))
        print("  first %s ... last %s" % (missing[0], missing[-1]))
        depts = db.execute(
            "SELECT dept, COUNT(*) FROM search_row WHERE pd_med IN (%s) GROUP BY dept"
            % ",".join("?" * len(missing)), missing
        ).fetchall()
        print("  by department: %s" % ", ".join("%s %d" % d for d in depts))
    else:
        print("nothing was missing; the index was already complete")
    db.close()


if __name__ == "__main__":
    if len(sys.argv) != 4:
        sys.exit(__doc__)
    main(*sys.argv[1:])
