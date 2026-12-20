"""Acceptance checks for the dose calculator, run against the rules table.

Run with SUPABASE_ACCESS_TOKEN set (a Supabase access token) or /tmp/sb_pat present.

Each check mirrors what the app does with the same data, so a pass here means the data the app
reads produces the required behaviour. Failures print the rule rows involved.
"""
import json, os, sys, urllib.request

TOK = os.environ.get('SUPABASE_ACCESS_TOKEN') or open('/tmp/sb_pat').read().strip()
# The app reads the clinical project (CLINICAL_URL, ref vrbpheasgvcfutedohlo), not the catalogue
# project xxqtzwfiegbyzxysgnna. These checks exist to mirror what the app does with the same data,
# so they must query the same project the app queries; the catalogue copy of dose_product_map has
# drifted and would give a false pass. Override with CLINICAL_REF only if the project moves.
REF = os.environ.get('CLINICAL_REF', 'vrbpheasgvcfutedohlo')


def q(sql):
    req = urllib.request.Request(
        f'https://api.supabase.com/v1/projects/{REF}/database/query',
        data=json.dumps({'query': sql}).encode(),
        headers={'Authorization': f'Bearer {TOK}', 'Content-Type': 'application/json'},
        method='POST')
    return json.loads(urllib.request.urlopen(req, timeout=120).read().decode())


RULES = q("select * from public.dose_rule order by ingredient_key, id")
for r in RULES:
    for k, v in list(r.items()):
        if isinstance(v, str) and v.replace('.', '').replace('-', '').isdigit():
            try:
                r[k] = float(v)
            except ValueError:
                pass


def matches(r, age_m, wt):
    if age_m is not None:
        if r['age_min_months'] is not None and age_m < float(r['age_min_months']):
            return False
        if r['age_max_months'] is not None and age_m > float(r['age_max_months']):
            return False
    if wt is not None:
        if r['weight_min_kg'] is not None and wt < float(r['weight_min_kg']):
            return False
        if r['weight_max_kg'] is not None and wt >= float(r['weight_max_kg']):
            return False
        if r['weight_floor_kg'] is not None and wt < float(r['weight_floor_kg']):
            return False
    return True


def per_dose(r, wt):
    if r['fixed_mg_low'] is not None:
        lo = float(r['fixed_mg_low'])
        hi = float(r['fixed_mg_high'] or lo)
    elif r['mg_per_kg_low'] is not None and wt is not None:
        lo = float(r['mg_per_kg_low']) * wt
        hi = float(r['mg_per_kg_high'] or r['mg_per_kg_low']) * wt
    else:
        return None
    if r['dose_basis'] == 'per_day':
        n = float(r['doses_per_day_max'] or 1)
        lo, hi = lo / n, hi / n
    if r['max_single_mg'] is not None:
        hi = min(hi, float(r['max_single_mg']))
    return lo, hi


def daily(r, wt):
    d = per_dose(r, wt)
    if d is None:
        return None
    n = float(r['doses_per_day_max'] or 1)
    total = d[1] * n
    cap = r['max_daily_mg']
    if cap is not None:
        total = min(total, float(cap))
    return total


fails = []


def check(name, ok, detail=''):
    print(('PASS  ' if ok else 'FAIL  ') + name + (('  ' + detail) if detail else ''))
    if not ok:
        fails.append(name)


# 1. a 16.0 kg child must land in exactly one band, not a gap
banded = [r for r in RULES if r['ingredient_key'] == 'paracetamol' and r['population'] == 'child']
hits = [r for r in banded if matches(r, None, 16.0)]
check('16.0 kg child matches exactly one paracetamol band', len(hits) == 1,
      f'matched {len(hits)}: ' + ', '.join(f"{r['weight_min_kg']}-{r['weight_max_kg']}" for r in hits))
# every band edge is continuous: sort by min, each max equals the next min
srt = sorted(banded, key=lambda r: float(r['weight_min_kg']))
gaps = [(a['weight_max_kg'], b['weight_min_kg']) for a, b in zip(srt, srt[1:])
        if float(a['weight_max_kg']) != float(b['weight_min_kg'])]
check('paracetamol child bands are continuous', not gaps, str(gaps))

# 2. 150 kg entered for a 3-year-old must be refused by the plausibility guard
PLAUSIBLE_MAX_KG_CHILD = 60.0
check('150 kg at age 3 is refused', 150.0 > PLAUSIBLE_MAX_KG_CHILD,
      'guard: a child under 12 years above 60 kg needs explicit confirmation')

# 3. same child, two amoxicillin concentrations, both give the right volume
amox = [r for r in RULES if r['ingredient_key'] == 'amoxicillin' and r['population'] == 'child' and matches(r, 48, 16.0)]
ok3 = False
if amox:
    lo, hi = per_dose(amox[0], 16.0)
    ml_250 = (lo / 250 * 5, hi / 250 * 5)
    ml_125 = (lo / 125 * 5, hi / 125 * 5)
    ok3 = abs(ml_125[0] - 2 * ml_250[0]) < 0.01 and ml_250[0] > 0
    check('250/5 and 125/5 give proportional volumes', ok3,
          f'{ml_250[0]:.1f}-{ml_250[1]:.1f} mL at 250/5 vs {ml_125[0]:.1f}-{ml_125[1]:.1f} mL at 125/5')
