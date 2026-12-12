-- dose-0356: atomoxetine oral solution, 4 mg/ml, weight-banded, from the Egyptian Atomorelax leaflet.
--
-- The leaflet gives two dosing bands that are both correct for their own patient: about 0.5 mg/kg a day rising to about
-- 1.2 mg/kg a day for children and adolescents up to 70 kg, and 40 mg rising to about 80 mg with a 100 mg top dose above
-- 70 kg. Both are written at the strength the product record carries, 20 mg in 5 ml, so the card can match them; each
-- rule carries its own weight band so neither reads as the dose for everyone.
--
-- Senorzoc (catalogue row 59358) is the same 4 mg/ml solution and its leaflet agrees, but its product strength is
-- recorded as 5.0 with unit ml, so no strength can be read for it; it needs a catalogue fix before a rule can card it.
-- Atomafutix (catalogue row 80274) carries the capsules leaflet, 1.4 mg/kg maximum, and stays empty.
begin;

select setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'),
              (select max(rule_id) from clinical.dose_rule), true);

insert into clinical.dose_rule
  (ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
   unit_strength_mg, weight_max_kg, mg_per_kg_low, mg_per_kg_high, max_mg_per_kg_per_day,
   fixed_mg_low, fixed_mg_high, max_single_mg, max_daily_mg, interval_hours, max_doses_per_day, dose_unit,
   freq_en, note_en, indication_key, form_filter, rule_scope, required_ingredient_count,
   age_floor_assumed, review_status, reviewed_by, rules_version)
select 'atomoxetine', 'Atomoxetine', 'oral', 'child', 72, 'per_day',
       20, 70, 0.5, 1.2, 1.8,
       null, null, null, 100, 24, 2, 'mg',
       'Start at about 0.5 mg per kg a day as a single daily dose or in two equal doses, hold that for at least 7 days, then raise to about 1.2 mg per kg a day. Doses above 1.2 mg per kg a day give no extra benefit, and single doses above 1.8 mg per kg and total daily doses above 1.8 mg per kg have not been studied for safety. For a child up to 70 kg.', 'Atomorelax 4 mg/ml oral solution. The dose is set by body weight, not by the 20 mg in 5 ml the pack is recorded at, so the card states it per kilogram. The leaflet''s table converts the same 0.5 and 1.2 mg/kg steps into millilitres by weight band; the rule keeps the mg/kg form and leaves the conversion to the app''s arithmetic.', 'adhd_child_upto70kg', 'oral_liquid', 'single_ingredient', 1,
       false, 'draft', 'Moataz Younes (via main 2026-12-09 22:12 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the Egyptian Atomorelax oral solution leaflet named in the sources', 1
 where not exists (select 1 from clinical.dose_rule r
                    where r.ingredient_key='atomoxetine' and r.form_filter='oral_liquid'
                      and r.weight_max_kg = 70);

insert into clinical.dose_rule
  (ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
   unit_strength_mg, weight_min_kg, mg_per_kg_low, mg_per_kg_high, max_mg_per_kg_per_day,
   fixed_mg_low, fixed_mg_high, max_single_mg, max_daily_mg, interval_hours, max_doses_per_day, dose_unit,
   freq_en, note_en, indication_key, form_filter, rule_scope, required_ingredient_count,
   age_floor_assumed, review_status, reviewed_by, rules_version)
select 'atomoxetine', 'Atomoxetine', 'oral', 'child', 72, 'per_day',
       20, 70, null, null, null,
       40, 80, 80, 100, 24, 2, 'mg',
       'Start at 40 mg a day, then about 80 mg a day after at least 7 days; the top recommended total daily dose is 100 mg a day. The dose may be split into two equal doses if one daily dose is not tolerated or not effective. For children and adolescents over 70 kg.', 'Atomorelax 4 mg/ml oral solution. This band applies above 70 kg body weight; the weight-banded rule up to 70 kg gives the per-kilogram dose. The leaflet gives 40 mg as the starting dose, 80 mg as maintenance, and 100 mg as the top recommended total daily dose.', 'adhd_over70kg_adult', 'oral_liquid', 'single_ingredient', 1,
       false, 'draft', 'Moataz Younes (via main 2026-12-09 22:12 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the Egyptian Atomorelax oral solution leaflet named in the sources', 1
 where not exists (select 1 from clinical.dose_rule r
                    where r.ingredient_key='atomoxetine' and r.form_filter='oral_liquid'
                      and r.weight_min_kg = 70);

select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
              (select max(source_id) from clinical.dose_rule_source), true);

