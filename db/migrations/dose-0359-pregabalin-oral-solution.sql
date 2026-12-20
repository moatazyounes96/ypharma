-- dose-0359: pregabalin oral solution 20 mg/ml, neuropathic pain regimen, from the Egyptian Lyrolin and Depapalin leaflets.
--
-- Both leaflets give the same adult regimen: begin at 50 mg three times a day (150 mg a day), raise to 300 mg a day within a
-- week, and do not recommend going above 300 mg a day because the 600 mg a day studied gives no extra benefit. The total
-- daily dose is taken in two or three divided doses. The renal adjustment table is left to the leaflet and is named in the
-- note rather than guessed at.
--
-- Two rules, one per recorded pack strength: Lyrolin is recorded as 20 mg and Depapalin as 100 mg in 5 ml, both of which are
-- the same 20 mg/ml solution, and the gate matches on the recorded strength.
--
-- The third product, DEPAPALIN oral solution (catalogue row 6674), records its strength as 20 with unit mg/ml, so no
-- strength can be read for it; it stays cardless and belongs in the catalogue defect list.
begin;

select setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'),
              (select max(rule_id) from clinical.dose_rule), true);

insert into clinical.dose_rule
  (ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
   unit_strength_mg, fixed_mg_low, fixed_mg_high, max_single_mg, max_daily_mg, interval_hours, max_doses_per_day, dose_unit,
   freq_en, note_en, indication_key, form_filter, rule_scope, required_ingredient_count,
   age_floor_assumed, review_status, reviewed_by, rules_version)
select 'pregabalin', 'Pregabalin', 'oral', 'adult', 216, 'per_day',
       20, 150, 150, 50, 300, 8, 3, 'mg',
       'Begin at 50 mg three times a day, which is 150 mg a day. The dose may be raised to 300 mg a day within a week according to response and tolerability, and the leaflet does not recommend more than 300 mg a day because it gives no extra benefit. The total daily dose is taken in two or three divided doses.', 'Pregabalin oral solution 20 mg/ml. The leaflet reduces the daily dose by creatinine clearance and gives a supplemental dose after haemodialysis; those adjustments are in the leaflet and are not reproduced here. This rule is the neuropathic pain regimen only; the leaflet gives different targets for fibromyalgia and for spinal cord injury pain.', 'neuropathic_pain', 'oral_liquid', 'single_ingredient', 1,
       false, 'draft', 'Moataz Younes (via main 2026-12-09 22:20 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the Egyptian pregabalin oral solution leaflets named in the sources', 1
 where not exists (select 1 from clinical.dose_rule r
                    where r.ingredient_key='pregabalin' and r.form_filter='oral_liquid' and r.unit_strength_mg = 20);

insert into clinical.dose_rule
  (ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
   unit_strength_mg, fixed_mg_low, fixed_mg_high, max_single_mg, max_daily_mg, interval_hours, max_doses_per_day, dose_unit,
   freq_en, note_en, indication_key, form_filter, rule_scope, required_ingredient_count,
   age_floor_assumed, review_status, reviewed_by, rules_version)
select 'pregabalin', 'Pregabalin', 'oral', 'adult', 216, 'per_day',
       100, 150, 150, 50, 300, 8, 3, 'mg',
       'Begin at 50 mg three times a day, which is 150 mg a day. The dose may be raised to 300 mg a day within a week according to response and tolerability, and the leaflet does not recommend more than 300 mg a day because it gives no extra benefit. The total daily dose is taken in two or three divided doses.', 'Pregabalin oral solution 20 mg/ml. The leaflet reduces the daily dose by creatinine clearance and gives a supplemental dose after haemodialysis; those adjustments are in the leaflet and are not reproduced here. This rule is the neuropathic pain regimen only; the leaflet gives different targets for fibromyalgia and for spinal cord injury pain. Depapalin records the pack as 100 mg in 5 ml, the same 20 mg/ml solution as Lyrolin.', 'neuropathic_pain', 'oral_liquid', 'single_ingredient', 1,
       false, 'draft', 'Moataz Younes (via main 2026-12-09 22:20 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the Egyptian pregabalin oral solution leaflets named in the sources', 1
 where not exists (select 1 from clinical.dose_rule r
                    where r.ingredient_key='pregabalin' and r.form_filter='oral_liquid' and r.unit_strength_mg = 100);

