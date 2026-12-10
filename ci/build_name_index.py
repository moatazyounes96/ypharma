#!/usr/bin/env python3
"""Build the local name index (names.v3.tsv.gz + names.version.txt) from the catalogue the app reads.

The app reads two catalogue shards over PostgREST: SUPABASE_PRIMARY_URL and SUPABASE_SECONDARY_URL
(db1 and db2 in CloudCatalogRepository). This script reads the same two endpoints with the same
anon keys the app is built with, so the index can never come from a different source than the app.

Column order matches NameIndex.parse: db, category, row_no, name en, name ar, ingredient en, ingredient ar.
Category codes are normalised the way CategoryLabels.normalizeDepartment does, so a supplement row
carries the plural code the app's department badges expect.
"""
import datetime
import gzip
import hashlib
import json
import os
import sys
import time
import urllib.error
import urllib.request

PAGE = 1000
SELECT = "row_no,category,trade_name_en,trade_name_ar,active_ingredient_en,active_ingredient_ar"
CATEGORY = {
    "drug": "drugs", "cosmetic": "cosmetics", "supplement": "supplements",
    "biocide": "biocides", "pesticides": "biocides", "disinfectants": "biocides",
    "device": "devices",
}


def normalise(category):
    key = (category or "").strip().lower()
    return CATEGORY.get(key, key)


def fetch(url, key, path, extra_headers=None):
    stamp = int(time.time() * 1000)
    headers = {
        "apikey": key,
        "Authorization": "Bearer " + key,
        "Accept": "application/json",
        # The catalogue refuses requests that do not carry the app's own client signature.
        "X-Client-App": "ypharma-android-" + os.environ.get("CLIENT_VERSION", "1.0.253"),
        "X-Client-Timestamp": str(stamp),
        "X-Client-Nonce": format((stamp * 31) ^ 0x5F3759DF, "x"),
    }
    headers.update(extra_headers or {})
    req = urllib.request.Request(url.rstrip("/") + "/rest/v1/" + path, headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=120) as response:
            body = json.load(response)
            return body, response.headers.get("Content-Range")
    except urllib.error.HTTPError as error:
        detail = error.read().decode("utf-8", "replace")[:400]
        raise SystemExit(f"{path} -> HTTP {error.code}: {detail}") from None


DEPARTMENTS = ["drugs", "cosmetics", "supplements", "herbal", "biological", "biocides", "devices"]
STORED = {"supplements": ["supplements", "supplement"], "devices": ["devices", "device"],
          "biocides": ["biocides", "biocide"], "drugs": ["drugs", "drug"], "cosmetics": ["cosmetics", "cosmetic"],
          "herbal": ["herbal"], "biological": ["biological"]}


def page(url, key, query):
    """One keyset page: no count header and no offset, so a big table does not time out."""
    return fetch(url, key, query)


def shard_rows(name, url, key):
    if not url or not key:
        print(f"{name}: no url or key, skipped", file=sys.stderr)
        return []
    out = []
    for department in DEPARTMENTS:
        for stored in STORED[department]:
            window = 1000
            start = 0
            empty = 0
            while empty < 3 and start < 400000:
                # A row_no window instead of an ordered scan: the ordered select on this table hits the
                # statement timeout, while (category, row_no) ranges read straight off the index.
                query = (f"packages?select={SELECT}&category=eq.{stored}"
                         f"&row_no=gte.{start}&row_no=lt.{start + window}&limit={window}")
                rows = fetch(url, key, query)[0]
                if not rows:
                    empty += 1
                else:
                    empty = 0
                    for r in rows:
                        if r.get("row_no") is None:
                            continue
                        out.append((name, normalise(r.get("category")), r.get("row_no"),
                                    (r.get("trade_name_en") or "").strip(), (r.get("trade_name_ar") or "").strip(),
                                    (r.get("active_ingredient_en") or "").strip(),
                                    (r.get("active_ingredient_ar") or "").strip()))
                start += window
        print(f"{name}: {department} -> running total {len(out)}", file=sys.stderr)
    print(f"{name}: read {len(out)} rows", file=sys.stderr)
    return out


def main():
    primary_url = os.environ.get("SUPABASE_PRIMARY_URL", "")
    primary_key = os.environ.get("SUPABASE_PRIMARY_ANON_KEY", "")
    secondary_url = os.environ.get("SUPABASE_SECONDARY_URL", "")
    secondary_key = os.environ.get("SUPABASE_SECONDARY_ANON_KEY", "")
    version = os.environ.get("INDEX_VERSION") or datetime.datetime.now(datetime.timezone.utc).strftime("%Y%m%d") + "01"
    out_dir = os.environ.get("OUT_DIR", ".")

    rows = shard_rows("db1", primary_url, primary_key)
    if secondary_url and secondary_url.rstrip("/") != primary_url.rstrip("/"):
        rows.extend(shard_rows("db2", secondary_url, secondary_key))
    else:
        print("db2: same project as db1, skipped", file=sys.stderr)
    if not rows:
        raise SystemExit("no rows read, refusing to publish an empty index")

    kept = [r for r in rows if r[3]]
    dropped = len(rows) - len(kept)
    lines = ["\t".join([r[0], r[1], str(r[2]), r[3], r[4], r[5], r[6]]) for r in kept]
    raw = ("\n".join(lines) + "\n").encode("utf-8")
    blob = gzip.compress(raw, mtime=0)

    os.makedirs(out_dir, exist_ok=True)
    with open(os.path.join(out_dir, "names.v3.tsv.gz"), "wb") as handle:
        handle.write(blob)
    digest = hashlib.sha256(blob).hexdigest()
    built = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    meta = {
        "version": int(version),
        "rows": len(kept),
        "bytes": len(blob),
        "sha256": digest,
        "built": built,
        "note": "ypharma catalog names and active ingredients, one row per catalog row: db, category, row_no, name en, name ar, ingredient en, ingredient ar",
    }
    with open(os.path.join(out_dir, "names.version.txt"), "w", encoding="utf-8") as handle:
        json.dump(meta, handle, ensure_ascii=False)

    by_db = {}
    by_category = {}
    no_ar_name = 0
    no_ar_ing = 0
    for r in kept:
        by_db[r[0]] = by_db.get(r[0], 0) + 1
        by_category[r[1]] = by_category.get(r[1], 0) + 1
        if not r[4]:
            no_ar_name += 1
        if not r[6]:
            no_ar_ing += 1
    junk = [r for r in kept if len(r[3]) < 3 or r[3].isdigit() or "test" in r[3].lower()]

    print(f"version {meta['version']} rows {meta['rows']} bytes {meta['bytes']} sha256 {digest}")
    print(f"by db {by_db}")
    print(f"by category {dict(sorted(by_category.items()))}")
    print(f"rows with no Arabic trade name {no_ar_name}, no Arabic ingredient {no_ar_ing}, dropped for empty English name {dropped}")
    print(f"junk-name candidates {len(junk)}: {[r[3] for r in junk[:10]]}")
    for probe in ("1", "4", "2"):
        for r in kept:
            if str(r[2]) == probe:
                print(f"spot check row {probe}: {r[0]} {r[1]} {r[3]} | {r[4]} | {r[5]} | {r[6]}")
                break
    print("first line:", lines[0])
    print("last line:", lines[-1])


if __name__ == "__main__":
    main()
