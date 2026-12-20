-- dose-0187: dapagliflozin with metformin, the third combination family. The Egyptian Dapaveldactin plus
-- document (EDA 32981 for 5/1000 and EDA 32980 for 5/850, one identical posology text covering both
-- strengths) states one tablet twice daily for every pack it lists, so per main's test of 2026-12-08 this
-- is one family rule with NO strength ratio, and the note says why there is none.
select nextval('dose_rule_id_seq') as r \gset
insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, per, interval_hours,
  max_doses_per_day, max_single_mg, max_daily_mg, fixed_mg_low, fixed_mg_high, freq_en, note_en,
  source_publisher, source_title, source_section, source_quote, review_status, rule_scope,
  required_ingredient_count, dose_basis, form_filter, strength_ratio, dose_unit, indication_key)
values (:r, 'dapagliflozin_metformin', 'Dapagliflozin with metformin hydrochloride', 'oral', 'adult', 'per_dose', 12,
  2, 5, 10, 5, 5,
  'One tablet twice daily with meals, which is dapagliflozin 5 mg twice daily, a total of 10 mg of dapagliflozin a day; the metformin component follows the total daily dose of metformin the patient already takes, or the nearest therapeutically appropriate dose',
  'No strength ratio on this rule or on the rows that bind it, on purpose: the Egyptian Dapaveldactin plus document states the same dose, one tablet twice daily, for both strengths it covers (5 mg/850 mg, EDA 32980, and 5 mg/1000 mg, EDA 32981), so one rule serves every pack it covers and a per-pack split would change nothing a user sees. The published dose is the dapagliflozin component, 10 mg a day in two doses, which is the total daily dose both the 5 mg/850 mg and the 5 mg/1000 mg labels state; the metformin component is not fixed by the label, it follows the dose the patient is already taking (850 mg or 1,000 mg twice daily). This rule was written from a document that covers the 5 mg dapagliflozin strengths only, so a 10 mg dapagliflozin combination pack must not be bound to it without its own Egyptian leaflet.',
  'Egyptian leaflet - Dapaveldactin plus 5 mg/1000 mg and 5 mg/850 mg (EDA 32981, EDA 32980)', 'Dapaveldactin plus', '4.2 Posology and method of administration',
  'The recommended dose is one tablet twice daily. Each tablet contains a fixed dose of dapagliflozin and metformin (see section 2). ... should receive a total daily dose of Dapaveldactin plus equivalent to dapagliflozin 10 mg, plus the total daily dose of metformin, or the nearest therapeutically appropriate dose, already being taken.',
  'pending', 'combination', 2, 'per_dose', 'oral_solid', null, 'mg', 'type2_diabetes');
insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by) values
 (:r, 'Egyptian leaflet - Dapaveldactin plus 5 mg/1000 mg and 5 mg/850 mg (EDA 32981, EDA 32980)', 'Dapaveldactin plus', '4.2 Posology', 'The recommended dose is one tablet twice daily. Each tablet contains a fixed dose of dapagliflozin and metformin (see section 2).', 'one tablet twice daily, dapagliflozin 10 mg a day in two doses, metformin total follows the patient', true, 'written from the leaflet posology section, both strengths in one document'),
 (:r, 'Egyptian leaflet - Dapaveldactin plus (EDA 32981)', 'Dapaveldactin plus', '4.2 Method of administration', 'Dapaveldactin plus should be given twice daily with meals to reduce the gastrointestinal adverse reactions associated with metformin.', 'twice daily with meals', true, 'administration instruction from the same leaflet');
update public.dose_rule set review_status='approved',
  reviewed_by='Moataz Younes (via main 2026-12-08 14:41 EET: "apply that to the nine families still in the queue", under the standing rule-writing delegation "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET); single documented label exception - the Egyptian Dapaveldactin plus leaflet EDA 32981/32980'
 where id = :r;
update public.dose_product_map set rule_key='dapagliflozin_metformin', strength_ratio=null, rule_applies=true,
  form_note='Combination rule written 2026-12-08 (dose-0187) from the Egyptian Dapaveldactin plus 5 mg/1000 mg leaflet EDA 32981. No strength ratio, because the leaflet states one tablet twice daily for every pack strength it covers.'
 where product_id = 81032;
select id, ingredient_key, fixed_mg_low, fixed_mg_high, max_daily_mg, form_filter, strength_ratio, review_status from public.dose_rule where ingredient_key='dapagliflozin_metformin';
select rule_id, publisher from public.dose_rule_source where rule_id = :r;
select ingredient_key, approved_by is not null as has_approver, rules_version from public.dose_ingredient_approval where ingredient_key='dapagliflozin_metformin';
select product_id, rule_key, rule_applies, strength_ratio, strength_mg_per_unit, ingredient_count from public.dose_product_map where product_id in (81030,81031,81032,81033) order by 1;
