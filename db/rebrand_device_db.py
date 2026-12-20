#!/usr/bin/env python3
"""Give a built device database the pharmadex names.

The catalogue is assembled outside this repo, from a source database whose columns and row codes
carry the old `yp_` prefix (`yp_med`, `yp_ing`, `YP-MED-00001`, `YP-ING-0009`, ...). The app speaks
`pd_med` / `pd_ing` and `PD-` codes, so the rename happens once, on the built file, here:

  * every column whose name starts with `yp_` becomes `pd_<rest>` (SQLite 3.25+ rewrites the
    indexes, views and triggers that reference it);
  * every text value that starts with `YP-` becomes `PD-<rest>`;
  * `--check` proves both, and exits non-zero when anything is left.

    ./rebrand_device_db.py catalogue-static.v1.db
    ./rebrand_device_db.py catalogue-static.v1.db --check

Run it on each of the three files after the build and before sealing; it is idempotent.
"""
import argparse
import sqlite3
import sys

PREFIX_COLUMN = "yp_"
PREFIX_VALUE = "YP-"
NEW_COLUMN = "pd_"
NEW_VALUE = "PD-"


def tables(con):
    return [r[0] for r in con.execute(
        "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' ORDER BY name")]


def columns(con, table):
    return [(r[1], (r[2] or "").upper()) for r in con.execute('PRAGMA table_info("%s")' % table.replace('"', '""'))]


def rename_columns(con, log):
    renamed = 0
    for t in tables(con):
        for name, _ in columns(con, t):
            if name.startswith(PREFIX_COLUMN):
                new = NEW_COLUMN + name[len(PREFIX_COLUMN):]
                con.execute('ALTER TABLE "%s" RENAME COLUMN "%s" TO "%s"' % (t, name, new))
                log.append("%s.%s -> %s" % (t, name, new))
                renamed += 1
    return renamed


def text_columns(con, table):
    return [name for name, kind in columns(con, table) if kind in ("TEXT", "")]


def hit_columns(con, table):
    """The text columns of one table that carry an old-prefix value.

    One scan of the table with every column OR-ed together, not one scan per column: the static
    file is 190 MB with a hundred text columns, and a per-column scan turns a minute into an hour.
    """
    cols = text_columns(con, table)
    if not cols:
        return []
    row = con.execute('SELECT %s FROM "%s"'
                      % (", ".join("sum(case when substr(\"%s\", 1, %d) = ? then 1 else 0 end)" % (c, len(PREFIX_VALUE)) for c in cols), table),
                      [PREFIX_VALUE] * len(cols)).fetchone()
    if not row:
        return []
    return [c for i, c in enumerate(cols) if row[i]]


def rename_values(con, log):
    touched = 0
    for t in tables(con):
        for name in hit_columns(con, t):
            cur = con.execute(
                'UPDATE "%s" SET "%s" = ? || substr("%s", ?) WHERE substr("%s", 1, ?) = ?'
                % (t, name, name, name),
                (NEW_VALUE, len(PREFIX_VALUE) + 1, len(PREFIX_VALUE), PREFIX_VALUE),
            )
            if cur.rowcount:
                log.append("%s.%s: %d value(s)" % (t, name, cur.rowcount))
                touched += cur.rowcount
    return touched


def check(con):
    left_cols, left_vals = [], []
    for t in tables(con):
        for name, _ in columns(con, t):
            if name.startswith(PREFIX_COLUMN):
                left_cols.append("%s.%s" % (t, name))
        for name in hit_columns(con, t):
            n = con.execute('SELECT count(*) FROM "%s" WHERE substr("%s", 1, ?) = ?' % (t, name),
                            (len(PREFIX_VALUE), PREFIX_VALUE)).fetchone()[0]
            if n:
                left_vals.append("%s.%s: %d" % (t, name, n))
    return left_cols, left_vals


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("db")
    ap.add_argument("--check", action="store_true", help="only verify; exit 1 when anything is left")
    args = ap.parse_args()

    con = sqlite3.connect(args.db)
    con.isolation_level = None
    log = []
    try:
        if not args.check:
            con.execute("BEGIN")
            cols = rename_columns(con, log)
            vals = rename_values(con, log)
            con.execute("COMMIT")
            print("renamed %d column(s), %d value(s)" % (cols, vals))
            for line in log:
                print("  " + line)

        left_cols, left_vals = check(con)
        if left_cols or left_vals:
            print("STILL CARRYING THE OLD NAMES:", file=sys.stderr)
            for item in left_cols + left_vals:
                print("  " + item, file=sys.stderr)
            return 1
        print("clean: no %s* column and no %s* value" % (PREFIX_COLUMN, PREFIX_VALUE))
        return 0
    finally:
        con.close()


if __name__ == "__main__":
    raise SystemExit(main())
