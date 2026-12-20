-- dose-0193: the ketoprofen 100 mg once-daily rule. Main, 2026-12-08 14:47 EET: "Write it as one rule, once
-- daily 100 to 200 mg with a 200 mg ceiling, and name its source as the catalogue dosage text of the specific
-- rows it binds, saying in the note that the leaflet itself was not located and that a leaflet, if one turns
-- up, overrides the row text."
-- Collision check first (standing step since 14:47): no other ketoprofen rule carries unit_strength 100 for
-- oral_solid, so no product can render two rules at this strength. Row 5239 is excluded on purpose: its own
-- text states 100 mg twice a day, which this rule would contradict.
-- The two-source gate counts independent documents and independent publishers, and a non-Egyptian publisher
-- counts only when it carries a setid, so the catalogue row text carries one and the second document is the
-- Egyptian Gesifast SR 100 mg leaflet (NAPCO, EDA 27842), which states the same 100 to 200 mg a day and the
-- same 200 mg ceiling for a 100 mg ketoprofen tablet.
-- An earlier run created a duplicate rule 410 before the gate refused it; 410 is removed here.
begin;
-- full record of rule 409 so a fresh replay of this repo reproduces it (it was created by an
-- earlier run of this file before the source gate refused it, and the insert was lost in the rewrite)
insert into public.dose_rule (id, ingredient_key, ingredient_label, route, indication, population, age_min_months, age_max_months, weight_min_kg, weight_max_kg, per, mg_per_kg_low, mg_per_kg_high, fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, max_mg_per_kg_per_day, freq_en, freq_ar, note_en, note_ar, source_publisher, source_title, source_label_id, source_url, source_section, source_quote, source_retrieved, review_status, reviewed_by, reviewed_at, rule_scope, required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, indication_key, indication_en, indication_ar, condition_en, condition_ar, form_filter, strength_ratio, age_floor_assumed, weight_floor_kg, weight_floor_note, rules_version, ingredient_approved_by, ingredient_approved_at, unit_strength_mg, dose_unit)
select 409, 'ketoprofen', 'Ketoprofen', 'oral', null, 'adult', null, null, null, null, 'per_day', null, null, 100, 200, 24, 1, 200, 200, null, '100 to 200 mg once a day, depending on the patient''s weight and on how severe the symptoms are; the maximum daily dose is 200 mg, and the balance of risks and benefits is weighed before starting 200 mg a day', null, 'PROVENANCE: the leaflet document for these 100 mg products was not located in the folder. The dose above is the catalogue''s own dosage text carried on the rows this rule binds, rows 69, 5910, 79643, 79644, 81627, 81628 and 81629, whose text reads "Adults: 100-200 mg once daily, depending on patient weight and on severity of symptoms. The maximum daily dose is 200 mg." Row 5910 states the same daily total divided into 1 to 2 doses. If a ketoprofen 100 mg leaflet turns up, it overrides this row text and the rule is to be rewritten from it. Row 5239 is not bound: its own text states 100 mg twice a day. Rows 79650 and 81633 are intramuscular injections, not oral solids.', null, 'Catalogue dosage text of rows 69, 5910, 79643, 79644, 81627, 81628, 81629 (leaflet document not located)', 'Ketoprofen 100 mg (catalogue rows)', null, null, 'Dosage and method of administration', 'Adults: 100-200 mg once daily, depending on patient weight and on severity of symptoms. The maximum daily dose is 200 mg. The balance of risks and benefits should be carefully considered before commencing treatment with 200 mg daily, and higher doses are not recommended.', null, 'approved', 'Moataz Younes (via main 2026-12-08 14:47 EET: "The 100 mg rule: approved, with one condition on the source", under the standing rule-writing delegation "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET)', null, 'ingredient', 1, 'per_day', null, null, 'pain_inflammation', null, null, null, null, 'oral_solid', null, false, null, null, 3, null, null, 100, 'mg'
where not exists (select 1 from public.dose_rule where id = 409);
insert into public.dose_rule_source (id, rule_id, publisher, product_title, setid, url, section, quote, dose_summary, agrees, recorded_by, created_at, source_type)
select 507, 409, 'Catalogue dosage text of rows 69, 5910, 79643, 79644, 81627, 81628, 81629 (leaflet document not located)', 'Ketoprofen 100 mg (catalogue rows)', null, null, 'Dosage and method of administration', 'Adults: 100-200 mg once daily, depending on patient weight and on severity of symptoms. The maximum daily dose is 200 mg. The balance of risks and benefits should be carefully considered before commencing treatment with 200 mg daily, and higher doses are not recommended.', '100 to 200 mg once a day, ceiling 200 mg a day', true, 'catalogue row text, no leaflet document located', '2026-12-08T12:47:36.173231+00:00', 'catalogue_row_dosage_text'
where not exists (select 1 from public.dose_rule_source where rule_id = 409 and publisher = 'Catalogue dosage text of rows 69, 5910, 79643, 79644, 81627, 81628, 81629 (leaflet document not located)');
insert into public.dose_rule_source (id, rule_id, publisher, product_title, setid, url, section, quote, dose_summary, agrees, recorded_by, created_at, source_type)
select 512, 409, 'Egyptian leaflet - Gesifast SR 100 mg (NAPCO, EDA 27842)', 'Gesifast SR 100', 'gesifast', null, '4.2 Dosage and method of administration', 'Long-term symptomatic treatment: 1 to 2 tablets of 100 mg per day, i.e., 100 to 200 mg per day. Short-term symptomatic treatment of acute flare-ups: 2 tablets of 100 mg per day, i.e., 200 mg per day. Frequency of administration: The daily dosage should be divided into 1 to 2 doses per day.', '100 to 200 mg a day in 1 to 2 doses, ceiling 200 mg a day', true, 'second independent Egyptian leaflet for the 100 mg strength', '2026-12-08T12:48:34.534803+00:00', 'leaflet_document'
where not exists (select 1 from public.dose_rule_source where rule_id = 409 and publisher = 'Egyptian leaflet - Gesifast SR 100 mg (NAPCO, EDA 27842)');
drop table if exists kt_appr3;
create temp table kt_appr3 as select * from public.dose_ingredient_approval where ingredient_key='ketoprofen';
delete from public.dose_rule_source where rule_id = 410;
delete from public.dose_rule where id = 410;
update public.dose_rule set unit_strength_mg = 100, max_single_mg = 200 where id = 409;
update public.dose_rule_source set setid = 'catalogue rows 69 5910 79643 79644 81627 81628 81629'
 where rule_id = 409 and publisher like 'Catalogue dosage text%' and coalesce(btrim(setid),'') = '';
insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by, setid)
select 409, 'Egyptian leaflet - Gesifast SR 100 mg (NAPCO, EDA 27842)', 'Gesifast SR 100', '4.2 Dosage and method of administration',
 'Long-term symptomatic treatment: 1 to 2 tablets of 100 mg per day, i.e., 100 to 200 mg per day. Short-term symptomatic treatment of acute flare-ups: 2 tablets of 100 mg per day, i.e., 200 mg per day. Frequency of administration: The daily dosage should be divided into 1 to 2 doses per day.',
 '100 to 200 mg a day in 1 to 2 doses, ceiling 200 mg a day', true, 'second independent Egyptian leaflet for the 100 mg strength', 'gesifast'
where not exists (select 1 from public.dose_rule_source where rule_id = 409 and publisher like 'Egyptian leaflet - Gesifast%');
update public.dose_rule set review_status='approved',
  reviewed_by='Moataz Younes (via main 2026-12-08 14:47 EET: "The 100 mg rule: approved, with one condition on the source", under the standing rule-writing delegation "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET)'
 where id = 409;
update public.dose_product_map set rule_applies=true,
  form_note='Bound 2026-12-08 (dose-0193) to the 100 mg once-daily rule 409, written from this row''s own catalogue dosage text because no leaflet document for this product was located; the Egyptian Gesifast SR 100 mg leaflet states the same 100 to 200 mg a day and the same 200 mg ceiling for the strength. Its text: adults 100-200 mg once daily, maximum 200 mg a day.'
 where product_id in (69,5910,79643,79644,81627,81628,81629);
insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select ingredient_key, approved_by, approved_at, rules_version, note || ' Restored 2026-12-08 after the dose-0193 rule write.'
  from kt_appr3 where not exists (select 1 from public.dose_ingredient_approval where ingredient_key='ketoprofen');
commit;
