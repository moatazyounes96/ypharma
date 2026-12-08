#!/usr/bin/env python3
"""Refuse a dose product map that stores a concentration a form cannot hold.

The map once carried mg/mL on tablets, capsules and other solid forms, and a catalogue row that
covers two presentations (a tablet and an IV infusion, say) donated one presentation's concentration
to the other. Both printed a volume that no label supports, so this guard fails the build instead of
warning about it: run it over a freshly built map and a non-zero exit means the map must not ship.

Rules, each a refusal:
  1. a form that cannot hold a volume (tablet, capsule, vial, ampoule, suppository, inhaler, patch,
     dry powder for injection) must have no concentration;
  2. a row whose form names two presentations must have no concentration, because there is no way to
     say which presentation the figure belongs to;
  3. a liquid row whose own strength text states a per-volume figure must match it, which is how the
     base-versus-salt error (209.6 mg of dihydrate per 5 mL stored as 41.92 instead of 40) is caught.

Rows whose strength text states no per-volume figure are counted and reported, not refused: that is
a sourcing question for a person, not a build error.

usage:
  python3 tools/dose_map_guard.py --map map.jsonl --products products.jsonl
  python3 tools/dose_map_guard.py --map map.jsonl --products products.jsonl --json

Dump the two inputs with:
  select product_id, rule_key, rule_applies, concentration_mg_per_ml from public.dose_product_map;
  select seq, dosage_form_en, dosage_form_short_en, strength_text_en, composition_text_en from public.products;
(one JSON object per line; a JSON array of objects is accepted too)
"""
from __future__ import annotations

import argparse
import json
import re
import sys

NO_VOLUME_FORM = re.compile(
    r'tablet|tab\.|capsule|cap\.|granul|sachet|vial|ampoule|suppositor|pessar|inhaler|inhalation|'
    r'patch|implant|powder for (?:injection|infusion)|dry powder for injection|ointment|cream|gel\b|'
    r'shampoo|lotion|nail|eye drop|ear drop|nasal spray|pessary|lozenge|pastille',
    re.I)
LIQUID_FORM = re.compile(r'susp|syrup|solut|drop|reconstitut|elixir|emulsion|infusion', re.I)
TWO_PRESENTATIONS = re.compile(
    r'tablet.*(?:susp|syrup|solut|infusion|injection)|(?:susp|syrup|solut|infusion|injection).*tablet|'
    r'capsule.*(?:susp|solut|infusion|injection)|(?:susp|solut|infusion|injection).*capsule',
    re.I)


class Refused(Exception):
    """A map row that must not ship."""


def stated_per_ml(strength_text: str, composition_text: str | None = None) -> float | None:
    """The per-millilitre strength the row itself states, or None."""
    t = strength_text or ''
    m = re.search(r'(\d+(?:\.\d+)?)\s*mg\s*/\s*(\d+(?:\.\d+)?)\s*ml', t, re.I)
    if m and 0 < float(m.group(2)) <= 100:
        return round(float(m.group(1)) / float(m.group(2)), 4)
    m = re.search(r'(\d+(?:\.\d+)?)\s*mg\s*/\s*ml', t, re.I)
    if m:
        return round(float(m.group(1)), 4)
    c = composition_text or ''
    m = re.search(r'each\s+ml\s+contains[^.]{0,120}?equivalent\s+to\s+(\d+(?:\.\d+)?)\s*mg', c, re.I)
    if m:
        return round(float(m.group(1)), 4)
    m = re.search(r'each\s+ml\s+contains[^.]{0,120}?(\d+(?:\.\d+)?)\s*mg', c, re.I)
    if m:
        return round(float(m.group(1)), 4)
    m = re.search(r'(\d+(?:\.\d+)?)\s*mg\s+per\s+(?:1\s*)?ml', c, re.I)
    if m:
        return round(float(m.group(1)), 4)
    return None


def check_row(product: dict, concentration) -> str:
    """Return 'ok' | 'unverified', or raise Refused. Called by the map generator before it writes."""
    if concentration is None:
        return 'ok'
    form = ' '.join(filter(None, [product.get('dosage_form_en'), product.get('dosage_form_short_en')]))
    if TWO_PRESENTATIONS.search(form):
        raise Refused(f"form names two presentations ({form.strip()}); a concentration cannot be "
                      f"attributed to one of them")
    if NO_VOLUME_FORM.search(form) and not LIQUID_FORM.search(form):
        raise Refused(f"form cannot hold a volume ({form.strip()}); it must carry no mg/mL")
    stated = stated_per_ml(product.get('strength_text_en'), product.get('composition_text_en'))
    if stated is None:
        return 'unverified'
    if abs(float(concentration) - stated) > 0.02 * max(1.0, stated):
        raise Refused(f"stored {concentration} mg/mL disagrees with the row's own {stated} mg/mL "
                      f"(base versus salt, or a mis-store)")
    return 'ok'


def load(path: str) -> list[dict]:
    text = open(path, encoding='utf-8').read().strip()
    if not text:
        return []
    if text[0] == '[':
        return json.loads(text)
    return [json.loads(line) for line in text.splitlines() if line.strip()]


def main(argv: list[str]) -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument('--map', required=True, help='dose_product_map rows as JSON lines')
    ap.add_argument('--products', required=True, help='products rows as JSON lines')
    ap.add_argument('--json', action='store_true')
    args = ap.parse_args(argv)

    products = {p['seq']: p for p in load(args.products)}
    rows = load(args.map)
    refused, unverified, checked = [], [], 0
    for r in rows:
        if r.get('concentration_mg_per_ml') is None:
            continue
        checked += 1
        product = products.get(r.get('product_id'))
        if product is None:
            refused.append((r.get('product_id'), 'no products row for this product_id'))
            continue
        try:
            if check_row(product, r['concentration_mg_per_ml']) == 'unverified':
                unverified.append(r['product_id'])
        except Refused as e:
            refused.append((r.get('product_id'), str(e)))

    summary = {'rows_with_concentration': checked, 'refused': len(refused),
               'unverified': len(unverified), 'refusals': refused}
    if args.json:
        print(json.dumps(summary, ensure_ascii=False))
    else:
        print(f"rows with a concentration: {checked}")
        print(f"unverified (no per-volume figure in the row): {len(unverified)}")
        print(f"refused: {len(refused)}")
        for pid, why in refused:
            print(f"  REFUSE {pid}: {why}")
    return 1 if refused else 0


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
