-- dose-0364: close the release-form leaks found across the ten largest remaining families.
--
-- ciprofloxacin: 235, 236 and 237 are immediate-release twice-daily regimens scoped 'any' and were serving the ten
-- extended-release products (Ciproxil-XL, Ultracipro, Cipromega, Ciprotak XL, Ciprodur Xr) with 250 mg every 12 hours.
-- Both extended-release leaflets state once daily dosing and state that the extended and immediate forms are not
-- interchangeable. Two extended-release rules are written at 500 and 1000 mg.
-- quetiapine: 276, 277 and 278 are immediate-release regimens, 278's source being the film-coated tablet SmPC, and were
-- serving 22 extended-release products with a divided dose. The Seroquel XR leaflets state once daily without food and
-- give the bridge from divided immediate-release dosing at the same total daily dose. One extended-release rule.
-- gabapentin: 243 to 246 are immediate-release titrations and were serving the extended-release products with 300 mg three
-- times a day. The extended-release leaflets state a once-daily 1800 mg titration with the evening meal and a renal table.
-- One extended-release rule.
--
-- Correction to the earlier read: the gabapentin extended-release leaflets are not silent. Six of the eight products state
-- the once-daily regimen explicitly. Only Andopentene XR (70972, 70973) carries an empty dosage row, and those two are
-- reached by the family rule rather than going dark. Gabacarbil (59189) is gabapentin enacarbil with its own 600 mg once
-- daily regimen and is not covered by this rule.
begin;

create temp table new_xr (ingredient_key text, strength numeric, rule_id bigint not null) on commit drop;

select setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'),
              (select max(rule_id) from clinical.dose_rule), true);
select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
              (select max(source_id) from clinical.dose_rule_source), true);

-- 1. the immediate-release rules serve immediate-release products only
update clinical.dose_rule
   set release_scope='immediate', reviewed_by='Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); release-scope work directed by Moataz Younes via main 2026-12-09 22:48 EET', reviewed_at=now(), updated_at=now()
 where rule_id in (235,236,237,276,277,278,243,244,245,246)
   and coalesce(release_scope,'any') <> 'immediate';

-- 2. the extended-release rules

with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months,
    dose_basis, fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max,
    max_doses_per_day, max_daily_mg, dose_unit, indication_key, indication_en,
    form_filter, rule_scope, required_ingredient_count, unit_strength_mg, release_scope,
    freq_en, note_en, review_status)
  select '23621c06-e6a3-4ad4-bba3-772c79f1e509', 'ciprofloxacin', 'Ciprofloxacin', 'oral', 'adult', 216,
         'per_day', null, 500, 24, 1, 1,
         1, 500, 'mg', 'urinary_tract_infection', 'Urinary tract infection, extended-release',
         'oral_solid', 'single_ingredient', 1, 500, 'prolonged',
         '500 mg once daily. The extended-release tablet is not interchangeable with immediate-release ciprofloxacin.', 'Extended-release only: swallow whole. The leaflet states that the extended-release and immediate-release tablets are not interchangeable, so this rule is scoped to extended-release products and the immediate-release rules are scoped away from them. Written from the Egyptian leaflet named in the sources.', 'draft'
   where not exists (select 1 from clinical.dose_rule r
                      where r.ingredient_key = 'ciprofloxacin' and r.form_filter='oral_solid'
                        and r.release_scope='prolonged' and r.unit_strength_mg = 500)
  returning rule_id, ingredient_key, unit_strength_mg)
insert into new_xr (ingredient_key, strength, rule_id)
select ingredient_key, unit_strength_mg, rule_id from ins;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select n.rule_id, v.publisher, v.product_title, v.section, v.quote, v.dose_summary, true, 'dose-rule task agent'
  from new_xr n cross join (values
         ('Egyptian leaflet - Cipromega 500 mg extended-release tablets (catalogue row 5599)','Cipromega','Dosage and administration','CIPROMEGA is taken once daily as shown in the table below.','once daily'),
         ('Egyptian leaflet - Cipromega 500 mg extended-release tablets (catalogue row 5599)','Cipromega','Dosage and administration','Uncomplicated urinary tract infection (acute cystitis) in females: 500 mg, once daily, 3 days.','500 mg once daily, 3 days'),
         ('Egyptian leaflet - Cipromega 500 mg extended-release tablets (catalogue row 5599)','Cipromega','Dosage and administration','CIPROMEGA (CIPROFLOXACIN TABLETS, IMMEDIATE RELEASE FORMULATION) ARE NOT INTERCHANGEABLE.','not interchangeable with the immediate-release form')) as v(publisher, product_title, section, quote, dose_summary)
 where n.strength = 500;

