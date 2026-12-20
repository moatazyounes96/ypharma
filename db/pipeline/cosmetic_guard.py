"""Cosmetics exclusion guard for the dose pipeline.

The catalogue carries a category field, and the audit exports the ids whose category is "cosmetics".
A cosmetic must never get a rule_key, never enter dose_product_map and never reach the dose path.
Nothing else in the pipeline asks what a product is, so this is the only medicine test there is.

The list is a plain text file so a refresh is one command: overwrite it, and the next check re-reads it
(mtime is watched, no restart needed). One id per line, '#' starts a comment.

Refusal is loud: CosmeticRefused carries the ids and the file it read, so a future run sees that it
happened instead of the write being skipped quietly.
"""
import os

DEFAULT_PATH = '/tmp/work/cosmetics_ids.txt'
_cache = {'path': None, 'mtime': None, 'ids': frozenset()}


class CosmeticRefused(Exception):
    pass


def list_path():
    return os.environ.get('COSMETICS_LIST', DEFAULT_PATH)


def cosmetic_ids(path=None):
    p = path or list_path()
    try:
        m = os.path.getmtime(p)
    except OSError:
        # No list is a hard error: without it the guard cannot vouch for anything.
        raise CosmeticRefused('cosmetics exclusion list missing at %s - refusing to write until it exists' % p)
    if _cache['path'] != p or _cache['mtime'] != m:
        ids = set()
        with open(p, encoding='utf-8') as f:
            for line in f:
                line = line.split('#', 1)[0].strip()
                if line:
                    ids.add(int(line))
        _cache.update(path=p, mtime=m, ids=frozenset(ids))
    return _cache['ids']


def check(product_ids, what='write'):
    """Raise CosmeticRefused if any id is on the cosmetics list. Call before every map or ingredient write."""
    ids = cosmetic_ids()
    bad = sorted({int(p) for p in product_ids} & ids)
    if bad:
        raise CosmeticRefused(
            'refused %s: %d product id(s) are on the cosmetics list %s - %s. A cosmetic may not be given a '
            'rule_key, may not enter dose_product_map and may not reach the dose path.'
            % (what, len(bad), list_path(), bad[:10]))
    return True


def check_no_live_overlap(call, path=None):
    """A refresh that lists a product already switched on is a contradiction: report it, do not exclude it silently."""
    ids = sorted(cosmetic_ids(path))
    if not ids:
        return []
    live = []
    for i in range(0, len(ids), 80):
        chunk = ids[i:i + 80]
        live += call('dose_product_map?select=product_id,rule_key,rule_applies&product_id=in.(%s)' % ','.join(map(str, chunk)))
    on = [r for r in live if r.get('rule_applies')]
    if on:
        raise CosmeticRefused(
            'the cosmetics list %s contains %d product(s) that are already rule_applies=true: %s. Either the '
            'category is wrong or a product was switched on in error; resolve before using the list.'
            % (list_path(), len(on), [(r['product_id'], r['rule_key']) for r in on][:10]))
    return live