insert into clinical.dose_rule_source (rule_id, quote, section, publisher, product_title, agrees, dose_summary)
select r.rule_id, v.quote, v.section, v.publisher, v.product_title, v.agrees, v.dose_summary
  from clinical.dose_rule r
 cross join (values
        ('[H] Children and adolescents: dosing up to 70 kg body weight:
', 'Dose and method of administration', 'Egyptian leaflet - Atomorelax 4 mg/ml oral solution (catalogue row 80611)', 'Atomorelax', true, 'children and adolescents up to 70 kg body weight'),
        ('Begin atomoxetine at a total daily dose of about 0.5 mg/kg.
', 'Dose and method of administration', 'Egyptian leaflet - Atomorelax 4 mg/ml oral solution (catalogue row 80611)', 'Atomorelax', true, 'start at a total daily dose of about 0.5 mg/kg'),
        ('Keep the starting dose for at least 7 days before raising it according to response and tolerability.
', 'Dose and method of administration', 'Egyptian leaflet - Atomorelax 4 mg/ml oral solution (catalogue row 80611)', 'Atomorelax', true, 'keep the starting dose at least 7 days before raising it'),
        ('The advised maintenance dose is about 1.2 mg/kg/day.
', 'Dose and method of administration', 'Egyptian leaflet - Atomorelax 4 mg/ml oral solution (catalogue row 80611)', 'Atomorelax', true, 'the advised maintenance dose is about 1.2 mg/kg/day'),
        ('Doses above 1.2 mg/kg/day have shown no extra benefit.
', 'Dose and method of administration', 'Egyptian leaflet - Atomorelax 4 mg/ml oral solution (catalogue row 80611)', 'Atomorelax', true, 'doses above 1.2 mg/kg/day have shown no extra benefit'),
        ('Single doses above 1.8 mg/kg/day and total daily doses above 1.8 mg/kg have not been studied systematically for safety.
', 'Dose and method of administration', 'Egyptian leaflet - Atomorelax 4 mg/ml oral solution (catalogue row 80611)', 'Atomorelax', true, 'single doses above 1.8 mg/kg/day and total daily doses above 1.8 mg/kg have not been studied systematically for safety')
       ) as v(quote, section, publisher, product_title, agrees, dose_summary)
 where r.ingredient_key='atomoxetine' and r.form_filter='oral_liquid' and r.weight_max_kg = 70
   and not exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.quote=v.quote);

insert into clinical.dose_rule_source (rule_id, quote, section, publisher, product_title, agrees, dose_summary)
select r.rule_id, v.quote, v.section, v.publisher, v.product_title, v.agrees, v.dose_summary
  from clinical.dose_rule r
 cross join (values
        ('[H] 20 Dosing for children and adolescents over 70 kg body weight:
', 'Dose and method of administration', 'Egyptian leaflet - Atomorelax 4 mg/ml oral solution (catalogue row 80611)', 'Atomorelax', true, 'dosing for children and adolescents over 70 kg body weight'),
        ('Begin Atomorelax at a total daily dose of 40 mg.
', 'Dose and method of administration', 'Egyptian leaflet - Atomorelax 4 mg/ml oral solution (catalogue row 80611)', 'Atomorelax', true, 'begin at a total daily dose of 40 mg'),
        ('The advised maintenance dose is 80 mg.
', 'Dose and method of administration', 'Egyptian leaflet - Atomorelax 4 mg/ml oral solution (catalogue row 80611)', 'Atomorelax', true, 'the advised maintenance dose is 80 mg'),
        ('The advised daily maintenance dose is 80 mg to 100 mg.
', 'Dose and method of administration', 'Egyptian leaflet - Atomorelax 4 mg/ml oral solution (catalogue row 80611)', 'Atomorelax', true, 'the advised daily maintenance dose is 80 mg to 100 mg'),
        ('The top recommended total daily dose is 100 mg.
', 'Dose and method of administration', 'Egyptian leaflet - Atomorelax 4 mg/ml oral solution (catalogue row 80611)', 'Atomorelax', true, 'the top recommended total daily dose is 100 mg'),
        ('Patients who do not respond well enough on one daily dose of Atomorelax (in terms of tolerability, such as nausea or sleepiness, or efficacy) may do better with two equal doses a day, in the morning and in the late afternoon or early evening.
', 'Dose and method of administration', 'Egyptian leaflet - Atomorelax 4 mg/ml oral solution (catalogue row 80611)', 'Atomorelax', true, 'patients who do not respond to one daily dose may do better with two equal doses')
       ) as v(quote, section, publisher, product_title, agrees, dose_summary)
 where r.ingredient_key='atomoxetine' and r.form_filter='oral_liquid' and r.weight_min_kg = 70
   and not exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.quote=v.quote);

update clinical.dose_rule
   set review_status='approved', reviewed_at=now()
 where ingredient_key='atomoxetine' and form_filter='oral_liquid' and review_status<>'approved';

set constraints all immediate;
commit;

select rule_id, unit_strength_mg, form_filter, weight_min_kg, weight_max_kg, mg_per_kg_low, mg_per_kg_high, max_mg_per_kg_per_day,
       fixed_mg_low, fixed_mg_high, max_single_mg, max_daily_mg, review_status,
       (select count(*) from clinical.dose_rule_source s where s.rule_id=clinical.dose_rule.rule_id) srcs
  from clinical.dose_rule where ingredient_key='atomoxetine' order by rule_id;
