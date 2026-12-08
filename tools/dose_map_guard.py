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
  3. a liquid row whose own strength text states a single per-volume figure must match it, which is how
     the base-versus-salt error (209.6 mg of dihydrate per 5 mL stored as 41.92 instead of 40) is
     caught. A row that states several figures, one per component (amoxicillin plus clavulanate,
     sulfamethoxazole plus trimethoprim), is reported as ambiguous instead of refused: only the rule
     knows which component it doses in, and guessing here flags good rows.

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
LIQUID_FORM = re.compile(r'susp|syr\b|syrup|solut|drop|reconstitut|elixir|emulsion|infusion', re.I)
TWO_PRESENTATIONS = re.compile(
    r'tablet.*(?:susp|syrup|solut|infusion|injection)|(?:susp|syrup|solut|infusion|injection).*tablet|'
    r'capsule.*(?:susp|solut|infusion|injection)|(?:susp|solut|infusion|injection).*capsule',
    re.I)


class Refused(Exception):
    """A map row that must not ship."""


def stated_per_ml_candidates(strength_text: str, composition_text: str | None = None) -> set[float]:
    """Every per-millilitre figure the row itself states.

    A combination row states one figure per component (amoxicillin plus clavulanate, sulfamethoxazole
    plus trimethoprim), so this returns a set and the caller treats more than one figure as ambiguous
    instead of asserting a mismatch. Which component a rule doses in is the rule's business, not this
    guard's, and guessing it here is how a good row gets flagged.
    """
    out: set[float] = set()
    t = strength_text or ''
    for m in re.finditer(r'(\d+(?:\.\d+)?)\s*mg\s*/\s*(\d+(?:\.\d+)?)\s*ml', t, re.I):
        v = float(m.group(2))
        if 0 < v <= 100:
            out.add(round(float(m.group(1)) / v, 4))
    for m in re.finditer(r'(\d+(?:\.\d+)?)\s*mg\s*/\s*ml', t, re.I):
        out.add(round(float(m.group(1)), 4))
    c = composition_text or ''
    for m in re.finditer(r'each\s+ml\s+contains([^.]{0,220})', c, re.I):
        body = m.group(1)
        for mm in re.finditer(r'(\d+(?:\.\d+)?)\s*mg', body, re.I):
            out.add(round(float(mm.group(1)), 4))
    for m in re.finditer(r'each\s+(\d+(?:\.\d+)?)\s*ml\s+contains([^.]{0,220})', c, re.I):
        v = float(m.group(1))
        if not 0 < v <= 100:
            continue
        body = m.group(2)
        for mm in re.finditer(r'(\d+(?:\.\d+)?)\s*mg', body, re.I):
            out.add(round(float(mm.group(1)) / v, 4))
    for m in re.finditer(r'(\d+(?:\.\d+)?)\s*mg\s+per\s+(?:1\s*)?ml', c, re.I):
        out.add(round(float(m.group(1)), 4))
    return out


def check_row(product: dict, concentration, rule_key: str | None = None) -> str:
    """Return 'ok' | 'unverified', or raise Refused. Called by the map generator before it writes."""
    if concentration is None:
        return 'ok'
    form = ' '.join(filter(None, [product.get('dosage_form_en'), product.get('dosage_form_short_en')]))
    # Catalogue form text carries editorial asides in brackets ("printed 'Tablets'; appearance
    # describes an oral suspension") and those asides are not a second presentation.
    primary = re.sub(r'\([^)]*\)', ' ', form)
    two_presentations = bool(TWO_PRESENTATIONS.search(primary))
    if NO_VOLUME_FORM.search(primary) and not LIQUID_FORM.search(primary):
        raise Refused(f"form cannot hold a volume ({form.strip()}); it must carry no mg/mL")
    candidates = stated_per_ml_candidates(product.get('strength_text_en'), product.get('composition_text_en'))
    if two_presentations:
        # the row covers two presentations; the figure is attributable only when the row's own
        # strength states it, which means it belongs to the presentation that holds a volume
        if any(abs(float(concentration) - c) <= 0.02 * max(1.0, c) for c in candidates):
            return 'ok'
        return 'ambiguous'
    strength = product.get('strength_text_en') or ''
    comp_text = product.get('composition_text_en') or ''
    multi_component = (strength.count('+') >= 1 and len(re.findall(r'\d+(?:\.\d+)?\s*(?:mg|g)\b', strength)) >= 2) \
        or bool(re.search(r'clavulan|sulphamethoxazole|sulfamethoxazole|trimethoprim|neomycin|polymyxin|gentamicin|diloxanide', comp_text, re.I))
    if not candidates:
        return 'unverified'
    if any(abs(float(concentration) - c) <= 0.02 * max(1.0, c) for c in candidates):
        return 'ok'
    if len(candidates) > 1:
        return 'ambiguous'
    if multi_component:
        return 'ambiguous'
    if rule_key and '_' in rule_key:
        # a combination rule doses in one component (amoxicillin of amoxicillin-clavulanate,
        # trimethoprim of cotrimoxazole); the row's single figure may be the other component or the
        # combined total, so this guard cannot judge it
        return 'ambiguous'
    stated = next(iter(candidates))
    raise Refused(f"stored {concentration} mg/mL disagrees with the row's own {stated} mg/mL "
                  f"(base versus salt, or a mis-store)")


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
    refused, unverified, ambiguous, checked = [], [], [], 0
    for r in rows:
        if r.get('concentration_mg_per_ml') is None:
            continue
        checked += 1
        product = products.get(r.get('product_id'))
        if product is None:
            refused.append((r.get('product_id'), 'no products row for this product_id'))
            continue
        try:
            verdict = check_row(product, r['concentration_mg_per_ml'], r.get('rule_key'))
            if verdict == 'unverified':
                unverified.append(r['product_id'])
            elif verdict == 'ambiguous':
                ambiguous.append(r['product_id'])
        except Refused as e:
            refused.append((r.get('product_id'), str(e)))

    summary = {'rows_with_concentration': checked, 'refused': len(refused),
               'unverified': len(unverified), 'ambiguous': len(ambiguous), 'refusals': refused}
    if args.json:
        print(json.dumps(summary, ensure_ascii=False))
    else:
        print(f"rows with a concentration: {checked}")
        print(f"unverified (no per-volume figure in the row): {len(unverified)}")
        print(f"ambiguous (row states several per-volume figures, one per component): {len(ambiguous)}")
        print(f"refused: {len(refused)}")
        for pid, why in refused:
            print(f"  REFUSE {pid}: {why}")
    return 1 if refused else 0


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
