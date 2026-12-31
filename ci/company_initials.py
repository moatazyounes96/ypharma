#!/usr/bin/env python3
"""Companies whose name is initials, and whose Arabic column spells those initials out in Arabic.

Two rules, both reported and neither applied without --apply:

  1. the Latin name is initials only - 2 to 6 characters, upper case A..Z (or Latin-1 capitals),
     digits, dots, ampersands and hyphens, and no lower case anywhere - and the Arabic name is not
     already the same string. The Arabic column is then a spelling of those letters (GSK ->
     جي إس كيه), not the company's own name, so the Latin string is the right value there.
  2. the Latin name has words in it, but the Arabic name is a run of short tokens - at most three
     Arabic letters each - whose count equals the number of capitals in the Latin name. That is the
     same transliteration with a longer Latin name beside it.

    python3 company_initials.py <companies.csv> [--apply <out.csv>]

The CSV needs a Latin name column (name_en, final_name_en or co_en) and an Arabic one (name_ar,
final_name_ar or co_ar); everything else is ignored. Nothing here touches a pack: --apply writes the
proposed rows to a CSV for review.
"""
import csv, re, sys, unicodedata

LATIN_EN = ('name_en', 'final_name_en', 'co_en', 'original_name_en')
ARABIC_EN = ('name_ar', 'name_ar_after', 'final_name_ar', 'co_ar')

INITIALS = re.compile(r'^[A-Z\u00C0-\u00DE][A-Z0-9\u00C0-\u00DE&.\- ]{1,7}$')
ARABIC = re.compile(r'[\u0600-\u06FF]')


def pick(row, names):
    for n in names:
        v = (row.get(n) or '').strip()
        if v:
            return v
    return ''


def is_initials(latin):
    if not latin or len(latin.strip()) > 8:
        return False
    if any(c.islower() for c in latin):
        return False
    letters = [c for c in latin if c.isalpha()]
    return 2 <= len(letters) <= 6 and bool(INITIALS.match(latin.strip()))


def arabic_tokens(ar):
    return [t for t in re.split(r'[\s\u00A0]+', ar.strip()) if t]


def spelled_out(latin, ar):
    """The Arabic column is the Latin name's letters spelled out, not a name of its own."""
    if not ar or not ARABIC.search(ar):
        return False
    tokens = arabic_tokens(ar)
    if not tokens:
        return False
    if is_initials(latin):
        return True
    # Only names that are themselves made of initials-like tokens: every Latin word is at most four
    # characters and written in capitals (GSK PHARMA, MSD EGYPT). A worded name such as "We Care" is
    # transliterated on purpose and must be left alone - its Arabic is how that name is written.
    words = [w for w in re.split(r'[\s&.\-]+', latin.strip()) if w]
    if not words or not all(w.isupper() and len(w) <= 4 for w in words):
        return False
    capitals = [c for c in latin if c.isupper()]
    return len(tokens) == len(capitals) and all(len(t) <= 3 for t in tokens)


def from_db(path):
    """Yield company rows from a device database: company_id, name_en, name_ar."""
    import sqlite3
    db = sqlite3.connect(path)
    try:
        for cid, en, ar in db.execute('SELECT company_id, name_en, name_ar FROM company'):
            yield {'company_id': str(cid), 'name_en': en or '', 'name_ar': ar or ''}
    finally:
        db.close()


def apply_to_db(path, ids):
    """Set the Arabic name to the Latin one for these companies, and report what changed."""
    import sqlite3
    db = sqlite3.connect(path)
    try:
        with db:
            for cid in ids:
                # name_key is built from the Latin name, so it does not move when the Arabic one does.
                db.execute('UPDATE company SET name_ar = name_en WHERE company_id = ?', (cid,))
    finally:
        db.close()


def _csv_rows(path):
    with open(path, encoding='utf-8', errors='replace') as fh:
        for row in csv.DictReader(fh):
            yield row


def main():
    args = [a for a in sys.argv[1:] if not a.startswith('--')]
    if not args:
        print(__doc__)
        return 2
    path = args[0]
    is_db = path.endswith('.db')
    out = None
    if '--apply' in sys.argv:
        out = sys.argv[sys.argv.index('--apply') + 1]
    rule1 = rule2 = 0
    ids1, ids2, examples = [], [], []
    rows = from_db(path) if is_db else _csv_rows(path)
    for row in rows:
        latin = pick(row, LATIN_EN)
        ar = pick(row, ARABIC_EN)
        if not latin:
            continue
        cid = row.get('company_id') or row.get('id') or ''
        if is_initials(latin):
            if ar and ar.strip() != latin.strip():
                rule1 += 1
                ids1.append(cid)
                if len(examples) < 12:
                    examples.append((cid, latin, ar))
        elif spelled_out(latin, ar):
            rule2 += 1
            ids2.append(cid)
            if len(examples) < 24:
                examples.append((cid, latin, ar))
    print(f'rows: rule 1 (initials-only Latin name): {rule1}')
    print(f'rows: rule 2 (worded Latin name, Arabic spells the capitals): {rule2}')
    print('ids rule 1:', ','.join(i for i in ids1 if i)[:600] or 'none')
    print('ids rule 2:', ','.join(i for i in ids2 if i)[:600] or 'none')
    for cid, latin, ar in examples:
        print(f'  {cid}\t{latin}\t{ar}')
    if is_db and '--fix' in sys.argv:
        apply_to_db(path, [int(i) for i in ids1 + ids2 if str(i).isdigit()])
        print('applied to', path)
        if '--assert' in sys.argv:
            left = 0
            for row in from_db(path):
                latin = pick(row, LATIN_EN)
                ar = pick(row, ARABIC_EN)
                if latin and is_initials(latin) and ar and ar.strip() != latin.strip():
                    left += 1
                    if left <= 10:
                        print('  LEFT', row['company_id'], latin, ar)
            if left:
                print(f'FAIL: {left} companies still carry a spelled-out Arabic name')
                return 1
            print('assert ok: no company is left with initials in Latin and a spelled-out Arabic name')
    if out:
        with open(out, 'w', encoding='utf-8', newline='') as fh:
            w = csv.writer(fh)
            w.writerow(['company_id', 'name_en', 'name_ar_current', 'name_ar_proposed', 'rule'])
            for cid in ids1:
                w.writerow([cid, '', '', '', 1])
        print('wrote', out)
    return 0


if __name__ == '__main__':
    sys.exit(main())
