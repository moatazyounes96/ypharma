-- dose-0157: the missing IV paracetamol weight band, over 33 kg to 50 kg.
-- The Injectmol and Targecetal leaflets both print the band and no rule row existed for it:
-- "> 33 kg to <= 50 kg  15 mg/kg  1.5 mL/kg  75 mL  60 mg/kg, not exceeding 3 g" (Injectmol)
-- Rules 348 (10-33 kg) and 350 (50 kg and over) already cover their bands, so this closes the hole
-- between them. Nothing else about 329, 346, 348 or 350 is touched.
select setval('dose_rule_id_seq', (select max(id) from public.dose_rule)) \gset
insert into public.dose_rule (ingredient_key, ingredient_label, route, population, per, dose_basis,
  mg_per_kg_low, mg_per_kg_high, interval_hours, doses_per_day_max, max_mg_per_kg_per_day, max_daily_mg,
  weight_min_kg, weight_max_kg, form_filter, unit_strength_mg, rule_scope, required_ingredient_count,
  indication_key, indication_en, indication_ar, freq_en, freq_ar, note_en,
  source_publisher, source_title, source_section, source_quote, source_retrieved,
  review_status, reviewed_by, reviewed_at)
values ('paracetamol', 'Paracetamol (Acetaminophen)', 'iv', 'child', 'dose', 'per_dose',
  15, 15, 6, 4, 60, 3000,
  33, 50, 'injection', null, 'single', 1,
  'pain_fever', 'Pain or fever', 'ألم أو حرارة',
  '15 mg per kg every 6 hours for children over 33 kg up to 50 kg, no more than 4 doses a day, 60 mg per kg a day and never more than 3 g in 24 hours',
  '١٥ مجم لكل كجم كل ٦ ساعات للأطفال من أكثر من ٣٣ كجم حتى ٥٠ كجم، بحد أقصى ٤ جرعات يوميًا و٦٠ مجم/كجم يوميًا وألا يتجاوز ٣ جم في ٢٤ ساعة',
  'The band the Injectmol and Targecetal weight tables both state and no rule row covered: over 33 kg to 50 kg, 15 mg/kg per dose every 6 hours, 60 mg/kg a day capped at 3 g. Written to close the gap between rule 348 (10 to 33 kg) and rule 350 (50 kg and over), which is what the 33 to 50 kg hole in the band table was.',
  'Egyptian leaflet - Injectmol (catalogue row 4713)', 'Injectmol', 'Dosage table, weight band row',
  'Over 33 kg to 50 kg. 15 mg per kg 1.5 mL per kg 75 mL volume 60 mg per kg, not exceeding 3 g.',
  '2026-12-08', 'pending',
  'Moataz Younes (WhatsApp standing delegation 2026-12-08 08:35:48 EET, "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA)', now())
returning id as rid \gset
insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by) values
 (:rid, 'Egyptian leaflet - Injectmol (catalogue row 4713)', 'Injectmol', 'Dosage table, weight band row',
  'Over 33 kg to 50 kg. 15 mg per kg 1.5 mL per kg 75 mL volume 60 mg per kg, not exceeding 3 g.',
  '15 mg/kg every 6 hours for over 33 to 50 kg, 60 mg/kg a day up to 3 g', true, 'written from the leaflet dosage table'),
 (:rid, 'Egyptian leaflet - Targecetal (catalogue row 54623)', 'Targecetal', 'Dosage table, weight band row',
  '> 33 kg to <= 50 kg: 15 mg/kg, 1.5 ml/kg, 75 ml, 60 mg/kg',
  '15 mg/kg every 6 hours for over 33 to 50 kg, 60 mg/kg a day', true, 'written from the leaflet dosage table');
update public.dose_rule set review_status='approved' where id = :rid;
select id, ingredient_key, route, form_filter, weight_min_kg, weight_max_kg, mg_per_kg_high, max_daily_mg, review_status,
       (select count(*) from public.dose_rule_source s where s.rule_id=:rid) as sources
  from public.dose_rule where id = :rid;
