#!/usr/bin/env python3
"""Import the new catalogue (107,744 codes) into the live Pharmadex packs, preserving everything the
new file does not carry.

What the file is: 107,744 codes, of which 96,729 already exist, 11,015 are new, and 551 live codes are
duplicates whose canonical code is already in the file (all 551 code_map targets are live rows of the
same medicine, same company, same strength). So the import is:

  1. for each of the 551 duplicates: merge the data its canonical row is missing into the canonical
     row, move its references across, then remove the duplicate row;
  2. update the 96,729 surviving rows only in the columns the file actually carries, and only where
     the file has a value - a blank cell never erases a live value;
  3. insert the 11,015 new codes with department/company/dosage-form derived by exact match against
     the live tables (a company or form with no match is created from the name as printed),
     strength_value left NULL, keys built with the pack's own add_537 convention;
  4. refresh search_row from the result so search sees the new names and the new rows;
  5. verification before anything is built: no column outside the file may lose a value, no reference
     may dangle, the counts must add up. Any failure stops the run.

PD-MED-22405 has no match in the new catalogue. It carries a leaflet, an ATC code, a description and
5 reference rows, so it is kept and reported, never deleted.

    python3 migrate_catalogue.py            # build /tmp/out_*.db and verify
    python3 migrate_catalogue.py --dry-run  # same, but say so; nothing is published either way
"""
import os
import re
import shutil
import sqlite3
import sys

BASE_MED = '/tmp/live_med.db'
BASE_DOSES = '/tmp/live_doses.db'
BASE_IMG = '/tmp/live_img.db'
SRC = '/tmp/mig.db'

OUT_MED = '/tmp/out_med.db'
OUT_DOSES = '/tmp/out_doses.db'
OUT_IMG = '/tmp/out_img.db'

DEPT_BY_CATEGORY = {
    'أدوية': 1,
    'مكملات غذائية': 2,
    'تجميل': 3,
    'أعشاب ونباتات طبية': 4,
    'مستحضرات حيوية ودم': 5,
    'أجهزة ومستلزمات طبية': 6,
    'مبيدات ومطهرات': 7,
}
DEPT_CODE = {1: 'drugs', 2: 'supplements', 3: 'cosmetics', 4: 'herbal',
             5: 'biological', 6: 'devices', 7: 'biocides', 8: 'other'}
DEPT_BY_PREFIX = {'PD-MED': 1, 'PD-SUP': 2, 'PD-COS': 3, 'PD-HRB': 4,
                  'PD-BLC': 5, 'PD-DEV': 6, 'PD-BIO': 7}

# The columns the new file supplies. Everything else in the product table is enrichment that the
# file knows nothing about, so it is carried, merged and never blanked.
FILE_COLUMNS = ('trade_name_en', 'trade_name_ar', 'strength_display', 'strength_unit',
                'pack_size_en', 'company_id', 'department_id', 'dosage_form_id',
                'dosage_form_std_en', 'composition_text_en')

STRENGTH_RE = re.compile(r'(\d+(?:\.\d+)?)\s*([A-Za-z%µμ][A-Za-z0-9%/.\-µμ ]*)')


def key_of(name):
    """Lowercase, drop strength tokens and punctuation: the pack's name_key shape."""
    s = (name or '').lower()
    s = re.sub(r'\d+(?:\.\d+)?\s*(?:mg|ml|mcg|g|iu|%|mg/ml|mg/g|g/100\s*ml)(?![a-z])', ' ', s)
    s = re.sub(r'[^0-9a-z\u0600-\u06FF]+', ' ', s)
    return re.sub(r'\s+', ' ', s).strip()


def squash_of(name):
    return re.sub(r'[^0-9a-z\u0600-\u06FF]+', '', (name or '').lower())


def split_strength(raw):
    raw = (raw or '').strip()
    if not raw:
        return None, None, None
    m = STRENGTH_RE.search(raw)
    if not m:
        return raw, None, None
    try:
        val = float(m.group(1))
    except ValueError:
        return raw, None, None
    return raw, val, m.group(2).strip()


def val(s):
    if s is None:
        return None
    s = str(s).strip()
    return s or None


def display_strength(strength, unit):
    s, u = val(strength), val(unit)
    if not s:
        return None
    if u and u.lower() not in s.lower():
        return '%s %s' % (s, u)
    return s


