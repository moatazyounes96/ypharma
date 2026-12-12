-- dose-0350: the paracetamol 650 mg combination (with chlorpheniramine 4 mg and pseudoephedrine 60 mg) gets its own rule
-- at its own ratio.
--
-- Three Egyptian leaflets describe this tablet and all three agree: Congestal Day (row 80912), Glasbiflu (row 79041) and
-- Rhinocalm (row 82400) each state one tablet three times a day with a daily maximum of three tablets, swallowed whole and
-- not crushed or chewed. Three tablets is 1950 mg of paracetamol in 24 hours.
--
-- That is half the ceiling of the 500/2/30 rule (rule 371), which is two tablets every 6 hours up to eight in 24 hours,
-- 4000 mg. The two rules describe different tablets from different leaflets and neither inherits from the other; a copy of
-- rule 371's numbers would have doubled the paracetamol in this product's card.
--
-- Congestal itself (row 78952) is a syrup whose dosage text talks about tablets, so it has no usable dose source and stays
-- silent until the syrup's own leaflet is found.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

do $do$
declare v_rule bigint;
begin
  if exists (select 1 from clinical.dose_rule
             where ingredient_key='chlorpheniramine_paracetamol_pseudoephedrine' and strength_ratio='650/4/60') then
    raise notice '650/4/60 rule already present, nothing to do';
    return;
  end if;

  perform setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'),
                 (select max(rule_id) from clinical.dose_rule), true);

  insert into clinical.dose_rule (
    ingredient_key, ingredient_label, route, population, age_min_months,
    dose_basis, fixed_mg_low, fixed_mg_high, max_single_mg, max_daily_mg,
    interval_hours, doses_per_day_min, doses_per_day_max, strength_ratio,
    form_filter, rule_scope, required_ingredient_count,
    freq_en, freq_ar, note_en,
    review_status, reviewed_by, reviewed_at)
  values (
    'chlorpheniramine_paracetamol_pseudoephedrine', 'Chlorpheniramine + Paracetamol + Pseudoephedrine',
    'oral', 'adult', 144,
    'per_dose', 650, 650, 650, 1950,
    8, 3, 3, '650/4/60',
    'oral_solid', 'combination', 3,
    $q$One tablet three times a day, swallowed whole, adults and children 12 years and over. The daily maximum is 3 tablets, which is 1950 mg of paracetamol in 24 hours. Do not crush, chew or dissolve the tablet.$q$, $q$قرص واحد ثلاث مرات يوميًا يُبتلع كاملًا، للبالغين والأطفال من 12 سنة فأكثر. الحد الأقصى اليومي 3 أقراص، أي 1950 مجم باراسيتامول في 24 ساعة. لا يُسحق القرص ولا يُمضغ ولا يُذاب.$q$, $q$Paracetamol 650 mg with chlorpheniramine 4 mg and pseudoephedrine 60 mg. All three Egyptian leaflets state one tablet three times a day with a daily maximum of three tablets, swallowed whole. This is not rule 371 at the 500/2/30 ratio, which is two tablets every 6 hours up to eight in 24 hours: the 650 tablet carries 1950 mg of paracetamol a day at its ceiling, half of the 500 tablet's 4000 mg, and the two regimens are separate statements from separate leaflets. The 1950 mg daily figure is arithmetic on the stated three tablets and the stated 650 mg strength, not a leaflet number.$q$,
    'draft', $q$Moataz Younes (via main 2026-12-09 17:48 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the three Egyptian 650 mg combination leaflets named in the sources$q$, '2026-12-09T17:55:00+02:00')
  returning rule_id into v_rule;

  perform setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
                 (select coalesce(max(source_id),0) from clinical.dose_rule_source), true);

  insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, agrees) values
  (v_rule, $q$Egyptian leaflet - Congestal Day 650 mg / 4 mg / 60 mg tablets (catalogue row 80912)$q$, $q$Congestal Day$q$, 'Dosage and administration', $q$Adults and children from 12 years: one tablet three times a day; the daily maximum is 3 tablets.$q$, true),
  (v_rule, $q$Egyptian leaflet - Congestal Day 650 mg / 4 mg / 60 mg tablets (catalogue row 80912)$q$, $q$Congestal Day$q$, 'Dosage and administration', $q$Swallow whole, do not crush, chew or dissolve. Do not take more than 3 tablets in 24 hours.$q$, true),
  (v_rule, $q$Egyptian leaflet - Congestal Day 650 mg / 4 mg / 60 mg tablets (catalogue row 80912)$q$, $q$Congestal Day$q$, 'Dosage and administration', $q$Stay within the recommended dose.$q$, true),
  (v_rule, $q$Egyptian leaflet - Glasbiflu 650 mg / 4 mg / 60 mg tablets (catalogue row 79041)$q$, $q$Glasbiflu$q$, 'Dosage and administration', $q$Adults and children 12 years and over: take one tablet three times daily; the maximum daily dosage should not exceed three tablets/day.$q$, true),
  (v_rule, $q$Egyptian leaflet - Glasbiflu 650 mg / 4 mg / 60 mg tablets (catalogue row 79041)$q$, $q$Glasbiflu$q$, 'Dosage and administration', $q$Swallow whole: do not crush, chew or dissolve.$q$, true),
  (v_rule, $q$Egyptian leaflet - Glasbiflu 650 mg / 4 mg / 60 mg tablets (catalogue row 79041)$q$, $q$Glasbiflu$q$, 'Dosage and administration', $q$Do not take more than three tablets in 24 hours.$q$, true),
  (v_rule, $q$Egyptian leaflet - Rhinocalm 650 mg / 4 mg / 60 mg tablets (catalogue row 82400)$q$, $q$Rhinocalm$q$, 'Dosage and administration', $q$Adults and children 12 years and over: take one tablet three times a day; the highest daily dose must not be more than three tablets/day.$q$, true),
  (v_rule, $q$Egyptian leaflet - Rhinocalm 650 mg / 4 mg / 60 mg tablets (catalogue row 82400)$q$, $q$Rhinocalm$q$, 'Dosage and administration', $q$Swallow whole; do not crush, chew or dissolve.$q$, true),
  (v_rule, $q$Egyptian leaflet - Rhinocalm 650 mg / 4 mg / 60 mg tablets (catalogue row 82400)$q$, $q$Rhinocalm$q$, 'Dosage and administration', $q$Do not take more than three tablets within 24 hours.$q$, true);

  update clinical.dose_rule set review_status='approved' where rule_id = v_rule;
  raise notice 'rule % inserted with 9 quotes', v_rule;
end
$do$;

set constraints all immediate;
commit;

select rule_id, strength_ratio, fixed_mg_low, max_daily_mg, interval_hours, doses_per_day_max, form_filter, review_status
from clinical.dose_rule where strength_ratio='650/4/60';
