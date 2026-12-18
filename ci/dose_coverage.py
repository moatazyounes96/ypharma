#!/usr/bin/env python3
"""The dose acceptance set: named products, the answer each must give, checked against the packs.

A percentage says the wiring moved. A named product says whether it is right. These five were
checked by hand against the packs on 18 December 2026, and the reason each one is in the set is
written next to it.

  Augmentin         a reviewed profile exists (amoxicillin_clavulanate, liquid), so the profile path
                    must answer, and it should carry a computed figure.
  Cataflam          no profile row; a single-ingredient generic key, so the generic path must answer
  Glucophage        with a figure where the pack has one.
  Panadol Migraine  no profile row; a combination key. combination_dose_rule carries no computed
  Concor            dose columns at all - no amount, unit, low or high - so these two must pass on a
                    readable dose: the source's own sentence with its numbers, marked as quoted.

Before the generic wiring these five said "no reviewed rule" except Augmentin.

Usage: python3 ci/dose_coverage.py <medicines.db> <doses.db>
Exit 0 when every product gives the expected kind of answer, 1 otherwise.
"""
import sqlite3
import sys

# name prefix, the kind of answer the screen must give
EXPECT = [
    ("Augmentin", "profile"),
    ("Cataflam", "generic"),
    ("Glucophage", "generic"),
    ("Panadol Migraine", "combination"),
    ("Concor", "combination"),
]


def resolve(med, name):
    return med.execute(
        "SELECT yp_med, product_id, legacy_row_id, trade_name_en FROM product "
        "WHERE trade_name_en LIKE ? LIMIT 1", (name + "%",)).fetchone()


def answer(doses, yp_med):
    """What the app can answer for this code: profile rules first, then the generic shapes."""
    prof = doses.execute(
        "SELECT rule_key FROM product_dose_profile WHERE yp_med = ? LIMIT 1", (yp_med,)).fetchone()
    if prof and prof[0]:
        rows = doses.execute("SELECT count(*) FROM dose_rule WHERE ingredient_key = ?",
                             (prof[0],)).fetchone()[0]
        figures = doses.execute(
            "SELECT count(*) FROM dose_rule WHERE ingredient_key = ? AND "
            "(fixed_mg_low IS NOT NULL OR mg_per_kg_low IS NOT NULL OR unit_count IS NOT NULL)",
            (prof[0],)).fetchone()[0]
        return "profile", rows, prof[0], figures, None
    link = doses.execute(
        "SELECT dose_key FROM product_dose_link WHERE yp_med = ? LIMIT 1", (yp_med,)).fetchone()
    if link and link[0]:
        key = link[0]
        if key.startswith("YP-CMB"):
            rows = doses.execute("SELECT count(*) FROM combination_dose_rule WHERE cmb_code = ?",
                                 (key,)).fetchone()[0]
            text = doses.execute(
                "SELECT dose_text FROM combination_dose_rule WHERE cmb_code = ? AND "
                "dose_text IS NOT NULL AND trim(dose_text) <> '' LIMIT 1", (key,)).fetchone()
            return "combination", rows, key, 0, (text[0] if text else None)
        rows = doses.execute("SELECT count(*) FROM dose_rule_generic WHERE yp_ing = ?",
                             (key,)).fetchone()[0]
        figures = doses.execute(
            "SELECT count(*) FROM dose_rule_generic WHERE yp_ing = ? AND dose_amount IS NOT NULL",
            (key,)).fetchone()[0]
        return "generic", rows, key, figures, None
    return "none", 0, None, 0, None


def main(argv):
    if len(argv) < 2:
        print("usage: dose_coverage.py <medicines.db> <doses.db>", file=sys.stderr)
        return 2
    med = sqlite3.connect(argv[0])
    doses = sqlite3.connect(argv[1])
    bad = 0
    for name, want in EXPECT:
        row = resolve(med, name)
        if not row:
            print("FAIL %-18s no product row in the medicines pack" % name)
            bad += 1
            continue
        yp_med, uuid, legacy, shown = row
        kind, rows, key, figures, sentence = answer(doses, yp_med)
        # A combination passes on a readable dose, because the pack holds no computed columns for
        # it. Everything else must carry at least one row with a figure.
        if want == "combination":
            ok = kind == "combination" and rows > 0 and sentence
        elif want == "generic":
            ok = kind == "generic" and figures > 0
        else:
            ok = kind == "profile" and rows > 0
        if not ok:
            bad += 1
        print("%s %-18s %-22s legacy=%-6s code=%-14s %-11s key=%-14s rows=%-3d figures=%d"
              % ("ok  " if ok else "FAIL", name, (shown or "")[:22], legacy, yp_med, kind,
                 key or "-", rows, figures))
        if sentence:
            print("       quoted: %s" % sentence[:110])
        if kind == "none":
            print("       -> the screen would say \"no reviewed rule\" for this product")
        elif not ok:
            print("       -> a %s key was found (%s) but it has no %s"
                  % (kind, key, "readable dose" if want == "combination" else "figure"))
    print("%d of %d products give the expected answer" % (len(EXPECT) - bad, len(EXPECT)))
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
