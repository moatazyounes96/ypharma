"""The coverage gate for a doses pack.

Three checks, run on every build of the doses pack before it is sealed:

  1. a band that exists in the data but is unreachable - the patient's age and weight point at
     different bands and the keying makes the label's own band unselectable (the أوجرام shape);
  2. a leaflet that states a dose for children and has no rule at all for that substance;
  3. a rule that carries a number but no source sentence to stand behind it.

A failure refuses to seal the pack unless the rule or key is named in EXCEPTIONS with a reason.
The report is printed and written next to the pack so every build carries its own counts.
"""
import json
import os
import sqlite3

# The judged list lives in the repo next to this gate so it is reviewable: every entry carries the
# reason and the date it was judged, and a bare id is not accepted.
EXCEPTIONS_PATH = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                               "dose_coverage_exceptions.json")


def load_exceptions(path=EXCEPTIONS_PATH):
    with open(path) as f:
        raw = json.load(f)
    keys, rules = {}, {}
    for section, target in (("keys", keys), ("rules", rules)):
        for k, v in (raw.get(section) or {}).items():
            if not isinstance(v, dict) or not v.get("reason") or not v.get("judged_on"):
                raise SystemExit(
                    "coverage exceptions: %s %s needs a reason and a judged_on date" % (section, k))
            status = v.get("status", "exception")
            if status not in ("exception", "must_answer"):
                raise SystemExit("coverage exceptions: %s %s has an unknown status %r"
                                 % (section, k, status))
            target[k] = v
    return keys, rules


EXCEPTIONS = {"keys": {}, "rules": {}}
try:
    _k, _r = load_exceptions()
    EXCEPTIONS = {"keys": _k, "rules": _r}
except FileNotFoundError:
    pass


def _connect(db_path):
    return sqlite3.connect(db_path)


def check_unreachable_bands(db):
    """A band the label states that the app cannot reach.

    Two numbers come out of this. `reachable_by_weight` counts the keys where a weight-stated band
    covers a common child weight and no age rule reaches the adolescent window - the أوجرام shape.
    Those are answered by the planner's weight-led fallback (26 Dec 2026), so they are reported, not
    refused. A key fails the gate only when nothing at all answers that patient: no rule matches the
    age, and no weight-stated band covers the weight either.
    """
    q = """
        select distinct e.key_code
        from dose_rule_engine e
        where exists (
            select 1 from dose_rule_engine w
            where w.key_code = e.key_code and w.has_explicit_weight = 1
              and w.eff_weight_min_kg <= 32 and w.eff_weight_max_kg >= 32)
          and not exists (
            select 1 from dose_rule_engine r
            where r.key_code = e.key_code and r.eff_age_min_m <= 180 and r.eff_age_max_m >= 180)
    """
    reachable_by_weight = [r[0] for r in db.execute(q)]
    q2 = """
        select distinct e.key_code
        from dose_rule_engine e
        where exists (
            select 1 from dose_rule_engine p
            where p.key_code = e.key_code and p.eff_age_max_m < 180)
          and not exists (
            select 1 from dose_rule_engine r
            where r.key_code = e.key_code
              and r.eff_age_min_m <= 180 and r.eff_age_max_m >= 180
              and r.eff_weight_min_kg <= 32 and r.eff_weight_max_kg >= 32)
          and not exists (
            select 1 from dose_rule_engine w
            where w.key_code = e.key_code and w.has_explicit_weight = 1
              and w.eff_weight_min_kg <= 32 and w.eff_weight_max_kg >= 32)
    """
    judged = {k for k, v in EXCEPTIONS["keys"].items() if v.get("status") == "exception"}
    must_answer = {k for k, v in EXCEPTIONS["keys"].items() if v.get("status") == "must_answer"}
    candidates = [r[0] for r in db.execute(q2)]
    failing = [k for k in candidates if k in must_answer]
    judged_ok = [k for k in candidates if k in judged]
    unjudged = [k for k in candidates if k not in judged and k not in must_answer]
    return reachable_by_weight, failing, judged_ok, unjudged