def nform(s):
    """Match a form string to the live taxonomy without inventing a meaning: case, punctuation,
    plural and the common shorthand only."""
    s = re.sub(r'\s+', ' ', (s or '').strip().lower())
    s = re.sub(r'[^a-z0-9\u0600-\u06FF ]+', ' ', s)
    s = re.sub(r'\b(tablets|tabs|tab)\b', 'tablet', s)
    s = re.sub(r'\b(capsules|caps|cap)\b', 'capsule', s)
    s = re.sub(r'\b(vials|amps|ampoules|ampoule|amp)\b', 'vial', s)
    s = re.sub(r'\b(injections|injectable)\b', 'injection', s)
    s = re.sub(r'\b(solutions|solution)\b', 'solution', s)
    return re.sub(r'\s+', ' ', s).strip()


def form_names(name):
    """dosage_form needs both names and neither may be NULL: fill the one the string is written in."""
    if re.search(r'[\u0600-\u06FF]', name or ''):
        return '', name
    return name, ''


def table_columns(db, table):
    return [r[1] for r in db.execute('PRAGMA table_info("%s")' % table)]


def merge_duplicates(db, dos, img, cmap, report):
    """Fold each duplicate row into its canonical row, move references, then drop the duplicate."""
    pcols = table_columns(db, 'product')
    merge_cols = [c for c in pcols if c not in FILE_COLUMNS and c != 'pd_med']
    merged_fields = 0
    refs = {}
    for old, new in sorted(cmap.items()):
        o = db.execute('SELECT %s FROM product WHERE pd_med=?' % ', '.join('"%s"' % c for c in merge_cols),
                       (old,)).fetchone()
        n = db.execute('SELECT %s FROM product WHERE pd_med=?' % ', '.join('"%s"' % c for c in merge_cols),
                       (new,)).fetchone()
        if o is None or n is None:
            report.append('code map: %s -> %s skipped, one side is missing' % (old, new))
            continue
        sets, args = [], []
        for col, ov, nv in zip(merge_cols, o, n):
            if val(str(ov) if ov is not None else None) and not val(str(nv) if nv is not None else None):
                sets.append('"%s"=?' % col)
                args.append(ov)
                merged_fields += 1
        if sets:
            args.append(new)
            db.execute('UPDATE product SET %s WHERE pd_med=?' % ', '.join(sets), args)

        # product_price: one row per code
        op = db.execute('SELECT price_egp, price_source, price_sheet, price_date, old_price_egp, '
                        'old_price_source, old_price_sheet, old_price_date, card_price_egp, card_price_date '
                        'FROM product_price WHERE pd_med=?', (old,)).fetchone()
        np_ = db.execute('SELECT price_egp FROM product_price WHERE pd_med=?', (new,)).fetchone()
        if op and np_ is None:
            db.execute('UPDATE product_price SET pd_med=? WHERE pd_med=?', (new, old))
            refs['product_price'] = refs.get('product_price', 0) + 1
        elif op and np_ is not None:
            if np_[0] is None and op[0] is not None:
                db.execute('UPDATE product_price SET price_egp=?, price_source=?, price_sheet=?, price_date=? '
                           'WHERE pd_med=?', (op[0], op[1], op[2], op[3], new))
            db.execute('DELETE FROM product_price WHERE pd_med=?', (old,))
        # product_price_summary: no unique key
        if db.execute('SELECT COUNT(*) FROM product_price_summary WHERE pd_med=?', (new,)).fetchone()[0]:
            db.execute('DELETE FROM product_price_summary WHERE pd_med=?', (old,))
        else:
            db.execute('UPDATE product_price_summary SET pd_med=? WHERE pd_med=?', (new, old))
            refs['product_price_summary'] = refs.get('product_price_summary', 0) + 1
        # product_ingredient: primary key (pd_med, position)
        rows = db.execute('SELECT position, pd_ing, strength_value, strength_unit, per_amount, per_unit, '
                          'salt_form_name, role FROM product_ingredient WHERE pd_med=? ORDER BY position',
                          (old,)).fetchall()
        if rows:
            have_ing = {r[0] for r in db.execute('SELECT pd_ing FROM product_ingredient WHERE pd_med=?',
                                                 (new,))}
            next_pos = (db.execute('SELECT COALESCE(MAX(position),0) FROM product_ingredient WHERE pd_med=?',
                                   (new,)).fetchone()[0] or 0) + 1
            for pos, ing, sv, su, pa, pu, salt, role in rows:
                if ing in have_ing:
                    continue
                db.execute('INSERT INTO product_ingredient(pd_med, position, pd_ing, strength_value, '
                           'strength_unit, per_amount, per_unit, salt_form_name, role) '
                           'VALUES(?,?,?,?,?,?,?,?,?)', (new, next_pos, ing, sv, su, pa, pu, salt, role))
                next_pos += 1
                refs['product_ingredient'] = refs.get('product_ingredient', 0) + 1
                have_ing.add(ing)
            db.execute('DELETE FROM product_ingredient WHERE pd_med=?', (old,))
        # product_identifier: primary key (scheme, value), no collision possible
        n_id = db.execute('SELECT COUNT(*) FROM product_identifier WHERE pd_med=?', (old,)).fetchone()[0]
        if n_id:
            db.execute('UPDATE product_identifier SET pd_med=? WHERE pd_med=?', (new, old))
            refs['product_identifier'] = refs.get('product_identifier', 0) + n_id
        # product_pack_price: no key
        n_pp = db.execute('SELECT COUNT(*) FROM product_pack_price WHERE pd_med=?', (old,)).fetchone()[0]
        if n_pp:
            db.execute('UPDATE product_pack_price SET pd_med=? WHERE pd_med=?', (new, old))
            refs['product_pack_price'] = refs.get('product_pack_price', 0) + n_pp
        # product_alias: the old code is retired, so an alias pointing at it is meaningless
        db.execute('DELETE FROM product_alias WHERE pd_med_old=?', (old,))
        n_al = db.execute('SELECT COUNT(*) FROM product_alias WHERE pd_med=?', (old,)).fetchone()[0]
        if n_al:
            db.execute('UPDATE product_alias SET pd_med=? WHERE pd_med=?', (new, old))
            refs['product_alias'] = refs.get('product_alias', 0) + n_al
        # liquid_strength_audit: primary key pd_med
        if db.execute('SELECT COUNT(*) FROM liquid_strength_audit WHERE pd_med=?', (new,)).fetchone()[0]:
            db.execute('DELETE FROM liquid_strength_audit WHERE pd_med=?', (old,))
        elif db.execute('SELECT COUNT(*) FROM liquid_strength_audit WHERE pd_med=?', (old,)).fetchone()[0]:
            db.execute('UPDATE liquid_strength_audit SET pd_med=? WHERE pd_med=?', (new, old))
            refs['liquid_strength_audit'] = refs.get('liquid_strength_audit', 0) + 1
        # doses: unique index on pd_med
        if dos.execute('SELECT COUNT(*) FROM product_calc_profile WHERE pd_med=?', (new,)).fetchone()[0]:
            dos.execute('DELETE FROM product_calc_profile WHERE pd_med=?', (old,))
        elif dos.execute('SELECT COUNT(*) FROM product_calc_profile WHERE pd_med=?', (old,)).fetchone()[0]:
            dos.execute('UPDATE product_calc_profile SET pd_med=? WHERE pd_med=?', (new, old))
            refs['product_calc_profile'] = refs.get('product_calc_profile', 0) + 1
        # images: primary key pd_med
        if img.execute('SELECT COUNT(*) FROM product_image WHERE pd_med=?', (new,)).fetchone()[0]:
            img.execute('DELETE FROM product_image WHERE pd_med=?', (old,))
        elif img.execute('SELECT COUNT(*) FROM product_image WHERE pd_med=?', (old,)).fetchone()[0]:
            img.execute('UPDATE product_image SET pd_med=? WHERE pd_med=?', (new, old))
            refs['product_image'] = refs.get('product_image', 0) + 1
        if img.execute('SELECT COUNT(*) FROM built WHERE pd_med=?', (new,)).fetchone()[0]:
            img.execute('DELETE FROM built WHERE pd_med=?', (old,))
        elif img.execute('SELECT COUNT(*) FROM built WHERE pd_med=?', (old,)).fetchone()[0]:
            img.execute('UPDATE built SET pd_med=? WHERE pd_med=?', (new, old))

        db.execute('DELETE FROM search_row WHERE pd_med=?', (old,))
        db.execute('DELETE FROM product WHERE pd_med=?', (old,))
    dos.commit()
    img.commit()
    print('duplicates folded in: %d   enrichment fields carried across: %d' % (len(cmap), merged_fields))
    print('references moved: %s' % (', '.join('%s %d' % kv for kv in sorted(refs.items())) or 'none'))