select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
              (select max(source_id) from clinical.dose_rule_source), true);

insert into clinical.dose_rule_source (rule_id, quote, section, publisher, product_title, agrees, dose_summary)
select r.rule_id, v.quote, v.section, v.publisher, v.product_title, v.agrees, v.dose_summary
  from clinical.dose_rule r
 cross join (values
        ('The maximum recommended dose of LYROLIN is 100 mg three times a day (300 mg/day) in patients with creatinine clearance of at least 60 mL/min.
', 'Dosage and administration', 'Egyptian leaflet - Lyrolin pregabalin oral solution 20 mg/ml (catalogue row 56820)', 'Lyrolin', true, 'the maximum recommended dose is 100 mg three times a day, 300 mg a day'),
        ('Begin dosing at 50 mg three times a day (150 mg/day).
', 'Dosage and administration', 'Egyptian leaflet - Lyrolin pregabalin oral solution 20 mg/ml (catalogue row 56820)', 'Lyrolin', true, 'begin at 50 mg three times a day, 150 mg a day'),
        ('The dose may be increased to 300 mg/day within 1 week based on efficacy and tolerability.
', 'Dosage and administration', 'Egyptian leaflet - Lyrolin pregabalin oral solution 20 mg/ml (catalogue row 56820)', 'Lyrolin', true, 'the dose may be increased to 300 mg a day within one week according to efficacy and tolerability'),
        ('In view of the dose-dependent adverse reactions, treatment with doses above 300 mg/day is not recommended.
', 'Dosage and administration', 'Egyptian leaflet - Lyrolin pregabalin oral solution 20 mg/ml (catalogue row 56820)', 'Lyrolin', true, 'doses above 300 mg a day are not recommended'),
        ('Administer the total daily dosage orally in two or three divided doses.
', 'Dosage and administration', 'Egyptian leaflet - Lyrolin pregabalin oral solution 20 mg/ml (catalogue row 56820)', 'Lyrolin', true, 'give the total daily dose in two or three divided doses'),
        ('[H] Nerve pain associated with diabetic peripheral neuropathy in adults: the maximum recommended dose of pregabalin is 100 mg three times a day (300 mg/day) in patients with creatinine clearance of at least 60 ml/min; begin dosing at 50 mg three times a day (150 mg/day).
', 'Dosage and administration', 'Egyptian leaflet - Depapalin pregabalin oral solution (catalogue row 61802)', 'Depapalin', true, 'the maximum recommended dose is 100 mg three times a day'),
        ('The dose may be increased to 300 mg/day within 1 week based on efficacy and tolerability.
', 'Dosage and administration', 'Egyptian leaflet - Depapalin pregabalin oral solution (catalogue row 61802)', 'Depapalin', true, 'the dose may be increased to 300 mg a day within one week'),
        ('Although pregabalin was also studied at 600 mg, there is no evidence that this dose confers additional significant benefit, and this dose was less well tolerated.
', 'Dosage and administration', 'Egyptian leaflet - Depapalin pregabalin oral solution (catalogue row 61802)', 'Depapalin', true, '600 mg a day was studied but gives no evidence of extra benefit'),
        ('[H] Dosage forms and strengths: capsules 50 mg, 75 mg, 150 mg, and 300 mg; oral solution 20 mg/ml.
', 'Dosage and administration', 'Egyptian leaflet - Depapalin pregabalin oral solution (catalogue row 61802)', 'Depapalin', true, 'the product is an oral solution of 20 mg/ml')
       ) as v(quote, section, publisher, product_title, agrees, dose_summary)
 where r.ingredient_key='pregabalin' and r.form_filter='oral_liquid' and r.unit_strength_mg in (20,100)
   and not exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.quote=v.quote);

update clinical.dose_rule set review_status='approved', reviewed_at=now()
 where ingredient_key='pregabalin' and form_filter='oral_liquid' and review_status<>'approved';

set constraints all immediate;
commit;

select rule_id, unit_strength_mg, review_status, fixed_mg_low, max_single_mg, max_daily_mg, interval_hours,
       (select count(*) from clinical.dose_rule_source s where s.rule_id=clinical.dose_rule.rule_id) srcs
  from clinical.dose_rule where ingredient_key='pregabalin' and form_filter='oral_liquid' order by unit_strength_mg;
