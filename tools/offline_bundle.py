#!/usr/bin/env python3
"""Build the ypharma offline bundle from the published index (and, when available, database exports).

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

HEADER = {"format": "yp-bundle", "format_version": 1}


def read_names(path):
    """The published name index: db, category, row_no, name en, name ar, ingredient en, ingredient ar
    (the newer shape adds product_id and department_code after those seven)."""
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
            rows.append([pid, row_no, dept, p[3].strip(), p[4].strip(), "", "", "", "", "",
                         p[5].strip(), p[6].strip()])
    return rows


def read_csv(path, expected):
    if not path:
        return []
    import csv
    with open(path, newline="", encoding="utf-8") as f:
        r = csv.reader(f)
        head = next(r, None)
        if head is None:
            return []
        out = [row for row in r if row and any(c.strip() for c in row)]
    if out and len(out[0]) != expected:
        raise SystemExit("%s: expected %d columns per row, found %d" % (path, expected, len(out[0])))
    return out


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--names", required=True, help="published names.v3.tsv.gz")
    ap.add_argument("--out", required=True, help="bundle path to write (.gz)")
    ap.add_argument("--version", required=True, type=int, help="bundle version, e.g. 2026121301")
    ap.add_argument("--version-file", help="where to write the version/checksum file")
    ap.add_argument("--ingredients", help="csv: product_id,position,ingredient_en")
    ap.add_argument("--interactions", help="csv: ing_a,ing_b,severity,source")
    ap.add_argument("--dose-rules", help="csv: rule_key,ingredient,route,form,strength,dose_text")
    args = ap.parse_args(argv)

    products = read_names(args.names)
    sections = [
        ("products", products, 12),
        ("ingredients", read_csv(args.ingredients, 3), 3),
        ("interactions", read_csv(args.interactions, 4), 4),
        ("dose_rules", read_csv(args.dose_rules, 6), 6),
    ]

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
        print("  %-12s %d rows" % (name, len(rows)))

    if args.version_file:
        meta = {"version": args.version, "bytes": len(blob), "sha256": digest, "built": built,
                "sections": {name: len(rows) for name, rows, _ in sections},
                "note": "ypharma offline bundle: products, ingredients, interactions, dose rules"}
        with open(args.version_file, "w", encoding="utf-8") as f:
            json.dump(meta, f, ensure_ascii=False)
        print("version file: %s" % args.version_file)
    return 0


if __name__ == "__main__":
    sys.exit(main())
