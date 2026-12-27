#!/usr/bin/env python3
"""A renal or hepatic flag has to be evidence, and the evidence has to be on the row itself.

Owner's rule (27 Dec 2026): a flag survives when the row carries renal or hepatic content somewhere a
human wrote it - its own sentence, or the sheet's renal_note/hepatic_note text. It goes only when
neither holds anything, which is the inherited case: a flag copied down from a paragraph that has
nothing to do with the row.

The pack carries no note column, so this audit reads the sentence and source_note it does carry and
leaves a row flagged when it reads like adjusted dosing even without the word (contraindicated, not
recommended, every 24 hours), because dropping those would delete real renal criteria. Those rows are
counted separately so they can be reviewed rather than silently rewritten.

Usage: python3 ci/audit_renal_flags.py <doses.db> [--apply]
"""
import collections
import sqlite3
import sys

RENAL = ("renal", "kidney", "creatinin", "crcl", "dialysis")
HEPATIC = ("hepatic", "liver", "hepat", "cirrhos")
ADJUSTED = ("contraindicat", "not recommended", "no dose adjust", "dose adjust", "reduce",
            "every 24 hour", "every 48 hour", "avoid", "caution")


def has(text, words):
    text = (text or "").lower()
    return any(w in text for w in words)


def main(path, apply=False):
    db = sqlite3.connect(path)
    db.execute("""create table if not exists renal_flag_audit (
                    rule_id text primary key, key_code text, name_en text,
                    renal_flag int, hepatic_flag int, verdict text, evidence text)""")
    rows = db.execute(
        "select rule_id, key_code, name_en, renal_flag, hepatic_flag, source_dose_text, "
        "source_freq_text, source_note, crcl_min, crcl_max from dose_rule_engine "
        "where renal_flag=1 or hepatic_flag=1"
    ).fetchall()
    counts = collections.Counter()
    dropped = collections.Counter()
    for rid, key, name, rf, hf, src, freq, note, crcl_min, crcl_max in rows:
        text = " ".join([src or "", freq or "", note or ""])
        if crcl_min is not None or crcl_max is not None:
            # A CrCl threshold on the row is renal content in the row's own data, whatever the
            # sentence says, and the pack builder drops a threshold row that carries no flag.
            verdict = "kept_crcl"
        elif has(text, RENAL + HEPATIC):
            verdict = "kept_sentence"
        elif has(text, ADJUSTED):
            verdict = "kept_adjusted_dosing"
        else:
            verdict = "dropped"
            dropped[name or key] += 1
            if apply:
                db.execute("update dose_rule_engine set renal_flag=0, hepatic_flag=0 where rule_id=?", (rid,))
        counts[verdict] += 1
        db.execute("insert or replace into renal_flag_audit values (?,?,?,?,?,?,?)",
                   (rid, key, name, rf, hf, verdict, text[:200]))
    if apply:
        db.commit()
    print(f"flagged rules: {len(rows)}")
    for k in ("kept_sentence", "kept_crcl", "kept_adjusted_dosing", "dropped"):
        print(f"  {k}: {counts[k]}")
    print("top 20 by dropped count:")
    for n, c in dropped.most_common(20):
        print(f"  {n}: {c}")
    return counts, dropped


if __name__ == "__main__":
    main(sys.argv[1], "--apply" in sys.argv)