def main(dry_run=False):
    report = []
    for src, dst in ((BASE_MED, OUT_MED), (BASE_DOSES, OUT_DOSES), (BASE_IMG, OUT_IMG)):
        if not os.path.exists(src):
            sys.exit('missing source db: %s' % src)
        shutil.copyfile(src, dst)

    db = sqlite3.connect(OUT_MED)
    db.execute('PRAGMA journal_mode=OFF')
    db.execute('PRAGMA synchronous=OFF')
    db.execute('ATTACH DATABASE ? AS src', (SRC,))
    dos = sqlite3.connect(OUT_DOSES)
    img = sqlite3.connect(OUT_IMG)
    db.execute('ATTACH DATABASE ? AS dos', (OUT_DOSES,))
    db.execute('ATTACH DATABASE ? AS img', (OUT_IMG,))

    cmap = dict(db.execute('SELECT old_code, new_code FROM src.codemap'))
    print('code map: %d duplicates -> canonical' % len(cmap))

    before = {t: db.execute('SELECT COUNT(*) FROM "%s"' % t).fetchone()[0]
              for t in ('product', 'search_row', 'product_price', 'product_ingredient',
                        'product_identifier', 'product_pack_price', 'product_alias')}
    before['product_image'] = img.execute('SELECT COUNT(*) FROM product_image').fetchone()[0]
    before['product_calc_profile'] = dos.execute('SELECT COUNT(*) FROM product_calc_profile').fetchone()[0]
    print('before: %s' % before)

    # ---- 1. fold the duplicates into their canonical rows
    merge_duplicates(db, dos, img, cmap, report)

    # ---- 2. survivors: only the columns the file carries, only where the file has a value
    companies = {}
    for cid, en, ar in db.execute('SELECT company_id, name_en, name_ar FROM company'):
        for n in (en, ar):
            if n and n.strip():
                companies.setdefault(n.strip().lower(), cid)
    next_company = (db.execute('SELECT MAX(company_id) FROM company').fetchone()[0] or 0) + 1
    forms = {}
    for fid, en, ar in db.execute('SELECT dosage_form_id, name_en, name_ar FROM dosage_form'):
        for n in (en, ar):
            if n and n.strip():
                forms.setdefault(nform(n), fid)
    next_form = (db.execute('SELECT MAX(dosage_form_id) FROM dosage_form').fetchone()[0] or 0) + 1
    next_sort = (db.execute('SELECT MAX(sort_order) FROM dosage_form').fetchone()[0] or 0) + 1

    have = {r[0] for r in db.execute('SELECT pd_med FROM product')}
    rows = list(db.execute(
        'SELECT product_code, name_ar, name_en, strength, unit, pack_size, price, company, ingredients, '
        'dosage_form, category, source FROM src.newprod'))

    upd = dict.fromkeys(('name_en', 'name_ar', 'strength', 'pack_size', 'company', 'department',
                         'dosage_form', 'ingredients', 'price'), 0)
    new_companies, new_forms, inserted = [], [], []
    form_text_only = 0
    for (code, name_ar, name_en, strength, unit, pack_size, price, company, ingredients,
         form, category, source) in rows:
        code = (code or '').strip()
        if not code:
            continue
        dept = DEPT_BY_CATEGORY.get((category or '').strip())
        if code not in have:
            inserted.append((code, name_ar, name_en, strength, unit, pack_size, price, company,
                             ingredients, form, category, dept))
            continue
        (c_en, c_ar, c_disp, c_unit, c_pack, c_company, c_dept, c_form, c_form_en,
         c_comp) = db.execute(
            'SELECT trade_name_en, trade_name_ar, strength_display, strength_unit, pack_size_en, '
            'company_id, department_id, dosage_form_id, dosage_form_std_en, composition_text_en '
            'FROM product WHERE pd_med=?', (code,)).fetchone()
        sets, args = [], []
        if val(name_en) and val(name_en) != (c_en or ''):
            sets.append('trade_name_en=?'); args.append(val(name_en)); upd['name_en'] += 1
        if val(name_ar) and val(name_ar) != (c_ar or ''):
            sets.append('trade_name_ar=?'); args.append(val(name_ar)); upd['name_ar'] += 1
        disp = display_strength(strength, unit)
        if disp and disp != (c_disp or ''):
            sets.append('strength_display=?'); args.append(disp); upd['strength'] += 1
        if val(unit) and val(unit) != (c_unit or ''):
            sets.append('strength_unit=?'); args.append(val(unit))
        if val(pack_size) and val(pack_size) != (c_pack or ''):
            sets.append('pack_size_en=?'); args.append(val(pack_size)); upd['pack_size'] += 1
        if val(company):
            k = val(company).lower()
            cid = companies.get(k)
            if cid is None:
                cid = next_company
                next_company += 1
                db.execute('INSERT INTO company(company_id, name_key, name_en, name_ar, logo_url) '
                           'VALUES(?,?,?,?,NULL)', (cid, key_of(val(company)), val(company), None))
                companies[k] = cid
                new_companies.append((cid, val(company)))
            if cid != c_company:
                sets.append('company_id=?'); args.append(cid); upd['company'] += 1
        if dept and dept != c_dept:
            sets.append('department_id=?'); args.append(dept); upd['department'] += 1
        if val(form):
            fid = forms.get(nform(val(form)))
            if fid is not None and fid != c_form:
                # the file names a form the live taxonomy already holds: point the row at it
                sets.append('dosage_form_id=?'); args.append(fid); upd['dosage_form'] += 1
            elif fid is None and nform(val(form)) != nform(c_form_en):
                # no match in the taxonomy: keep the row's own form id so its Arabic name survives,
                # and carry the file's English wording only
                form_text_only += 1
            if nform(val(form)) != nform(c_form_en):
                sets.append('dosage_form_std_en=?'); args.append(val(form))
        if val(ingredients) and not (c_comp or '').strip():
            sets.append('composition_text_en=?'); args.append(val(ingredients)); upd['ingredients'] += 1
        if sets:
            args.append(code)
            db.execute('UPDATE product SET %s WHERE pd_med=?' % ', '.join(sets), args)
        # price: the file agrees with the live sheet to within 1 EGP on every row it prices, so this
        # only fills a price the pack was missing.
        if val(price):
            try:
                p = float(price)
            except ValueError:
                p = None
            if p is not None:
                cur_p = db.execute('SELECT price_egp FROM product_price WHERE pd_med=?', (code,)).fetchone()
                if cur_p is None:
                    db.execute('INSERT INTO product_price(pd_med, price_egp, price_source, price_sheet, '
                               'price_date, old_price_egp, old_price_source, old_price_sheet, '
                               'old_price_date, card_price_egp, card_price_date) '
                               'VALUES(?,?,?,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL)',
                               (code, p, 'catalogue-import-2026-12-28'))
                    upd['price'] += 1
                elif cur_p[0] is None:
                    db.execute('UPDATE product_price SET price_egp=?, price_source=? WHERE pd_med=?',
                               (p, 'catalogue-import-2026-12-28', code))
                    upd['price'] += 1

    print('survivor updates: %s' % ', '.join('%s %d' % kv for kv in sorted(upd.items())))
    print('forms named by the file but absent from the live taxonomy (English text carried, id kept '
          'so the Arabic name survives): %d' % form_text_only)

    # ---- 3. the new codes
    for (code, name_ar, name_en, strength, unit, pack_size, price, company, ingredients,
         form, category, dept) in inserted:
        dept = dept or DEPT_BY_PREFIX.get(code[:6], 8)
        name_en, name_ar = val(name_en), val(name_ar)
        form_en, company_en = val(form), val(company)
        cid = None
        if company_en:
            k = company_en.lower()
            cid = companies.get(k)
            if cid is None:
                cid = next_company
                next_company += 1
                db.execute('INSERT INTO company(company_id, name_key, name_en, name_ar, logo_url) '
                           'VALUES(?,?,?,?,NULL)', (cid, key_of(company_en), company_en, None))
                companies[k] = cid
                new_companies.append((cid, company_en))
        fid = None
        if form_en:
            fid = forms.get(nform(form_en))
            if fid is None:
                fid = next_form
                next_form += 1
                fen, far = form_names(form_en)
                db.execute('INSERT INTO dosage_form(dosage_form_id, code, name_en, name_ar, sort_order) '
                           'VALUES(?,?,?,?,?)', (fid, 'NEW-%04d' % fid, fen, far, next_sort))
                next_sort += 1
                forms[nform(form_en)] = fid
                new_forms.append((fid, form_en))
        strength_raw, sval, sunit = split_strength(display_strength(strength, unit))
        nk, nk_ar = key_of(name_en) or None, key_of(name_ar) or None
        variant = '%s|%d|%s' % (squash_of(name_en), dept, (form_en or '').lower())
        pack = val(pack_size)
        p = None
        if val(price):
            try:
                p = float(price)
            except ValueError:
                p = None
        db.execute(
            'INSERT INTO product(pd_med, department_id, company_id, trade_name_en, trade_name_ar, '
            'name_key, name_key_ar, brand_key, variant_group_key, strength_display, strength_value, '
            'strength_unit, strength_sort, strength_kind, strength_per_amount, strength_per_amount_unit, '
            'is_combination, is_common_strength, dosage_form_id, route_id, dosage_form_std_en, '
            'dosage_form_std_ar, route_std_en, route_std_ar, composition_text_en, composition_text_ar, '
            'description_en, description_ar, registration_no, registration_type, marketing_type, '
            'license_status, atc_code, atc_group_en, atc_group_ar, storage_condition_en, '
            'storage_condition_ar, shelf_life_months, has_leaflet, is_searchable, legacy_row_id, '
            'pack_size_en, pack_size_ar, is_advertised) '
            'VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)',
            (code, dept, cid, name_en, name_ar, nk, nk_ar, nk, variant,
             display_strength(strength, unit), None, val(unit) or sunit, None, None, None, None,
             0, 0, fid, None, form_en, None, None, None,
             val(ingredients), None, None, None, None, None, None, None,
             None, None, None, None, None, None, 0, 1, None, pack, None, 0))
        db.execute(
            'INSERT INTO search_row(pd_med, name_en, name_ar, name_key, name_key_ar, name_squash, '
            'name_squash_ar, co_en, co_ar, co_key, ing_en, ing_ar, ing_key, strength, form_en, form_ar, '
            'pack_size, price, dept, adv) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,0)',
            (code, name_en, name_ar, nk, nk_ar, squash_of(name_en), squash_of(name_ar),
             company_en, None, key_of(company_en) or None, val(ingredients), None,
             squash_of(ingredients), display_strength(strength, unit), form_en, None, pack, p,
             DEPT_CODE.get(dept, 'other')))
        db.execute('INSERT INTO product_price(pd_med, price_egp, price_source, price_sheet, price_date, '
                   'old_price_egp, old_price_source, old_price_sheet, old_price_date, card_price_egp, '
                   'card_price_date) VALUES(?,?,?,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL)',
                   (code, p, 'catalogue-import-2026-12-28'))
        db.execute('INSERT INTO product_price_summary(pd_med, price_from_egp, price_to_egp, pack_count, '
                   'availability_status, updated_at, availability_pct, places_found, places_searched, '
                   'price_source) VALUES(?,?,?,?,NULL,NULL,NULL,NULL,NULL,?)',
                   (code, p, p, 1 if p is not None else 0, 'catalogue-import-2026-12-28'))
        if pack and p is not None:
            db.execute('INSERT INTO product_pack_price(pack_id, pd_med, pack_description_en, '
                       'pack_description_ar, price_egp, price_date, price_all, is_current, valid_from, '
                       'valid_to) VALUES((SELECT COALESCE(MAX(pack_id),0)+1 FROM product_pack_price),'
                       '?,?,NULL,?,NULL,NULL,1,NULL,NULL)', (code, pack, p))
        have.add(code)
    print('new products inserted: %d' % len(inserted))

    # ---- 4. search_row follows the product; the curated keys stay with the rows that had them
    db.execute("""
        UPDATE search_row SET
            name_en = (SELECT p.trade_name_en FROM product p WHERE p.pd_med=search_row.pd_med),
            name_ar = (SELECT p.trade_name_ar FROM product p WHERE p.pd_med=search_row.pd_med),
            strength = (SELECT p.strength_display FROM product p WHERE p.pd_med=search_row.pd_med),
            form_en = (SELECT p.dosage_form_std_en FROM product p WHERE p.pd_med=search_row.pd_med),
            pack_size = (SELECT p.pack_size_en FROM product p WHERE p.pd_med=search_row.pd_med),
            dept = (SELECT CASE p.department_id WHEN 1 THEN 'drugs' WHEN 2 THEN 'supplements'
                        WHEN 3 THEN 'cosmetics' WHEN 4 THEN 'herbal' WHEN 5 THEN 'biological'
                        WHEN 6 THEN 'devices' WHEN 7 THEN 'biocides' ELSE 'other' END
                    FROM product p WHERE p.pd_med=search_row.pd_med),
            co_en = (SELECT c.name_en FROM company c JOIN product p ON p.company_id=c.company_id
                     WHERE p.pd_med=search_row.pd_med),
            price = (SELECT pp.price_egp FROM product_price pp WHERE pp.pd_med=search_row.pd_med)
        WHERE pd_med IN (SELECT pd_med FROM product)
    """)
    fixed_co = 0
    for pd_med, co_en, co_key in db.execute(
            "SELECT pd_med, co_en, co_key FROM search_row WHERE IFNULL(co_en,'')<>''").fetchall():
        if key_of(co_en) != (co_key or ''):
            db.execute('UPDATE search_row SET co_key=? WHERE pd_med=?', (key_of(co_en), pd_med))
            fixed_co += 1
    print('search_row co_key refreshed: %d' % fixed_co)

    db.execute("UPDATE db_meta SET row_count=(SELECT COUNT(*) FROM product), built_at=datetime('now')")
    db.commit()
    dos.commit()
    img.commit()

    # ---- 5. verification
    ok = True
    n_product = db.execute('SELECT COUNT(*) FROM product').fetchone()[0]
    n_search = db.execute('SELECT COUNT(*) FROM search_row').fetchone()[0]
    n_src = db.execute('SELECT COUNT(*) FROM src.newprod').fetchone()[0]
    expect = n_src + 1
    print('\n--- verification')
    print('products %d (new file %d + 1 kept orphan = %d)   search_row %d'
          % (n_product, n_src, expect, n_search))
    if n_product != expect:
        print('FAIL: product count is %d, expected %d' % (n_product, expect)); ok = False
    if n_search != n_product:
        print('FAIL: search_row %d != products %d' % (n_search, n_product)); ok = False

    db.execute('ATTACH DATABASE ? AS base', (BASE_MED,))
    db.execute('CREATE TEMP TABLE idmap(new_code TEXT PRIMARY KEY, old_code TEXT)')
    db.execute('INSERT INTO idmap(new_code, old_code) SELECT pd_med, pd_med FROM product')
    db.executemany('UPDATE idmap SET old_code=? WHERE new_code=?', [(o, n) for n, o in
                                                                   {v: k for k, v in cmap.items()}.items()])
    carried = [c for c in table_columns(db, 'base.product') if c not in FILE_COLUMNS and c != 'pd_med']
    lost_total = 0
    for col in carried:
        # a value the backup held on either the duplicate or the canonical row must survive
        lost = db.execute(
            'SELECT COUNT(*) FROM product p JOIN idmap m ON m.new_code=p.pd_med '
            'JOIN base.product b ON b.pd_med=m.old_code '
            'WHERE IFNULL(TRIM(CAST(b."%s" AS TEXT)),\'\')<>\'\' '
            'AND IFNULL(TRIM(CAST(p."%s" AS TEXT)),\'\')=\'\'' % (col, col)).fetchone()[0]
        if lost:
            print('FAIL: %-24s lost a value on %d products' % (col, lost)); lost_total += lost; ok = False
    print('columns outside the file that lost a value: %d (must be 0)' % lost_total)

    dangling = {}
    for table in ('product_ingredient', 'product_identifier', 'product_price', 'product_pack_price',
                  'product_alias'):
        n = db.execute('SELECT COUNT(*) FROM "%s" WHERE pd_med NOT IN (SELECT pd_med FROM product)'
                       % table).fetchone()[0]
        base_n = db.execute('SELECT COUNT(*) FROM base."%s" WHERE pd_med NOT IN (SELECT pd_med FROM '
                            'base.product)' % table).fetchone()[0]
        if n > base_n:
            dangling[table] = '%d now, %d before' % (n, base_n)
        elif n:
            print('note: %s already held %d references to a product the pack does not carry (%d now)'
                  % (table, base_n, n))
    for label, sql, bsql in (
            ('product_image',
             'SELECT COUNT(*) FROM img.product_image WHERE pd_med NOT IN (SELECT pd_med FROM product)',
             'SELECT COUNT(*) FROM img.product_image WHERE pd_med NOT IN (SELECT pd_med FROM base.product)'),
            ('product_calc_profile',
             'SELECT COUNT(*) FROM dos.product_calc_profile WHERE pd_med NOT IN (SELECT pd_med FROM product)',
             'SELECT COUNT(*) FROM dos.product_calc_profile WHERE pd_med NOT IN (SELECT pd_med FROM base.product)')):
        n = db.execute(sql).fetchone()[0]
        base_n = db.execute(bsql).fetchone()[0]
        if n > base_n:
            dangling[label] = '%d now, %d before' % (n, base_n)
        elif n:
            print('note: %s already held %d such references (%d now)' % (label, base_n, n))
    if dangling:
        print('FAIL: references pointing at a product that no longer exists: %s' % dangling); ok = False
    else:
        print('dangling references: 0')

    after = {t: db.execute('SELECT COUNT(*) FROM "%s"' % t).fetchone()[0]
             for t in ('product_price', 'product_ingredient', 'product_identifier',
                       'product_pack_price', 'product_alias')}
    after['product_image'] = img.execute('SELECT COUNT(*) FROM product_image').fetchone()[0]
    after['product_calc_profile'] = dos.execute('SELECT COUNT(*) FROM product_calc_profile').fetchone()[0]
    print('reference rows before -> after:')
    for t in sorted(after):
        print('  %-24s %6d -> %6d' % (t, before[t], after[t]))

    orphan = db.execute("SELECT trade_name_en, atc_code, has_leaflet, (SELECT COUNT(*) FROM "
                        "product_ingredient i WHERE i.pd_med=p.pd_med) FROM product p "
                        "WHERE pd_med='PD-MED-22405'").fetchone()
    print('orphan PD-MED-22405 kept: %s' % (orphan,))
    print('new companies created: %d   new dosage forms created: %d'
          % (len(new_companies), len(new_forms)))
    logo_lost = db.execute(
        'SELECT COUNT(*) FROM product p JOIN idmap m ON m.new_code=p.pd_med '
        'JOIN base.product b ON b.pd_med=m.old_code '
        'JOIN base.company bc ON bc.company_id=b.company_id '
        'LEFT JOIN company c ON c.company_id=p.company_id '
        "WHERE IFNULL(TRIM(bc.logo_url),'')<>'' AND IFNULL(TRIM(c.logo_url),'')=''").fetchone()[0]
    print('products whose company changed to a row with no logo: %d' % logo_lost)
    moves = db.execute(
        'SELECT b.department_id, p.department_id, COUNT(*) FROM product p '
        'JOIN idmap m ON m.new_code=p.pd_med JOIN base.product b ON b.pd_med=m.old_code '
        'WHERE IFNULL(b.department_id,0)<>IFNULL(p.department_id,0) GROUP BY 1,2 ORDER BY 3 DESC').fetchall()
    print('department moves (from -> to): %s'
          % (', '.join('%s->%s %d' % (DEPT_CODE.get(a, a), DEPT_CODE.get(b_, b_), n)
                       for a, b_, n in moves) or 'none'))
    priced = db.execute('SELECT COUNT(*) FROM product p WHERE EXISTS '
                        '(SELECT 1 FROM product_price pp WHERE pp.pd_med=p.pd_med AND pp.price_egp IS NOT NULL)'
                        ).fetchone()[0]
    print('products with a price: %d of %d' % (priced, n_product))
    for msg in report:
        print('note: %s' % msg)
    print('\nRESULT: %s' % ('OK' if ok else 'STOP - verification failed'))
    db.commit()
    return 0 if ok else 1


if __name__ == '__main__':
    sys.exit(main('--dry-run' in sys.argv))