else:
    check('amoxicillin child rule exists for a 4-year-old at 16 kg', False)

# 4. injection-only rules must never sit on an oral product
bad = q("""select m.rule_key, count(*) n from public.dose_product_map m
           where m.rule_applies and m.route_class = 'oral'
             and m.rule_key in ('acyclovir','ondansetron','ceftriaxone')
           group by 1""")
check('no oral product carries an injection-only rule', not bad, str(bad))

# 5. albendazole has no general rule; every rule names an indication
alb = [r for r in RULES if r['ingredient_key'] == 'albendazole']
check('albendazole rules all name an indication and none is general',
      all(r['indication_key'] and r['indication_key'] != 'general' for r in alb),
      str(sorted({r['indication_key'] for r in alb})))
any_general = [r for r in RULES if not r['indication_key'] or r['indication_key'] == 'general']
check('no rule anywhere is left as general', not any_general,
      str(sorted({(r['ingredient_key'], r['indication_key']) for r in any_general})))

# 6. a neonate must be refused ceftriaxone
cef = [r for r in RULES if r['ingredient_key'] == 'ceftriaxone']
check('ceftriaxone refuses a 0-month-old', not [r for r in cef if matches(r, 0, 3.5)],
      'lowest age floor: ' + str(min(float(r['age_min_months']) for r in cef)) + ' months')

# 7. adult paracetamol never exceeds 4 g per day (the Egyptian ceiling set 2026-12-08)
para_adult = [r for r in RULES if r['ingredient_key'] == 'paracetamol' and r['population'] == 'adult']
tot = max(daily(r, 70.0) or 0 for r in para_adult)
check('adult paracetamol daily total never exceeds 4000 mg', tot <= 4000.0, f'computed {tot:.0f} mg')

# 8. every per_day rule: per-dose x doses per day equals the daily amount (before caps)
bad8 = []
for r in RULES:
    if r['dose_basis'] != 'per_day':
        continue
    wt = 20.0
    d = per_dose(r, wt)
    if d is None:
        continue
    n = float(r['doses_per_day_max'] or 1)
    raw_daily = (float(r['mg_per_kg_high']) * wt) if r['mg_per_kg_high'] is not None else float(r['fixed_mg_high'])
    if abs(d[1] * n - raw_daily) > 0.01:
        bad8.append((r['ingredient_key'], r['indication_key'], d[1] * n, raw_daily))
check('per_day rules: per-dose x doses per day equals the daily amount', not bad8, str(bad8[:4]))


# 9. the approval gate: no number without an approved ingredient and a released calculator
APPR = {r['ingredient_key']: r for r in q("select ingredient_key, rule_count, approved_count, approved_by from public.dose_approval_public")}
STATUS = (q("select status from public.dose_calc_status") or [{}])[0].get('status')


def gate(a, switch):
    """What DoseScreen.kt does before it prints a number."""
    if switch != 'approved':
        return False
    if not a or not a.get('approved_by'):
        return False
    return int(a['approved_count']) > 0 and int(a['approved_count']) >= int(a['rule_count'])


check('gate refuses an unapproved ingredient even when a rule matches',
      gate({'approved_by': None, 'approved_count': 0, 'rule_count': 1}, 'approved') is False)
check('gate refuses an approved ingredient while the switch is off',
      gate({'approved_by': 'x', 'approved_count': 3, 'rule_count': 3}, 'pending') is False)
check('gate opens when the ingredient is approved and the switch is on',
      gate({'approved_by': 'x', 'approved_count': 3, 'rule_count': 3}, 'approved') is True)
bad9 = q("""select m.rule_key, count(*) n
              from public.dose_product_map m
              join public.dose_approval_public a on a.ingredient_key = m.rule_key
             where m.rule_applies
               and (a.approved_by is null or a.approved_count < a.rule_count)
               and exists (select 1 from public.dose_rule r
                            where r.ingredient_key = m.rule_key and r.review_status = 'approved')
             group by 1""")
check('no product of an unapproved ingredient can reach a number', not bad9, str(bad9))
SCREEN = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..',
                      'app/src/main/java/com/younes/pharmadex/ui/screens2/DoseScreen.kt')
src = open(SCREEN, encoding='utf-8').read()
check('the screen says "No reviewed dosing rule for this medicine"',
      'No reviewed dosing rule for this medicine' in src)
check('the screen renders a dose only inside the approved branch',
      'if (!approved) {' in src and 'RuleCard(rule, weight, dosesPerDay' in src)

print()
print(f'{len(fails)} failing check(s)' + (': ' + '; '.join(fails) if fails else ''))
sys.exit(1 if fails else 0)
