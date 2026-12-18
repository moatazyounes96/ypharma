#!/usr/bin/env python3
"""Check every SQL string in the app against the schema of the packs the phone actually holds.

Why this exists: on 18 December three reads (dose, leaflet, product ingredients) asked for a
product_id column that the shipped packs had stopped carrying. Every one of them was wrapped in a
catch, so the screen went empty and nothing failed. The pack had moved to the YP code; the code had
not. This script is the check that finds that class of break before a user does.

How it works: the packs are pulled off the device already unpacked, so no key is needed here. For
each .kt file the SELECT strings are collected, the tables they name are resolved against those
packs, and every lowercase identifier in the string that is not a column of any table in any pack
(and is not SQL syntax) is reported. A miss is a failure: the query cannot run against this data.

Usage: python3 ci/pack_schema_audit.py <db-or-dir>... [--source app/src/main/java] [--allow file:line]
Exit 0 when every query resolves, 1 when one does not.
"""
import os
import re
import sqlite3
import sys

KEYWORDS = set("""
select from where and or not null is in join left right inner outer cross on as order by group
having limit offset distinct count sum avg min max case when then else end like glob between asc
desc union all cast text integer real numeric blob collate escape exists values into set
coalesce ifnull nullif group_concat substr length lower upper trim replace instr printf total
julianday rowid oid typeof hex datetime strftime
""".split())

SQL_RE = re.compile(r'"([^"]*(?:SELECT|select)[^"]*)"', re.S)
TABLE_RE = re.compile(r'(?:FROM|JOIN)\s+([A-Za-z_][A-Za-z0-9_.]*)')
IDENT_RE = re.compile(r'\b([a-z][a-z0-9_]{2,})\b')


def load_schema(paths):
    """table -> set(columns) for every pack given, plus the set of all columns seen anywhere."""
    tables = {}
    for path in paths:
        if os.path.isdir(path):
            for root, _, files in os.walk(path):
                for f in files:
                    if f.endswith(".db"):
                        _read_one(os.path.join(root, f), tables)
        else:
            _read_one(path, tables)
    every = set(tables)
    for cols in tables.values():
        every |= cols
    return tables, every


def _read_one(path, tables):
    try:
        con = sqlite3.connect("file:%s?mode=ro" % path, uri=True)
    except sqlite3.Error as e:
        print("cannot open %s: %s" % (path, e), file=sys.stderr)
        return
    for (name,) in con.execute("select name from sqlite_master where type='table'"):
        cols = {r[1] for r in con.execute("pragma table_info('%s')" % name)}
        tables[name] = cols
    con.close()


def _idents(sql):
    """Identifiers in a query, without string literals, bind names, or schema prefixes."""
    sql = re.sub(r"'[^']*'", " ", sql)
    sql = re.sub(r"[$][{]?[A-Za-z_][A-Za-z0-9_]*[}]?", " ", sql)
    out = set()
    for m in IDENT_RE.finditer(sql):
        if sql[m.end():m.end() + 1] == ".":
            continue
        out.add(m.group(1))
    return out


def queries(source):
    for root, _, files in os.walk(source):
        for f in sorted(files):
            if not f.endswith(".kt"):
                continue
            path = os.path.join(root, f)
            text = open(path, encoding="utf-8", errors="ignore").read()
            for m in SQL_RE.finditer(text):
                yield os.path.relpath(path, source), text[:m.start()].count("\n") + 1, m.group(1)


def main(argv):
    source = "app/src/main/java"
    allow = set()
    paths = []
    it = iter(argv)
    for a in it:
        if a == "--source":
            source = next(it)
        elif a == "--allow":
            allow.add(next(it))
        else:
            paths.append(a)
    if not paths:
        print("usage: pack_schema_audit.py <db-or-dir>... [--source DIR] [--allow file:line]", file=sys.stderr)
        return 2

    tables, every = load_schema(paths)
    if not tables:
        print("no tables found in %s" % ", ".join(paths), file=sys.stderr)
        return 2

    misses = []
    checks = []
    checked = 0
    for rel, line, sql in queries(source):
        refs = [t.split(".")[-1] for t in TABLE_RE.findall(sql)]
        refs = [t for t in refs if t in tables]
        if not refs:
            continue  # a table this pack set does not carry; another pack owns that query
        checked += 1
        here = set(refs)
        for t in refs:
            here |= tables[t]
        idents = {i for i in _idents(sql) if i not in KEYWORDS}
        unknown = sorted(i for i in idents if i not in every)
        elsewhere = sorted(i for i in idents if i not in here and i in every)
        if unknown:
            misses.append((rel, line, ",".join(refs), unknown, " ".join(sql.split())[:160]))
        elif elsewhere:
            checks.append((rel, line, ",".join(refs), elsewhere, " ".join(sql.split())[:160]))

    for rel, line, refs, unknown, text in checks:
        if "%s:%d" % (rel, line) in allow:
            continue
        print("CHECK %s:%d tables=%s column-belongs-elsewhere=%s" % (rel, line, refs, ",".join(unknown)))
        print("     %s" % text)
    for rel, line, refs, unknown, text in misses:
        if "%s:%d" % (rel, line) in allow:
            print("allowed %s:%d (%s)" % (rel, line, ",".join(unknown)))
            continue
        print("MISS %s:%d tables=%s unknown=%s" % (rel, line, refs, ",".join(unknown)))
        print("     %s" % text)
    print("%d queries checked against %d tables; %d misses, %d to check"
          % (checked, len(tables), len(misses), len(checks)))
    return 1 if any("%s:%d" % (m[0], m[1]) not in allow for m in misses) else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