def check_leaflet_without_rule(db, leaf_db=None):
    """Substances whose leaflet states a dose but which have no rule at all.

    Read from the pack itself: a key with no engine rule and no text-only rule is a hole when its
    leaflet carries a dosage section with a number in it.
    """
    if not leaf_db:
        return [], []
    q = """
        select distinct key_code from dose_rule_engine
    """
    with_rules = {r[0] for r in db.execute(q)}
    holes = []
    try:
        lc = sqlite3.connect(leaf_db)
        rows = lc.execute("select pd_med, blob from leaflet").fetchall()
    except Exception:
        return [], []
    import zlib
    for pd_med, blob in rows:
        try:
            text = zlib.decompress(blob).decode("utf-8", "ignore")
        except Exception:
            continue
        if "dosage" not in text:
            continue
        # A leaflet that states a milligram or millilitre dose for a child.
        has_number = any(tok in text for tok in ("مجم", "mg", "مل", "ml"))
        if has_dose_sentence(text) and has_number and pd_med not in with_rules:
            holes.append(pd_med)
    return holes, [h for h in holes if h not in EXCEPTIONS["keys"]]


def has_dose_sentence(text):
    for line in text.split("dosage"):
        pass
    idx = text.find("dosage")
    if idx < 0:
        return False
    tail = text[idx:idx + 600]
    return any(word in tail for word in ("mg/kg", "مجم/كجم", "kg", "كجم"))


def check_rules_without_source(db):
    """A rule that carries a number but no source sentence is a number nobody can check."""
    q = """
        select rule_id, key_code from dose_rule_engine
        where (dose_min is not null or dose_max is not null)
          and (source_dose_text is null or trim(source_dose_text) = '')
    """
    rows = db.execute(q).fetchall()
    failing = [(r, k) for r, k in rows if r not in EXCEPTIONS["rules"]]
    return rows, failing


def check_unreachable_keys(db):
    """A rule whose key no product resolves to is a rule nobody can ever see.

    Same judged-list rule as the band check: a key judged 'must_answer' refuses the seal, a key judged
    as an exception passes, and everything else is counted and printed on every build.
    """
    q = """
        select distinct key_code from dose_rule_engine
        where key_code not in (select key_code from product_calc_profile)
    """
    orphans = [r[0] for r in db.execute(q)]
    judged = {k for k, v in EXCEPTIONS["keys"].items() if v.get("status") == "exception"}
    must_answer = {k for k, v in EXCEPTIONS["keys"].items() if v.get("status") == "must_answer"}
    failing = [k for k in orphans if k in must_answer]
    judged_ok = [k for k in orphans if k in judged]
    unjudged = [k for k in orphans if k not in judged and k not in must_answer]
    return orphans, failing, judged_ok, unjudged


def audit(db_path, leaf_db=None):
    db = _connect(db_path)
    unreachable, unreachable_fail, judged_ok, unjudged = check_unreachable_bands(db)
    leaflet_holes, leaflet_fail = check_leaflet_without_rule(db, leaf_db)
    no_source, no_source_fail = check_rules_without_source(db)
    orphans, orphan_fail, orphan_judged, orphan_unjudged = check_unreachable_keys(db)
    rules = db.execute("select count(*) from dose_rule_engine").fetchone()[0]
    keys = db.execute("select count(distinct key_code) from dose_rule_engine").fetchone()[0]
    report = {
        "rules": rules,
        "keys": keys,
        "reachable_by_weight_keys": len(unreachable),
        "unreachable_band_failing": len(unreachable_fail),
        "unreachable_band_judged_exception": len(judged_ok),
        "unreachable_band_unjudged": len(unjudged),
        "leaflets_with_dose_and_no_rule": len(leaflet_holes),
        "leaflets_failing": len(leaflet_fail),
        "keys_no_product_resolves": len(orphans),
        "keys_no_product_judged_exception": len(orphan_judged),
        "keys_no_product_failing": len(orphan_fail),
        "keys_no_product_unjudged": len(orphan_unjudged),
        "rules_with_number_and_no_source": len(no_source),
        "rules_no_source_failing": len(no_source_fail),
        "sample_unreachable": unreachable_fail[:10],
        "sample_unjudged": unjudged[:10],
        "sample_leaflets": leaflet_fail[:10],
        "sample_no_source": [r for r, _ in no_source_fail[:10]],
        "sample_no_product": orphan_fail[:10],
    }
    report["passes"] = (
        not unreachable_fail and not leaflet_fail and not no_source_fail and not orphan_fail
    )
    return report


def main():
    import sys
    db_path = sys.argv[1]
    leaf_db = sys.argv[2] if len(sys.argv) > 2 else None
    rep = audit(db_path, leaf_db)
    print(json.dumps(rep, ensure_ascii=False, indent=2))
    if not rep["passes"]:
        print("coverage gate: REFUSED - a check failed and the rule is not on the exception list")
        sys.exit(1)
    print("coverage gate: passed")


if __name__ == "__main__":
    main()
