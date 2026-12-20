-- dose-0390: six rules that state their frequency but carried no dose count, and the cefotaxime
-- interval that contradicted its own leaflet.
--
-- Found by the digit sweep's detour into the dose lane: a rule whose basis is `per_dose` and whose
-- `doses_per_day` is null cannot show a daily total at all, so the app stays silent about a fact the
-- leaflet states in the same row. Every value below comes from that row's own source quote, which is
-- repeated here so the change can be checked without joining anything.
--
-- Nothing else about these rules changes: the basis, the mg figures, the ceilings and the ages are
-- untouched. Rule 403's daily ceiling is deliberately NOT changed here; it is a decision that needs
-- the leaflet sentence read first.
--
-- Export taken before the change: dose-rule-before-20261212.csv and
-- dose-rule-source-before-20261212.csv (all columns of the seven rows and their sources).

begin;

-- 397 ibuprofen_paracetamol, per_dose 1000 mg, interval 6h.
--   quote: "Administer one vial (100 mL) Rotaprofen Plus as a 15-minute infusion every 6 hours, as
--   necessary. Do not exceed a total daily dose of 4000 mg (4 g) paracetamol."
--   every 6 hours is four doses a day.
update clinical.dose_rule
set doses_per_day_min = 4, doses_per_day_max = 4
where rule_id = 397;

-- 402 metformin_glibenclamide 500/2.5, per_dose 500 mg, interval 8h, max_daily 3000.
--   quote: "The maximum daily recommended dose is 6 tablets of Glucovance 500 mg/2.5 mg."
--   the interval is the frequency the leaflet gives; 8-hourly is three doses a day, and 6 tablets
--   x 500 mg = 3000 mg is the ceiling the rule already carries.
update clinical.dose_rule
set doses_per_day_min = 3, doses_per_day_max = 3
where rule_id = 402;

-- 403 metformin_glibenclamide 500/5, per_dose 500 mg, interval 8h.
--   quote: "The maximum daily recommended dose is 3 tablets of Glucovance 500 mg/5 mg. In exceptional
--   cases, an increase up to 4 tablets of Glucovance 500 mg/5 mg per day"
--   three doses a day as the interval states, four in the exceptional case the quote names.
update clinical.dose_rule
set doses_per_day_min = 3, doses_per_day_max = 4
where rule_id = 403;

-- 404 metformin_glibenclamide 1000/5, per_dose 1000 mg, interval 8h.
--   quote: "The maximum daily recommended dose is 3 tablets of Glucovance 1000 mg/5 mg."
--   three tablets a day at an 8-hour interval.
update clinical.dose_rule
set doses_per_day_min = 3, doses_per_day_max = 3
where rule_id = 404;

-- 407 dapagliflozin_metformin, per_dose 5 mg, interval 12h, max_daily 10.
--   quote: "The recommended dose is one tablet twice daily. Each tablet contains a fixed dose of
--   dapagliflozin and metformin (see section 2)."
update clinical.dose_rule
set doses_per_day_min = 2, doses_per_day_max = 2
where rule_id = 407;

-- 411 clarithromycin, per_dose 500 mg, interval 12h, max_daily 1000.
--   quote: "Adults: The recommended dosage of Clarithromycin - Chemipharm is 1.0 gram daily, divided
--   into two 500mg doses, appropriately diluted as described below."
update clinical.dose_rule
set doses_per_day_min = 2, doses_per_day_max = 2
where rule_id = 411;

-- 310 cefotaxime, per_dose 1000 mg, interval 12h, 2 doses a day.
--   quote: "Moderate to severe infections 3-6 [grams daily] 1-2 grams every 8 hours IM or IV"
--   the interval the leaflet states is 8 hours. The dose count is left as it is on purpose: with an
--   8-hour interval the count should be three, and that is a number to be decided rather than
--   inferred from an interval, so it is reported and not changed here.
update clinical.dose_rule
set interval_hours = 8
where rule_id = 310;

-- Verification: every touched row, with the count now present where it was null.
select rule_id, ingredient_key, dose_basis, doses_per_day_min, doses_per_day_max, interval_hours
from clinical.dose_rule
where rule_id in (310, 397, 402, 403, 404, 407, 411)
order by rule_id;

commit;