with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months,
    dose_basis, fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max,
    max_doses_per_day, max_daily_mg, dose_unit, indication_key, indication_en,
    form_filter, rule_scope, required_ingredient_count, unit_strength_mg, release_scope,
    freq_en, note_en, review_status)
  select '23621c06-e6a3-4ad4-bba3-772c79f1e509', 'ciprofloxacin', 'Ciprofloxacin', 'oral', 'adult', 216,
         'per_day', null, 1000, 24, 1, 1,
         1, 1000, 'mg', 'urinary_tract_infection', 'Urinary tract infection, extended-release',
         'oral_solid', 'single_ingredient', 1, 1000, 'prolonged',
         '1000 mg once daily for complicated urinary tract infection and acute uncomplicated pyelonephritis. The extended-release tablet is not interchangeable with immediate-release ciprofloxacin.', 'Extended-release only: swallow whole. The leaflet states that the extended-release and immediate-release tablets are not interchangeable. Written from the Egyptian leaflet named in the sources.', 'draft'
   where not exists (select 1 from clinical.dose_rule r
                      where r.ingredient_key = 'ciprofloxacin' and r.form_filter='oral_solid'
                        and r.release_scope='prolonged' and r.unit_strength_mg = 1000)
  returning rule_id, ingredient_key, unit_strength_mg)
insert into new_xr (ingredient_key, strength, rule_id)
select ingredient_key, unit_strength_mg, rule_id from ins;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select n.rule_id, v.publisher, v.product_title, v.section, v.quote, v.dose_summary, true, 'dose-rule task agent'
  from new_xr n cross join (values
         ('Egyptian leaflet - Ultracipro 1000 mg extended-release tablets (catalogue row 3908)','Ultracipro','Dosage and administration','Take Ultracipro by mouth once daily.','once daily'),
         ('Egyptian leaflet - Ultracipro 1000 mg extended-release tablets (catalogue row 3908)','Ultracipro','Dosage and administration','Ciprofloxacin extended-release tablets and ciprofloxacin immediate-release tablets are not interchangeable.','not interchangeable with the immediate-release form'),
         ('Egyptian leaflet - Ultracipro 1000 mg extended-release tablets (catalogue row 3908)','Ultracipro','Dosage and administration','Complicated urinary tract infection and acute uncomplicated pyelonephritis:
• 1000 mg
• 14 days','1000 mg once daily, 14 days')) as v(publisher, product_title, section, quote, dose_summary)
 where n.strength = 1000;

with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months,
    dose_basis, fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max,
    max_doses_per_day, max_daily_mg, dose_unit, indication_key, indication_en,
    form_filter, rule_scope, required_ingredient_count, unit_strength_mg, release_scope,
    freq_en, note_en, review_status)
  select '84def00c-3545-478f-8717-cad985f1a2f2', 'quetiapine', 'Quetiapine', 'oral', 'adult', 216,
         'per_day', null, null, 24, 1, 1,
         1, null, 'mg', 'schizophrenia_bipolar', 'Schizophrenia and bipolar disorder, extended-release',
         'oral_solid', 'single_ingredient', 1, null, 'prolonged',
         'Once daily, without food, swallowed whole and not split, chewed or crushed, at the same total daily dose the patient was taking as divided immediate-release doses. That is the leaflet''s switch from divided dosing, not a new titration.', 'Extended-release only. The rule states the leaflet''s own bridge from divided immediate-release dosing to one extended-release dose a day at the same total daily dose, which is what the document says and is more use to a reader than a bare once-daily number. Written from the Egyptian Seroquel XR leaflets named in the sources.', 'draft'
   where not exists (select 1 from clinical.dose_rule r
                      where r.ingredient_key = 'quetiapine' and r.form_filter='oral_solid'
                        and r.release_scope='prolonged' and r.unit_strength_mg is null and r.indication_key = 'schizophrenia_bipolar')
  returning rule_id, ingredient_key, unit_strength_mg)
