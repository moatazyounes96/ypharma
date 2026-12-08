-- dose-0185: the second combination family, sitagliptin with metformin, written from the Egyptian
-- Sitagliform leaflet (EDA 31468 for the 50/500 and EDA 36490 for the 50/1000, one document text
-- covering both strengths). Same pattern as dose-0183: combination rule, no unit strength, the pack
-- ratio in strength_ratio on both the rule and the product row.
select nextval('dose_rule_id_seq') as r505 \gset
insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, per, interval_hours,
  max_doses_per_day, max_single_mg, max_daily_mg, fixed_mg_low, fixed_mg_high, freq_en, note_en,
  source_publisher, source_title, source_section, source_quote, review_status, rule_scope,
  required_ingredient_count, dose_basis, form_filter, strength_ratio, dose_unit, indication_key)
values (:r505, 'metformin_sitagliptin', 'Sitagliptin with metformin hydrochloride', 'oral', 'adult', 'per_dose', 12,
  2, 500, 1000, 500, 500,
  'One tablet (sitagliptin 50 mg with metformin hydrochloride 500 mg) twice daily with meals, which is sitagliptin 100 mg a day; in patients not already on metformin the starting dose is this strength twice daily with gradual escalation',
  'Each tablet contains sitagliptin phosphate monohydrate 64.25 mg equivalent to 50 mg sitagliptin, with 500 mg metformin hydrochloride. The pack ratio is carried in strength_ratio as 50/500 so only this pack shows this rule, because a combination rule carries no unit strength.',
  'Egyptian leaflet - Sitagliform 50/500 mg (EDA 31468)', 'Sitagliform', 'Dosage and administration',
  'Take Sitagliform orally twice daily with meals. The recommended starting dose in patients not currently treated with metformin is 50 mg sitagliptin and 500 mg metformin HCl twice daily, with gradual dose escalation recommended to reduce gastrointestinal side effects associated with metformin.',
  'pending', 'combination', 2, 'per_dose', 'oral_solid', '50/500', 'mg', 'type2_diabetes');
select nextval('dose_rule_id_seq') as r10005 \gset
insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, per, interval_hours,
  max_doses_per_day, max_single_mg, max_daily_mg, fixed_mg_low, fixed_mg_high, freq_en, note_en,
  source_publisher, source_title, source_section, source_quote, review_status, rule_scope,
  required_ingredient_count, dose_basis, form_filter, strength_ratio, dose_unit, indication_key)
values (:r10005, 'metformin_sitagliptin', 'Sitagliptin with metformin hydrochloride', 'oral', 'adult', 'per_dose', 12,
  2, 1000, 2000, 1000, 1000,
  'One tablet (sitagliptin 50 mg with metformin hydrochloride 1000 mg) twice daily with meals, which is sitagliptin 100 mg a day; the leaflet names this strength as the starting dose for patients already taking metformin 850 mg twice daily',
  'Each tablet contains sitagliptin phosphate monohydrate equivalent to 50 mg sitagliptin, with 1000 mg metformin hydrochloride. The pack ratio is carried in strength_ratio as 50/1000 so only this pack shows this rule, because a combination rule carries no unit strength.',
  'Egyptian leaflet - Sitagliform 50/1000 mg (EDA 36490)', 'Sitagliform', 'Dosage and administration',
  'For patients taking metformin HCl 850 mg twice daily, the recommended starting dose of Sitagliform is 50 mg sitagliptin and 1000 mg metformin HCl twice daily. Take Sitagliform orally twice daily with meals.',
  'pending', 'combination', 2, 'per_dose', 'oral_solid', '50/1000', 'mg', 'type2_diabetes');
insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by) values
 (:r505, 'Egyptian leaflet - Sitagliform 50/500 mg (EDA 31468)', 'Sitagliform', 'Dosage and administration', 'The recommended starting dose in patients not currently treated with metformin is 50 mg sitagliptin and 500 mg metformin HCl twice daily.', 'sitagliptin 50 with metformin 500 twice daily with meals', true, 'written from the leaflet dosage section'),
 (:r10005, 'Egyptian leaflet - Sitagliform 50/1000 mg (EDA 36490)', 'Sitagliform', 'Dosage and administration', 'For patients taking metformin HCl 850 mg twice daily, the recommended starting dose of Sitagliform is 50 mg sitagliptin and 1000 mg metformin HCl twice daily.', 'sitagliptin 50 with metformin 1000 twice daily with meals', true, 'written from the leaflet dosage section');
update public.dose_rule set review_status='approved',
  reviewed_by='Moataz Younes (via main 2026-12-08 14:41 EET: "apply that to the nine families still in the queue", under the standing rule-writing delegation); single documented label exception - the Egyptian Sitagliform leaflet EDA 31468/36490, one document covering both strengths'
 where id in (:r505,:r10005);
update public.dose_product_map set rule_key='metformin_sitagliptin', strength_ratio='50/500', rule_applies=true,
  form_note='Combination rule written 2026-12-08 (dose-0185) from the Egyptian Sitagliform 50/500 leaflet EDA 31468. The pack ratio sits in strength_ratio on this row and on the rule so only this pack shows it.'
 where product_id in (75775,78908,79422);
update public.dose_product_map set rule_key='metformin_sitagliptin', strength_ratio='50/1000', rule_applies=true,
  form_note='Combination rule written 2026-12-08 (dose-0185) from the Egyptian Sitagliform 50/1000 leaflet EDA 36490. The pack ratio sits in strength_ratio on this row and on the rule so only this pack shows it.'
 where product_id in (75774,81381);
select id, strength_ratio, fixed_mg_low, max_daily_mg, review_status from public.dose_rule where ingredient_key='metformin_sitagliptin' order by strength_ratio;
select product_id, strength_ratio, rule_applies, ingredient_count from public.dose_product_map where product_id in (75774,75775,78908,79422,81381) order by 2,1;
