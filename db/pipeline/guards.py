"""Write-path guard for product_ingredients.

The database constraint in db/migrations/dose-0086_excipient_guard.sql cannot be installed yet (no DDL path),
so the same rule is enforced here, before any row reaches the table: a row whose origin says excipient, or whose
name is an excipient beyond doubt, may not be written into product_ingredients.

Every script that writes product_ingredients must call safe_insert() instead of posting directly.
"""
import sys
sys.path.insert(0, '/tmp/work')
import cosmetic_guard  # the cosmetics exclusion guard: a cosmetic may never become a doseable product

EXCIPIENT_ORIGIN_PREFIX = 'excipient'

# names that cannot be an active ingredient under any product (the 65 name-lookalikes such as carboxymethylcellulose
# sodium, hypromellose, povidone, erythromycin stearate and the iron sucrose complexes are deliberately NOT here)
KNOWN_EXCIPIENTS = {
    'lactose monohydrate', 'lactose', 'lactose anhydrous', 'anhydrous lactose', 'sucrose', 'propylene glycol',
    'citric acid anhydrous', 'citric acid', 'citric acid monohydrate', 'citric acid, anhydrous', 'methyl paraben',
    'propyl paraben', 'methylparaben', 'saccharin sodium', 'aspartame (e951)', 'strawberry flavor', 'orange flavour',
    'banana flavour', 'flavor', 'polysorbate', 'polysorbate 80', 'polysorbate 20', 'polysorbate 80 (e433)',
    'stearyl alcohol', 'cetostearyl alcohol', 'silicon dioxide', 'colloidal silicon dioxide', 'edetate disodium',
    'edetate disodium (edta)', 'anhydrous eucerine (contains lanolin)', 'lauryl sulphoacetate sodium', 'talc',
    'titanium dioxide', 'magnesium stearate', 'maize starch', 'starch', 'pregelatinized starch',
    'microcrystalline cellulose', 'croscarmellose sodium', 'sodium starch glycolate', 'crospovidone',
    'colloidal anhydrous silica', 'water for injections', 'purified water', 'sodium hydroxide',
    'hydrochloric acid', 'gelatin', 'macrogol', 'macrogol 6000', 'triethyl citrate', 'benzalkonium chloride',
    'xylitol', 'sucralose', 'xanthan gum', 'flavourings',
}


class ExcipientRowRefused(Exception):
    pass


def check_rows(rows):
    """Raise before anything is written if any row is an excipient."""
    bad = []
    for r in rows:
        origin = (r.get('origin') or '').strip().lower()
        name = (r.get('ingredient_en') or '').strip().lower()
        if origin.startswith(EXCIPIENT_ORIGIN_PREFIX):
            bad.append((r.get('product_id'), name, 'origin says excipient'))
        elif name in KNOWN_EXCIPIENTS:
            bad.append((r.get('product_id'), name, 'name is a known excipient'))
    if bad:
        raise ExcipientRowRefused(
            'refused %d row(s): product_ingredients may not hold an excipient - %s' % (len(bad), bad[:5]))
    return True


def safe_insert(call, rows):
    """call is the POST helper of the calling script: call(table, rows)."""
    check_rows(rows)
    cosmetic_guard.check([r['product_id'] for r in rows], what='ingredient insert')
    return call('product_ingredients', rows)


def safe_map_write(call, product_id, payload, table='dose_product_map'):
    """Every dose_product_map write goes through here so a cosmetic can never be given a rule_key or switched on."""
    cosmetic_guard.check([product_id], what='%s write for product %s' % (table, product_id))
    return call('%s?product_id=eq.%s' % (table, product_id), payload, method='PATCH')
