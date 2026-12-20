#!/usr/bin/env python3
"""Build the pharmadex offline bundle from the published index (and, when available, database exports).

The bundle is the app's whole searchable catalogue on the device: one gzip stream, one header line,
then one tab-separated section per dataset. It is version-stamped and checksummed exactly like the
name index the app already downloads, so the phone can ask one tiny file whether it needs a new one.

    python3 tools/offline_bundle.py --names names.v3.tsv.gz --out bundle.v1.gz \
        --version 2026121301 --version-file bundle.version.txt

Sections
--------
products     one row per catalogue product: id, legacy_row, dept, name_en, name_ar, strength,
             form_en, form_ar, company_id, atc, ing_en, ing_ar
ingredients  product id, position, ingredient name (the damaged-parse repairs land here)
interactions ing_a, ing_b, severity, source
dose_rules   rule key, ingredient, route, form, strength range, dose text

Only `products` can be filled from the public index today; the other three come from CSVs exported
from the database (--ingredients, --interactions, --dose-rules). A section with no input is written
with zero rows rather than left out, so the app always sees the same shape.

Why this exists: the app currently asks the server for every search (seven RPCs per query). With the
bundle on the device a search is a scan of a local list, and the database is touched only when the
user opens a result for its price, availability and leaflet.
"""

import argparse
import gzip
import re
import hashlib
import io
import json
import os
import sys
from datetime import datetime, timezone

DEPTS = {
    "drugs": "drugs", "cosmetics": "cosmetics", "supplements": "supplements", "herbal": "herbal",
    "biological": "biological", "biocides": "biocides", "devices": "devices",
}

HEADER = {"format": "pd-bundle", "format_version": 1}


def read_legacy_map(path):
    """legacy_row -> product_id, from the database export. One product can own several legacy rows
    (a pack size per row), so this is a many-to-one map and not a key either side can be joined on
    with a set()."""
    import csv
    if not path:
        return {}
    with gzip.open(path, "rt", encoding="utf-8") as f:
        return {(r["legacy_row"] or "").strip(): (r["product_id"] or "").strip()
                for r in csv.DictReader(f) if (r.get("legacy_row") or "").strip()}


def read_catalog(path):
    """product_id -> (strength, form) from the database's product export.

    The published names index carries no strength and no form, so every products row shipped with
    those two cells empty and a product page built from the bundle could not show the strength - the
    first thing a pharmacist reads. The catalog export has both columns and the id to join on.
    """
    import csv
    if not path:
        return {}
    out = {}
    with gzip.open(path, "rt", encoding="utf-8") as f:
        for r in csv.DictReader(f):
            pid = (r.get("product_id") or "").strip()
            if not pid:
                continue
            out[pid] = ((r.get("strength") or "").strip(), (r.get("form") or "").strip())
    return out


def read_names(path, legacy_map=None, catalog=None):
    """The published name index: db, category, row_no, name en, name ar, ingredient en, ingredient ar
    (the newer shape adds product_id and department_code after those seven).

    The published file is the seven-column shape and carries no product id, so on that shape the id
    comes from the database's legacy_row -> product_id map. Without the map the column stays empty and
    the app falls back to the row number, which is what it did before this join existed.
    """
    legacy_map = legacy_map or {}
    catalog = catalog or {}
    rows = []
    with gzip.open(path, "rt", encoding="utf-8") as f:
        for line in f:
            p = line.rstrip("\n").split("\t")
            if len(p) < 7:
                continue
            row_no = p[2].strip()
            if not row_no.isdigit():
                continue
            dept = DEPTS.get(p[1].strip().lower(), p[1].strip().lower())
            if len(p) > 8 and p[8].strip():
                dept = DEPTS.get(p[8].strip().lower(), dept)
            pid = p[7].strip() if len(p) > 7 and p[7].strip() else ""
            if not pid:
                pid = legacy_map.get(row_no, "")
            strength, form = catalog.get(pid, ("", ""))
            rows.append([pid, row_no, dept, p[3].strip(), p[4].strip(), strength, form, "", "", "",
                         p[5].strip(), p[6].strip()])
    return rows


# A parse artefact is a cell that is a shade list or a page range, not a substance: "( 000)", "( 010)",
# "1.10)", "16-24", "6 & 9". The extractor put them in the ingredient column, so 18 ingredient rows and
# 48 product links to them are not ingredients at all. The test is deliberately narrow - no letter in
# any script - so nothing with a real name is touched.
def looks_like_artefact(name):
    return not re.search(r"[A-Za-z\u0600-\u06FF]", name or "")


def read_rows(path, columns, required):
    """Read one exported CSV and keep exactly `columns`, in that order.

    The exports are richer than the bundle needs (dose rules carry 24 columns), so the bundle keeps
    the fields a screen draws and drops the rest. A row that lacks one of `required` is reported and
    kept with empty cells rather than dropped: a dropped row is a product that silently loses its
    ingredients, which is the kind of quiet gap this whole exercise is meant to end.
    """
    import csv
    if not path:
        return [], 0
    out = []
    missing = 0
    with open(path, newline="", encoding="utf-8") as f:
        for row in csv.DictReader(f):
            cells = [(row.get(c) or "").strip() for c in columns]
            if any(not cells[columns.index(r)] for r in required):
                missing += 1
            out.append(cells)
    return out, missing


