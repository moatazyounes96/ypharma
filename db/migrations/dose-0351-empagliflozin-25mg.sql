-- dose-0351: empagliflozin 25 mg tablets get their own rule.
--
-- The three existing empagliflozin rules are anchored at 10 mg, so a 25 mg tablet matched none of them and 16 products
-- returned no_rule_for_this_strength. Four Egyptian leaflets (Atcogliflozin 81630, Empabetes 56674, Empodiab 59684,
-- Empaglutech 80871) state the same thing: the starting dose is 10 mg once daily, the dose may be raised to 25 mg once
-- daily in a patient who tolerates 10 mg with an eGFR at or above 60 ml/min/1.73 m2 and needs tighter glycaemic control,
-- and 25 mg is the highest daily dose. No leaflet starts anyone at 25 mg, so the rule states the escalation condition
-- rather than presenting 25 mg as a starting dose.
--
-- Heart failure and chronic kidney disease are 10 mg once daily in every one of these leaflets, so this rule is the
-- diabetes escalation and nothing else.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

do $do$
declare v_rule bigint;
begin
  if exists (select 1 from clinical.dose_rule
             where ingredient_key='empagliflozin' and unit_strength_mg=25 and population='adult') then
    raise notice 'empagliflozin 25 mg rule already present, nothing to do';
    return;
  end if;

  perform setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'),
                 (select max(rule_id) from clinical.dose_rule), true);

  insert into clinical.dose_rule (
    ingredient_key, ingredient_label, route, population, age_min_months,
    dose_basis, fixed_mg_low, fixed_mg_high, max_single_mg, max_daily_mg,
    interval_hours, doses_per_day_min, doses_per_day_max,
    unit_strength_mg, form_filter, rule_scope, required_ingredient_count,
    freq_en, freq_ar, note_en,
    review_status, reviewed_by, reviewed_at)
  values (
    'empagliflozin', 'Empagliflozin', 'oral', 'adult', 216,
    'per_day', 25, 25, 25, 25,
    24, 1, 1,
    25, 'oral_solid', 'single_ingredient', 1,
    $q$25 mg once daily in the morning, with or without food, swallowed whole. This is the top daily dose and the step for a patient who tolerates 10 mg once daily, has an eGFR of 60 ml/min/1.73 m2 or more and needs tighter glycaemic control. Do not take two doses on the same day.$q$, $q$٢٥ مجم مرة واحدة يوميًا في الصباح، مع الطعام أو بدونه، يُبتلع كاملًا. هذه هي أعلى جرعة يومية، وهي الخطوة لمن يتحمل ١٠ مجم مرة يوميًا وله معدل ترشيح كلوي ٦٠ مل/دقيقة/١.٧٣ م² أو أكثر ويحتاج ضبطًا أفضل للسكر. لا تُؤخذ جرعتان في اليوم نفسه.$q$, $q$25 mg empagliflozin tablets. No leaflet starts a patient at 25 mg: the starting dose is 10 mg once daily and the 25 mg dose is the step for a patient who tolerates 10 mg, has an eGFR at or above 60 ml/min/1.73 m2 and needs tighter glycaemic control. The 25 mg tablet's own dose is 25 mg once daily and 25 mg is the top daily dose, which is what this rule states; the escalation condition belongs on the card and is in the rule text. For heart failure and chronic kidney disease every leaflet states 10 mg once daily, so this rule does not cover those indications.$q$,
    'draft', $q$Moataz Younes (via main 2026-12-09 17:49 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the four Egyptian 25 mg empagliflozin leaflets named in the sources$q$, '2026-12-09T17:55:00+02:00')
  returning rule_id into v_rule;

  perform setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
                 (select coalesce(max(source_id),0) from clinical.dose_rule_source), true);

  insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, agrees) values
  (v_rule, $q$Egyptian leaflet - Atcogliflozin 25 mg film-coated tablets (catalogue row 81630)$q$, $q$Atcogliflozin$q$, 'Dosage and administration', $q$For patients who tolerate empagliflozin 10 mg one time daily, have an eGFR ≥60 ml/min/1.73 m2 and need tighter glycaemic control, the dose may be raised to 25 mg one time daily.$q$, true),
  (v_rule, $q$Egyptian leaflet - Atcogliflozin 25 mg film-coated tablets (catalogue row 81630)$q$, $q$Atcogliflozin$q$, 'Dosage and administration', $q$Top daily dose is 25 mg (see below and section 4.4).$q$, true),
  (v_rule, $q$Egyptian leaflet - Empabetes 25 mg film-coated tablets (catalogue row 56674)$q$, $q$Empabetes$q$, 'Dosage and administration', $q$The recommended starting dose is 10 mg empagliflozin once daily, both as monotherapy and as add-on combination with other diabetes medicines.$q$, true),
  (v_rule, $q$Egyptian leaflet - Empabetes 25 mg film-coated tablets (catalogue row 56674)$q$, $q$Empabetes$q$, 'Dosage and administration', $q$In patients tolerating empagliflozin 10 mg once daily with an eGFR ≥60 ml/min/1.73 m² who need tighter glycaemic control, dose can be raised to 25 mg once daily.$q$, true),
  (v_rule, $q$Egyptian leaflet - Empabetes 25 mg film-coated tablets (catalogue row 56674)$q$, $q$Empabetes$q$, 'Dosage and administration', $q$The highest daily dose is 25 mg (see below and section 4.4).$q$, true),
  (v_rule, $q$Egyptian leaflet - Empodiab 25 mg film-coated tablets (catalogue row 59684)$q$, $q$Empodiab$q$, 'Dosage and administration', $q$In patients who tolerate empagliflozin 10 mg once daily, have an eGFR of 60 ml/min/1.73 m2 or more and need tighter blood sugar control, the dose can be raised to 25 mg once daily. The top daily dose is 25 mg.$q$, true),
  (v_rule, $q$Egyptian leaflet - Empaglutech 25 mg tablets (catalogue row 80871)$q$, $q$Empaglutech$q$, 'Dosage and administration', $q$For patients who tolerate empagliflozin 10 mg one time daily, have an eGFR ≥60 ml/min/1.73 m² and need tighter glycaemic control, the dose may be raised to 25 mg one time daily.$q$, true),
  (v_rule, $q$Egyptian leaflet - Empaglutech 25 mg tablets (catalogue row 80871)$q$, $q$Empaglutech$q$, 'Dosage and administration', $q$Top daily dose is 25 mg (see below and section 4.4).$q$, true);

  update clinical.dose_rule set review_status='approved' where rule_id = v_rule;
  raise notice 'rule % inserted with 8 quotes', v_rule;
end
$do$;

set constraints all immediate;
commit;

select rule_id, population, age_min_months, fixed_mg_low, max_single_mg, max_daily_mg, interval_hours, unit_strength_mg, form_filter, review_status
from clinical.dose_rule where ingredient_key='empagliflozin' and unit_strength_mg=25;
