-- dose-0183: main's item 4. The three Glucovance packs written from their own Egyptian leaflets:
-- EDA 184 (500/2.5), EDA 185 (500/5) and EDA 31714 (1000/5), all Merck Limited Egypt.
-- Combination rules follow the convention already in the table (rule_scope combination,
-- required_ingredient_count 2, no unit strength), and strength_ratio carries the pack identity so each
-- pack shows only its own rule: the app's filter keeps a rule only when its strength_ratio is null or
-- equal to the product's, so the ratio is set on the map rows too.
-- The 850/5 pack (6112) stays dark: the folder holds no leaflet for it and an 850 mg metformin tablet is
-- a different tablet, so it is not written from the closest Glucovance leaflet.
select nextval('dose_rule_id_seq') as r252 \gset
insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, per, interval_hours,
  max_doses_per_day, max_single_mg, max_daily_mg, fixed_mg_low, fixed_mg_high, freq_en, note_en,
  source_publisher, source_title, source_section, source_quote, review_status, rule_scope,
  required_ingredient_count, dose_basis, form_filter, strength_ratio, dose_unit, indication_key)
values (:r252, 'metformin_glibenclamide', 'Metformin hydrochloride with glibenclamide', 'oral', 'adult', 'per_dose', 8,
  3, 500, 3000, 500, 500,
  'One tablet (metformin hydrochloride 500 mg with glibenclamide 2.5 mg) with meals, started at the dose the patient already takes and raised by one tablet every two weeks or longer; maximum 6 tablets a day, which is metformin 3000 mg with glibenclamide 15 mg',
  'Each tablet contains metformin hydrochloride 500 mg (equivalent to 390 mg metformin) and 2.5 mg glibenclamide. The pack ratio is carried in strength_ratio as 500/2.5 so only this pack shows this rule.',
  'Egyptian leaflet - Glucovance 500 mg/2.5 mg (EDA 184)', 'Glucovance', 'Dosage and method of administration',
  'The maximum daily recommended dose is 6 tablets of Glucovance 500 mg/2.5 mg.',
  'pending', 'combination', 2, 'per_dose', 'oral_solid', '500/2.5', 'mg', 'type2_diabetes');
select nextval('dose_rule_id_seq') as r505 \gset
insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, per, interval_hours,
  max_doses_per_day, max_single_mg, max_daily_mg, fixed_mg_low, fixed_mg_high, freq_en, note_en,
  source_publisher, source_title, source_section, source_quote, review_status, rule_scope,
  required_ingredient_count, dose_basis, form_filter, strength_ratio, dose_unit, indication_key)
values (:r505, 'metformin_glibenclamide', 'Metformin hydrochloride with glibenclamide', 'oral', 'adult', 'per_dose', 8,
  3, 500, 3000, 500, 500,
  'One tablet (metformin hydrochloride 500 mg with glibenclamide 5 mg) with meals, started at the dose the patient already takes and raised by one tablet every two weeks or longer; maximum 3 tablets a day, and in exceptional cases up to 4',
  'Each tablet contains metformin hydrochloride 500 mg (equivalent to 390 mg metformin) and 5 mg glibenclamide. The pack ratio is carried in strength_ratio as 500/5 so only this pack shows this rule.',
  'Egyptian leaflet - Glucovance 500 mg/5 mg (EDA 185)', 'Glucovance', 'Dosage and method of administration',
  'The maximum daily recommended dose is 3 tablets of Glucovance 500 mg/5 mg. In exceptional cases, an increase up to 4 tablets of Glucovance 500 mg/5 mg per day',
  'pending', 'combination', 2, 'per_dose', 'oral_solid', '500/5', 'mg', 'type2_diabetes');
select nextval('dose_rule_id_seq') as r10005 \gset
insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, per, interval_hours,
  max_doses_per_day, max_single_mg, max_daily_mg, fixed_mg_low, fixed_mg_high, freq_en, note_en,
  source_publisher, source_title, source_section, source_quote, review_status, rule_scope,
  required_ingredient_count, dose_basis, form_filter, strength_ratio, dose_unit, indication_key)
