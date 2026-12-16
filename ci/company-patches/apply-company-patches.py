#!/usr/bin/env python3
"""Apply every company patch to a static catalogue build, in the order they were made.

    python3 apply-company-patches.py <static.db> <patch dir>

Patch 1+2 are one file (company_fix_all.csv) and carry both the original and the post-patch-1 name,
so this works whether or not the build already has patch 1. Patch 3 and the variant merge come after.
Every update is guarded by the value the patch says it expects: a row that does not match is reported
and left alone, never forced. name_key is regenerated for every row this touches.
"""
import csv, re, sqlite3, sys
from pathlib import Path

def key_of(name):
    s = re.sub(r'[^0-9A-Za-z\u0600-\u06FF]+', ' ', (name or '').lower())
    return re.sub(r'\s+', ' ', s).strip()

def norm(s):
    return re.sub(r'\s+', ' ', (s or '').strip()).lower()

def apply(c, path, before_col, after_col, ar_before=None, ar_after=None, label=''):
    rows = list(csv.DictReader(open(path, encoding='utf-8')))
    ok = miss = 0
    bad = []
    for r in rows:
        after = r[after_col]
        key = key_of(after)
        if ar_before:
            cur = c.execute("""UPDATE company SET name_en=?, name_ar=?, name_key=?
                                WHERE company_id=? AND IFNULL(name_en,'')=? AND IFNULL(name_ar,'')=?""",
                            (after, r[ar_after], key, int(r['company_id']), r[before_col], r[ar_before]))
        else:
            cur = c.execute("""UPDATE company SET name_en=?, name_key=?
                                WHERE company_id=? AND IFNULL(name_en,'')=?""",
                            (after, key, int(r['company_id']), r[before_col]))
        if cur.rowcount == 1:
            ok += 1
        else:
            miss += 1
            got = c.execute("SELECT IFNULL(name_en,'') FROM company WHERE company_id=?", (int(r['company_id']),)).fetchone()
            bad.append((r['company_id'], r[before_col][:40], (got[0] if got else 'NO ROW')[:40]))
    c.commit()
    print(f"{label}: {len(rows)} rows, applied {ok}, mismatched {miss}")
    for b in bad:
        print("   MISMATCH", b)
    return ok, bad

def main():
    db, patches = sys.argv[1], Path(sys.argv[2])
    c = sqlite3.connect(db)
    before = c.execute("SELECT count(*) FROM product").fetchone()[0]
    apply(c, patches / 'company_fix_all-caca02af.csv', 'original_name_en', 'final_name_en',
          'original_name_ar', 'final_name_ar', 'patch 1+2')
    apply(c, patches / 'company_fix3-1f19dd42.csv', 'name_en_before', 'name_en_after', label='patch 3')
    apply(c, patches / 'company_fix4-fc56dc6e.csv', 'name_en_before', 'name_en_after', label='patch 4')
    apply(c, patches / 'company_fix6-5a9c6bce.csv', 'name_en_before', 'name_en_after', label='patch 6')

    # Arabic names last: the guard is the row's own Arabic, because patches 1 to 4 moved the English
    # on 29 of these rows and the Arabic is what this patch is about.
    ar_rows = list(csv.DictReader(open(patches / 'company_fix5_arabic-6f4186a5.csv', encoding='utf-8')))
    ar_ok = ar_skip = 0
    for r in ar_rows:
        cur = c.execute("SELECT IFNULL(name_ar,'') FROM company WHERE company_id=?", (int(r['company_id']),)).fetchone()
        if not cur or cur[0] != r['name_ar_before']:
            ar_skip += 1
            continue
        c.execute("UPDATE company SET name_ar=? WHERE company_id=?", (r['name_ar_after'], int(r['company_id'])))
        ar_ok += 1
    c.commit()
    print(f"patch 5 (Arabic): {len(ar_rows)} rows, applied {ar_ok}, skipped {ar_skip}")

    # patch 7: English text that had been sitting in the Arabic column, and the two rows where the
    # name was in the wrong column entirely. It sets both sides, so it guards both.
    r7 = list(csv.DictReader(open(patches / 'company_fix7_arabic-30a82bc6.csv', encoding='utf-8')))
    ok7 = skip7 = 0
    for r in r7:
        cur = c.execute("""UPDATE company SET name_en=?, name_ar=?, name_key=?
                            WHERE company_id=? AND IFNULL(name_en,'')=? AND IFNULL(name_ar,'')=?""",
                        (r['name_en_after'], r['name_ar_after'], key_of(r['name_en_after']),
                         int(r['company_id']), r['name_en_before'], r['name_ar_before']))
        ok7 += cur.rowcount == 1; skip7 += cur.rowcount != 1
    c.commit()
    print(f"patch 7 (Arabic column): {len(r7)} rows, applied {ok7}, skipped {skip7}")

    # The variant merge was written against a build that had not seen patches 1-3, so a row whose
    # value has already moved is expected to miss. One that already holds the canonical value is
    # done; anything else is a conflict to send back, not to force.
    rows = list(csv.DictReader(open(patches / 'company_variant_merge-99caa7d6.csv', encoding='utf-8')))
    done = conflict = 0
    for r in rows:
        cid, after = int(r['company_id']), r['name_en_after']
        cur = c.execute("SELECT IFNULL(name_en,'') FROM company WHERE company_id=?", (cid,)).fetchone()
        if not cur:
            conflict += 1; print("   CONFLICT no row", cid); continue
        if cur[0] == r['name_en_before']:
            c.execute("UPDATE company SET name_en=?, name_key=? WHERE company_id=?", (after, key_of(after), cid)); done += 1
        elif norm(cur[0]) == norm(after) or key_of(cur[0]) == key_of(after):
            done += 1
        else:
            conflict += 1
            print("   CONFLICT", cid, "build has", repr(cur[0][:40]), "variant wants", repr(after[:40]))
    c.commit()
    print(f"variant merge: {len(rows)} rows, done {done}, conflicts {conflict}")
    print("products:", before, "->", c.execute("SELECT count(*) FROM product").fetchone()[0])
    print("integrity:", c.execute("PRAGMA integrity_check").fetchone()[0])
    print("distinct company names:", c.execute("SELECT count(DISTINCT name_en) FROM company").fetchone()[0])
    c.close()

if __name__ == '__main__':
    main()
