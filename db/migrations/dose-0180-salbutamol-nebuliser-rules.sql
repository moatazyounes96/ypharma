-- dose-0180: main's item 6. There was no salbutamol nebuliser rule, only rule 316 (2 puffs of a 0.1 mg
-- metered-dose inhaler). Both rules below are written from the Egyptian Asthmarelief leaflet, whose own
-- dosage section reads: "Use in Adults and Children / Children: 4-12 years. 2.5mg / Adults: 5mg / This
-- dosage may be repeated as necessary every 4-6 hours." The 2.5 mg and 5 mg leaflets (EDA 35181 and
-- EDA 35182) carry the same text covering both strengths, so the approval records the single-label
-- exception rather than pretending they are two independent documents.
-- The two products stay OFF for now: the app applies every rule whose form_filter allows the product's
-- form, and form_class "inhalation" covers both a metered-dose inhaler and a nebuliser solution, so a
-- nebuliser ampoule would also show rule 316's "2 puffs every 4 to 6 hours". That needs a form
-- distinction, which is the build agent's code, not a data change.
select nextval('dose_rule_id_seq') as rid_adult \gset
insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, per,
  interval_hours, fixed_mg_low, fixed_mg_high, freq_en, note_en, source_publisher, source_title, source_section,
  source_quote, review_status, rule_scope, required_ingredient_count, dose_basis, form_filter, unit_strength_mg,
  dose_unit, indication_key, indication_en)
select :rid_adult, 'salbutamol', ingredient_label, 'inhalation', 'adult', 144, 'per_dose',
  4, 5, 5, '5 mg nebulised, repeated as necessary every 4 to 6 hours',
  'Nebuliser solution rule, separate from rule 316 which is a metered-dose inhaler rule. The leaflet dose for adults is one 5 mg/2.5 mL ampoule per nebulisation.',
  'Egyptian leaflet - Asthmarelief 5 mg/2.5 mL (EDA 35182, catalogue row 57415)', 'Asthmarelief', 'Dose and method of administration, use in adults and children',
  'Adults: 5mg. This dosage may be repeated as necessary every 4-6 hours.',
  'pending', 'single', 1, 'per_dose', 'inhalation', null, 'mg', indication_key, indication_en
  from public.dose_rule where id = 316;
select nextval('dose_rule_id_seq') as rid_child \gset
insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, age_max_months, per,
  interval_hours, fixed_mg_low, fixed_mg_high, freq_en, note_en, source_publisher, source_title, source_section,
  source_quote, review_status, rule_scope, required_ingredient_count, dose_basis, form_filter, unit_strength_mg,
  dose_unit, indication_key, indication_en)
select :rid_child, 'salbutamol', ingredient_label, 'inhalation', 'child', 48, 143, 'per_dose',
  4, 2.5, 2.5, '2.5 mg nebulised, repeated as necessary every 4 to 6 hours',
  'Nebuliser solution rule for children 4 to 12 years, separate from rule 316 which is a metered-dose inhaler rule. The leaflet adds that efficacy in infants under 18 months is uncertain.',
  'Egyptian leaflet - Asthmarelief 2.5 mg/2.5 mL (EDA 35181, catalogue row 57416)', 'Asthmarelief', 'Dose and method of administration, use in adults and children',
  'Children: 4-12 years. 2.5mg. This dosage may be repeated as necessary every 4-6 hours.',
  'pending', 'single', 1, 'per_dose', 'inhalation', null, 'mg', indication_key, indication_en
  from public.dose_rule where id = 316;
insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by) values
 (:rid_adult, 'Egyptian leaflet - Asthmarelief 5 mg/2.5 mL (EDA 35182, catalogue row 57415)', 'Asthmarelief', 'Dose and method of administration', 'Adults: 5mg. This dosage may be repeated as necessary every 4-6 hours.', '5 mg nebulised every 4 to 6 hours in adults', true, 'written from the leaflet dosage section'),
 (:rid_adult, 'Egyptian leaflet - Asthmarelief 2.5 mg/2.5 mL (EDA 35181, catalogue row 57416)', 'Asthmarelief', 'Dose and method of administration', 'Adults: 5mg. This dosage may be repeated as necessary every 4-6 hours.', '5 mg nebulised every 4 to 6 hours in adults', true, 'same leaflet text, the two files cover both strengths'),
 (:rid_child, 'Egyptian leaflet - Asthmarelief 5 mg/2.5 mL (EDA 35182, catalogue row 57415)', 'Asthmarelief', 'Dose and method of administration', 'Children: 4-12 years. 2.5mg. This dosage may be repeated as necessary every 4-6 hours.', '2.5 mg nebulised every 4 to 6 hours for children 4 to 12 years', true, 'written from the leaflet dosage section'),
 (:rid_child, 'Egyptian leaflet - Asthmarelief 2.5 mg/2.5 mL (EDA 35181, catalogue row 57416)', 'Asthmarelief', 'Dose and method of administration', 'Children: 4-12 years. 2.5mg. This dosage may be repeated as necessary every 4-6 hours.', '2.5 mg nebulised every 4 to 6 hours for children 4 to 12 years', true, 'same leaflet text, the two files cover both strengths');
update public.dose_rule set review_status='approved',
  reviewed_by='Moataz Younes (via main 2026-12-08 14:36 EET: "Write the salbutamol nebuliser rule from the Egyptian leaflet"); single documented label exception - the Egyptian Asthmarelief leaflet EDA 35181/35182, one document covering both strengths'
 where id in (:rid_adult, :rid_child);
update public.dose_product_map set concentration_mg_per_ml=2,
  form_note='Concentration set 2026-12-08 (dose-0180): the ampoule holds 5 mg in 2.5 mL, so 2 mg/mL. The volume renders as dose divided by concentration.'
 where product_id=57415;
update public.dose_product_map set concentration_mg_per_ml=1,
  form_note='Concentration set 2026-12-08 (dose-0180): the ampoule holds 2.5 mg in 2.5 mL, so 1 mg/mL. The volume renders as dose divided by concentration.'
 where product_id=57416;
select id, population, age_min_months, age_max_months, fixed_mg_low, interval_hours, review_status from public.dose_rule where id in (:rid_adult,:rid_child) order by id;
select product_id, rule_applies, strength_mg_per_unit, concentration_mg_per_ml from public.dose_product_map where product_id in (57415,57416) order by 1;