insert into new_xr (ingredient_key, strength, rule_id)
select ingredient_key, unit_strength_mg, rule_id from ins;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select n.rule_id, v.publisher, v.product_title, v.section, v.quote, v.dose_summary, true, 'dose-rule task agent'
  from new_xr n cross join (values
         ('Egyptian leaflet - Seroquel XR 300 mg extended-release tablets (catalogue row 6581)','Seroquel XR','Dosage and administration','Seroquel XR should be administered once daily, without food. The tablets should be swallowed whole and not split, chewed or crushed.','once daily, without food, swallowed whole'),
         ('Egyptian leaflet - Seroquel XR 300 mg extended-release tablets (catalogue row 6581)','Seroquel XR','Dosage and administration','For more convenient dosing, patients who are currently being treated with divided doses of immediate-release Seroquel tablets may be switched to Seroquel XR at the equivalent total daily dose taken once daily.','switch from divided immediate-release dosing at the same total daily dose'),
         ('Egyptian leaflet - Seroquel XR 50 mg extended-release tablets (catalogue row 2821)','Seroquel XR','Dosage and administration','Seroquel XR is given once daily, without food, and the tablets are swallowed whole, not split, chewed or crushed.','once daily, without food, swallowed whole')) as v(publisher, product_title, section, quote, dose_summary)
 where n.strength is null and n.ingredient_key = 'quetiapine';

with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months,
    dose_basis, fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max,
    max_doses_per_day, max_daily_mg, dose_unit, indication_key, indication_en,
    form_filter, rule_scope, required_ingredient_count, unit_strength_mg, release_scope,
    freq_en, note_en, review_status)
  select '06befefd-83ed-409b-8e4d-b1baebcd0602', 'gabapentin', 'Gabapentin', 'oral', 'adult', 216,
         'per_day', null, 1800, 24, 1, 1,
         1, 1800, 'mg', 'neuropathic_pain_seizures', 'Neuropathic pain and seizures, extended-release',
         'oral_solid', 'single_ingredient', 1, null, 'prolonged',
         'Titrate to 1800 mg once daily with the evening meal, swallowed whole and not split, crushed or chewed. With creatinine clearance 30 to 60 mL/min give 600 to 1800 mg once daily; do not give below 30 mL/min.', 'Extended-release only. Written from the Egyptian extended-release leaflets named in the sources, all of which state the same once-daily 1800 mg titration with the evening meal and the same renal table. Gabacarbil (catalogue row 59189) is gabapentin enacarbil with its own 600 mg once daily regimen and is not covered by this rule; it needs its own rule.', 'draft'
   where not exists (select 1 from clinical.dose_rule r
                      where r.ingredient_key = 'gabapentin' and r.form_filter='oral_solid'
                        and r.release_scope='prolonged' and r.unit_strength_mg is null and r.indication_key = 'neuropathic_pain_seizures')
  returning rule_id, ingredient_key, unit_strength_mg)
insert into new_xr (ingredient_key, strength, rule_id)
select ingredient_key, unit_strength_mg, rule_id from ins;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select n.rule_id, v.publisher, v.product_title, v.section, v.quote, v.dose_summary, true, 'dose-rule task agent'
  from new_xr n cross join (values
         ('Egyptian leaflet - Gralipentin 300 mg extended-release tablets (catalogue row 55780)','Gralipentin','Dosage and administration','Raise Gralipentin gradually to a dose of 1800 mg by mouth once a day with the evening meal.','1800 mg once daily with the evening meal'),
         ('Egyptian leaflet - Gralipentin 300 mg extended-release tablets (catalogue row 55780)','Gralipentin','Dosage and administration','Creatinine clearance (mL/min) ≥ 60: Gralipentin dose 1800 mg once daily with the evening meal.
• Clearance 30-60: 600 mg to 1800 mg.
• Clearance < 30: Gralipentin should not be given.','renal dose table'),
         ('Egyptian leaflet - Conventin XR 300 mg extended-release tablets (catalogue row 59797)','Conventin XR','Dosage and administration','Titrate Conventin XR to an 1800 mg dose taken orally once daily with the evening meal.','1800 mg once daily with the evening meal'),
         ('Egyptian leaflet - Andopentene 600 mg extended-release tablets (catalogue row 6189)','Andopentene','Dosage and administration','Titrate Andopentene up to 1800 mg taken by mouth once a day with the evening meal.','1800 mg once daily with the evening meal')) as v(publisher, product_title, section, quote, dose_summary)
 where n.strength is null and n.ingredient_key = 'gabapentin';

-- 3. approve them now that each has an agreeing source
update clinical.dose_rule r
   set review_status='approved', reviewed_by='Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); release-scope work directed by Moataz Younes via main 2026-12-09 22:48 EET', reviewed_at=now(), updated_at=now()
  from new_xr n
 where r.rule_id = n.rule_id
   and exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.agrees);

set constraints all immediate;
commit;

select r.rule_id, r.ingredient_key, r.unit_strength_mg, r.release_scope, r.review_status, count(s.source_id) srcs
  from clinical.dose_rule r left join clinical.dose_rule_source s on s.rule_id=r.rule_id
 where r.ingredient_key in ('ciprofloxacin','quetiapine','gabapentin')
 group by 1,2,3,4,5 order by 2,3;
