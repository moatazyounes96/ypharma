#!/usr/bin/env python3
"""Fail when the catalogue grows an ingredient name that cannot be a substance.

Reads the flagged set from ingredient-name-guard.sql and compares it with the committed baseline.
A new row is a regression: something wrote a cell that is not a substance name into
catalog.product_ingredient. A row that disappears is progress and is reported but does not fail.
"""
import csv, os, subprocess, sys

HERE = os.path.dirname(os.path.abspath(__file__))
BASE = os.path.join(HERE, "ingredient-name-baseline.csv")
SQL = os.path.join(HERE, "ingredient-name-guard.sql")

def flagged():
    url = os.environ.get("CATALOG_URL")
    if not url:
        sys.exit("CATALOG_URL is not set; refusing to report a pass without reading the catalogue")
    out = subprocess.run(["psql", url, "-At", "-F", "\t", "-f", SQL], capture_output=True, text=True)
    if out.returncode != 0:
        sys.exit("guard query failed: " + out.stderr.strip())
    rows = {}
    for line in out.stdout.splitlines():
        if not line.strip():
            continue
        parts = line.split("\t")
        if len(parts) < 3:
            continue
        rows[parts[0]] = (parts[1], parts[2])
    return rows

def baseline():
    with open(BASE, newline="", encoding="utf-8") as f:
        return {r["ingredient_id"]: (r["inn_name"], r["reason"]) for r in csv.DictReader(f)}

def main():
    now, base = flagged(), baseline()
    new = sorted(set(now) - set(base))
    gone = sorted(set(base) - set(now))
    print(f"flagged now {len(now)}, baseline {len(base)}, new {len(new)}, resolved {len(gone)}")
    for i in new[:50]:
        print(f"  NEW {i} {now[i][0]!r} ({now[i][1]})")
    if new:
        sys.exit(1)

if __name__ == "__main__":
    main()