values (:r10005, 'metformin_glibenclamide', 'Metformin hydrochloride with glibenclamide', 'oral', 'adult', 'per_dose', 8,
  3, 1000, 3000, 1000, 1000,
  'One tablet (metformin hydrochloride 1000 mg with glibenclamide 5 mg) with meals; one 1000/5 tablet replaces two 500/2.5 tablets; maximum 3 tablets a day, which is metformin 3000 mg with glibenclamide 15 mg',
  'Each tablet contains metformin hydrochloride 1000 mg (equivalent to 780 mg metformin) and 5 mg glibenclamide. The pack ratio is carried in strength_ratio as 1000/5 so only this pack shows this rule.',
  'Egyptian leaflet - Glucovance 1000 mg/5 mg (EDA 31714)', 'Glucovance', 'Dosage and method of administration',
  'For patients already treated with a combination of metformin and glibenclamide, two tablets of metformin hydrochloride/glibenclamide 500 mg/2.5 mg can be replaced by one tablet of Glucovance 1000 mg/5 mg. The maximum daily recommended dose is 3 tablets of Glucovance 1000 mg/5 mg.',
  'pending', 'combination', 2, 'per_dose', 'oral_solid', '1000/5', 'mg', 'type2_diabetes');
insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by) values
 (:r252, 'Egyptian leaflet - Glucovance 500 mg/2.5 mg (EDA 184)', 'Glucovance', 'Dosage and method of administration', 'The maximum daily recommended dose is 6 tablets of Glucovance 500 mg/2.5 mg.', 'metformin 500 with glibenclamide 2.5 per tablet, maximum 6 tablets a day', true, 'written from the leaflet dosage section'),
 (:r505, 'Egyptian leaflet - Glucovance 500 mg/5 mg (EDA 185)', 'Glucovance', 'Dosage and method of administration', 'The maximum daily recommended dose is 3 tablets of Glucovance 500 mg/5 mg. In exceptional cases, an increase up to 4 tablets of Glucovance 500 mg/5 mg per day', 'metformin 500 with glibenclamide 5 per tablet, maximum 3 tablets a day', true, 'written from the leaflet dosage section'),
 (:r10005, 'Egyptian leaflet - Glucovance 1000 mg/5 mg (EDA 31714)', 'Glucovance', 'Dosage and method of administration', 'The maximum daily recommended dose is 3 tablets of Glucovance 1000 mg/5 mg.', 'metformin 1000 with glibenclamide 5 per tablet, maximum 3 tablets a day', true, 'written from the leaflet dosage section');
update public.dose_rule set review_status='approved',
  reviewed_by='Moataz Younes (via main 2026-12-08 14:38 EET: "write the three Glucovance packs, 500/2.5, 500/5 and 1000/5, from EDA 184, 185 and 31714"); single documented label exception - the Egyptian Glucovance leaflet for each pack'
 where id in (:r252,:r505,:r10005);
update public.dose_product_map set rule_key='metformin_glibenclamide', strength_ratio='500/2.5', rule_applies=true,
  form_note='Combination rule written 2026-12-08 (dose-0183) from the Egyptian Glucovance 500/2.5 leaflet EDA 184.'
 where product_id=4617;
update public.dose_product_map set rule_key='metformin_glibenclamide', strength_ratio='500/5', rule_applies=true,
  form_note='Combination rule written 2026-12-08 (dose-0183) from the Egyptian Glucovance 500/5 leaflet EDA 185.'
 where product_id in (3116,4616,80523);
update public.dose_product_map set rule_key='metformin_glibenclamide', strength_ratio='1000/5', rule_applies=true,
  form_note='Combination rule written 2026-12-08 (dose-0183) from the Egyptian Glucovance 1000/5 leaflet EDA 31714.'
 where product_id in (4095,55690,79443,81391,81392);
update public.dose_product_map set rule_applies=false,
  form_note='Held 2026-12-08 (dose-0183): the folder holds no leaflet for an 850 mg metformin with 5 mg glibenclamide pack, and an 850 mg metformin tablet is a different tablet, so the rule is not written from the closest Glucovance leaflet. Stays dark until its own leaflet is found.'
 where product_id=6112;
select id, strength_ratio, fixed_mg_low, max_daily_mg, review_status from public.dose_rule where ingredient_key='metformin_glibenclamide' order by strength_ratio;
select product_id, strength_ratio, rule_applies, ingredient_count from public.dose_product_map where product_id in (4617,3116,4616,80523,4095,55690,79443,81391,81392,6112) order by 2,1;