SECTIONS = {
    # is_combination_component and interaction_excluded are editorial state: they say how the
    # curators treat an ingredient, not what a user needs to read. No screen reads them and the
    # bundle ships to every phone, so they are not selected (13 Dec, pre-release content check).
    "ingredients": (
        ["ingredient_id", "inn_name", "inn_name_ar", "name_key", "atc_code"],
        ["ingredient_id", "inn_name"],
    ),
    "product_ingredients": (
        ["product_id", "position", "ingredient_id", "strength_value", "strength_unit", "role"],
        ["product_id", "ingredient_id"],
    ),
    # status is the row's review state, not a fact about the pair, and nothing in the app reads it.
    "interactions": (
        ["ingredient_a", "ingredient_b", "severity", "mechanism", "management", "dataset"],
        ["ingredient_a", "ingredient_b"],
    ),
    "dose_rules": (
        ["rule_id", "ingredient_id", "form_filter", "route", "dose_unit", "fixed_mg_low",
         "fixed_mg_high", "mg_per_kg_low", "mg_per_kg_high", "interval_hours", "max_daily_mg", "freq_en"],
        ["rule_id", "ingredient_id"],
    ),
}


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--names", required=True, help="published names.v3.tsv.gz")
    ap.add_argument("--catalog", help="csv (gzipped or not): product_id,strength,form - fills the two cells the published index does not carry")
    ap.add_argument("--legacy-map", dest="legacy_map",
                    help="csv (gzipped or not): legacy_row,product_id - fills the product id column of "
                         "the published seven-column index, which does not carry one")
    ap.add_argument("--out", required=True, help="bundle path to write (.gz)")
    ap.add_argument("--version", required=True, type=int, help="bundle version, e.g. 2026121301")
    ap.add_argument("--version-file", help="where to write the version/checksum file")
    ap.add_argument("--ingredients", help="csv: ingredient_id,inn_name,inn_name_ar,name_key,atc_code,...")
    ap.add_argument("--product-ingredients", dest="product_ingredients", help="csv: product_id,position,ingredient_id,strength_value,strength_unit,role")
    ap.add_argument("--interactions", help="csv: ingredient_a,ingredient_b,severity,mechanism,management,dataset,status")
    ap.add_argument("--dose-rules", dest="dose_rules", help="csv: rule_id,ingredient_id,form_filter,route,dose_unit,...")
    args = ap.parse_args(argv)

    products = read_names(args.names, read_legacy_map(args.legacy_map), read_catalog(args.catalog))
    joined = sum(1 for r in products if r[0])
    print("products: %d rows, %d with a product id (%.1f%%)"
          % (len(products), joined, 100.0 * joined / max(1, len(products))))
    built_sections = [("products", products, 12)]
    gaps = {}
    dropped = {}
    dropped_ids = set()
    for name, path in (("ingredients", args.ingredients), ("product_ingredients", args.product_ingredients),
                       ("interactions", args.interactions), ("dose_rules", args.dose_rules)):
        cols, required = SECTIONS[name]
        rows, missing = read_rows(path, cols, required)
        if name == "ingredients":
            before = len(rows)
            artefact_ids = {r[0] for r in rows if looks_like_artefact(r[1])}
            rows = [r for r in rows if r[0] not in artefact_ids]
            dropped[name] = before - len(rows)
            dropped_ids.update(artefact_ids)
        elif name == "product_ingredients":
            before = len(rows)
            # columns are product_id, position, ingredient_id: the link is in the third cell.
            rows = [r for r in rows if r[2] not in dropped_ids]
            dropped[name] = before - len(rows)
        built_sections.append((name, rows, len(cols)))
        if missing:
            gaps[name] = missing
    sections = built_sections

    built = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    header = dict(HEADER)
    header["version"] = args.version
    header["built"] = built
    header["sections"] = {name: len(rows) for name, rows, _ in sections}

    buf = io.BytesIO()
    with gzip.GzipFile(fileobj=buf, mode="wb", compresslevel=9, mtime=0) as g:
        g.write((json.dumps(header, ensure_ascii=False, separators=(",", ":")) + "\n").encode("utf-8"))
        for name, rows, width in sections:
            g.write(("#" + name + "\n").encode("utf-8"))
            for row in rows:
                cells = [str(c).replace("\t", " ").replace("\n", " ") for c in row]
                if len(cells) != width:
                    cells = (cells + [""] * width)[:width]
                g.write(("\t".join(cells) + "\n").encode("utf-8"))
    blob = buf.getvalue()

    with open(args.out, "wb") as f:
        f.write(blob)
    digest = hashlib.sha256(blob).hexdigest()

    print("bundle: %s" % args.out)
    print("  version: %d" % args.version)
    print("  bytes:   %d (%.2f MiB)" % (len(blob), len(blob) / 1048576.0))
    print("  sha256:  %s" % digest)
    for name, rows, _ in sections:
        print("  %-20s %d rows" % (name, len(rows)))
    for name, n in dropped.items():
        if n:
            print("  - %s: %d row(s) dropped as parse artefacts (no letter in the name)" % (name, n))
    for name, n in gaps.items():
        print("  ! %s: %d row(s) missing a required cell (kept, cells empty)" % (name, n))

    if args.version_file:
        meta = {"version": args.version, "bytes": len(blob), "sha256": digest, "built": built,
                "sections": {name: len(rows) for name, rows, _ in sections},
                "note": "pharmadex offline bundle: products, ingredients, interactions, dose rules"}
        with open(args.version_file, "w", encoding="utf-8") as f:
            json.dump(meta, f, ensure_ascii=False)
        print("version file: %s" % args.version_file)
    return 0


if __name__ == "__main__":
    sys.exit(main())
