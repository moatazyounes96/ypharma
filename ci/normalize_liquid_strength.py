#!/usr/bin/env python3
"""One meaning for a liquid's strength columns, re-runnable on every pack build.

The owner's decision (27 Dec 2026): strength_per_amount is the VOLUME in millilitres, always.
The printed strength text is the authority for the value, because it is the product's own label.
So for every oral-liquid row:

  * the print states a concentration ("43 mg/5 ml", "0.84 g/100 ml") -> the numeric columns are
    rewritten from the print: value and unit as printed, per_amount = the millilitres printed,
    per_unit 'ml'. This is a normalisation, not a guess: the label said it.
  * the print states no concentration -> the numeric fields are cleared and the row is marked
    unverified, so the card can only give milligrams and never pours a millilitre.
  * the print states something that cannot be parsed -> quarantined, numeric fields cleared.

Usage: python3 ci/normalize_liquid_strength.py <medicines.db> [--dry-run]
Writes a liquid_strength_audit table so the result can be read back and counted.
"""
import re
import sqlite3
import sys

LIQUID_SQL = """
    lower(coalesce(route_std_en,'')) like '%oral%'
    or lower(coalesce(dosage_form_std_en,'')) like '%susp%'
    or lower(coalesce(dosage_form_std_en,'')) like '%syrup%'
    or lower(coalesce(dosage_form_std_en,'')) like '%drop%'
    or lower(coalesce(dosage_form_std_en,'')) like '%elixir%'
    or lower(coalesce(dosage_form_std_en,'')) like '%emulsion%'
    or lower(coalesce(dosage_form_std_en,'')) like '%oral solution%'
"""

# "43 mg/5 ml", "0.84 g/100 ml", "200 mcg / 0.5 ml", "125 mg/5مل"
CONC = re.compile(
    r"(\d+(?:\.\d+)?)\s*(mg|mcg|µg|ug|g)\s*/\s*(\d+(?:\.\d+)?)\s*ml", re.I)


def parse(display):
    """(value, unit, ml) exactly as the label prints them, or None."""
    if not display:
        return None
    text = (display.lower().replace("مجم", "mg").replace("ملجم", "mg")
            .replace("ميكروجرام", "mcg").replace("مل", "ml").replace("جم", "g"))
    m = CONC.search(text)
    if not m:
        return None
    value = float(m.group(1))
    unit = m.group(2).lower().replace("µg", "mcg").replace("ug", "mcg")
    ml = float(m.group(3))
    if value <= 0 or ml <= 0:
        return None
    return value, unit, ml


def main(path, dry_run=False):
    db = sqlite3.connect(path)
    db.execute("""create table if not exists liquid_strength_audit (
                    pd_med text primary key, status text, printed text,
                    value real, unit text, per_ml real, note text)""")
    rows = db.execute(
        "select pd_med, strength_display from product where " + LIQUID_SQL).fetchall()
    normalised = unverified = quarantined = 0
    for pd_med, display in rows:
        parsed = parse(display)
        if parsed:
            value, unit, ml = parsed
            if not dry_run:
                db.execute(
                    "update product set strength_value=?, strength_unit=?, strength_per_amount=?, "
                    "strength_per_amount_unit='ml', strength_kind='label' where pd_med=?",
                    (value, unit, ml, pd_med))
            status, note = "normalised", ""
            normalised += 1
        elif display and re.search(r"\d", display) and "ml" in display.lower() and "/" in display:
            # A figure that reads as a concentration ("... mg / ... ml") but does not parse - a
            # combination such as "200/40 mg/5 ml", or a garbled string: quarantined, not guessed.
            # A display that states only milligrams states no concentration, so it is unverified.
            if not dry_run:
                db.execute(
                    "update product set strength_value=null, strength_unit=null, strength_per_amount=null, "
                    "strength_per_amount_unit=null, strength_kind='quarantined' where pd_med=?", (pd_med,))
            status, note = "quarantined", display[:120]
            quarantined += 1
            parsed = (None, None, None)
        else:
            # No concentration on the label: unverified, milligrams only, never a millilitre.
            if not dry_run:
                db.execute(
                    "update product set strength_value=null, strength_unit=null, strength_per_amount=null, "
                    "strength_per_amount_unit=null, strength_kind='unverified' where pd_med=?", (pd_med,))
            status, note = "unverified", ""
            unverified += 1
            parsed = (None, None, None)
        if not dry_run:
            db.execute(
                "insert or replace into liquid_strength_audit values (?,?,?,?,?,?,?)",
                (pd_med, status, display, parsed[0], parsed[1], parsed[2], note))
    if not dry_run:
        db.commit()
    print(f"liquid rows: {len(rows)}")
    print(f"normalised from the label: {normalised}")
    print(f"unverified (label states no concentration): {unverified}")
    print(f"quarantined (unparseable figure): {quarantined}")
    return normalised, unverified, quarantined


if __name__ == "__main__":
    main(sys.argv[1], "--dry-run" in sys.argv)
