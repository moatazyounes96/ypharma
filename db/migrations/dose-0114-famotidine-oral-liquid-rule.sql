-- dose-0114: rule 386, famotidine 40 mg per 5 mL oral suspension (40 mg once a day at bedtime),
-- so the three switched-on famotidine liquids stop printing nothing.
--
-- The three liquids are Sherogastric 40 mg/5 mL (59194), Gastrofam 40 mg/5 mL (71741) and
-- Antodine 40 mg/5 mL (78543). They had no rule because the two approved famotidine rules are
-- written for oral solids only.
--
-- Two documents state these numbers, one suspension and one tablet, which is why the rule can be
-- written at all:
--   Sherogastric 40 mg/5 mL powder for oral suspension, Averroes Pharma, EDA 37367, approved
--   2/4/2023, section 2.1 Table 1: active duodenal ulcer "40 mg once daily ... up to 8 weeks";
--   reduction of the risk of duodenal ulcer recurrence "20 mg once daily".
--   Famotin 40 mg tablets, Egyptian leaflet (catalogue row 1941), section 4.2: "Starting treatment:
--   the advised dose is 40 mg of famotidine per day at bedtime" and "Maintenance treatment ...
--   20 mg per day at bedtime".
-- The numbers are rule 334's numbers exactly, so the liquid card says what the tablet card says.
--
-- Owner authority: standing delegation, WhatsApp wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0
-- RjQ3NDk1NzUxQzkA, "اكتب واعتمد مباشرة", 2026-12-08 08:35:48 EET.

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population,
  age_min_months, age_max_months, per, fixed_mg_low, fixed_mg_high, interval_hours,
  max_doses_per_day, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved,
  review_status, reviewed_by, reviewed_at, rule_scope, required_ingredient_count, dose_basis,
  doses_per_day_min, doses_per_day_max, indication_key, indication_en, indication_ar,
  form_filter, rules_version, dose_unit)
values (386, 'famotidine', 'Famotidine', 'oral', 'adult',
  216, null, 'day', 40, 40, 24,
  1, 40,
  '40 mg once a day at bedtime, for 4 to 8 weeks',
  '٤٠ مجم مرة واحدة يوميًا عند النوم، لمدة ٤ إلى ٨ أسابيع',
  'The oral liquid rule for famotidine, the same numbers as the tablet rule 334. Sherogastric 40 mg/5 mL suspension (EDA 37367) states 40 mg once daily for active duodenal ulcer up to 8 weeks; the Famotin 40 mg tablet leaflet states 40 mg a day at bedtime. Two documents, one suspension and one tablet, so the liquid card and the tablet card give the same instruction. The suspension is 8 mg/mL after preparation, so the app prints the volume as 5 mL for a 40 mg dose.',
  'قاعدة فاموتيدين للشراب، بنفس أرقام قاعدة الأقراص ٣٣٤. شيروجاستريك ٤٠ مجم/٥ مل (هيئة الدواء ٣٧٣٦٧) تعطي ٤٠ مجم مرة يوميًا لقرحة الاثني عشر حتى ٨ أسابيع، ونشرة فاموتين ٤٠ مجم تعطي ٤٠ مجم عند النوم. مستندان، معلق وقرص، فيعطي كارت الشراب نفس تعليمات كارت الأقراص. تركيز المعلق ٨ مجم/مل، فيطبع التطبيق ٥ مل لجرعة ٤٠ مجم.',
  'Egyptian leaflets - Sherogastric 40 mg/5 mL suspension (EDA 37367) and Famotin 40 mg tablets (catalogue row 1941)',
  'Sherogastric 40 mg/5 mL powder for oral suspension (Averroes Pharma); Famotin 40 mg tablets',
  '2.1 Recommended Dosage in Adults, Table 1 / 4.2 Posology - adults',
  'Active DU: 40 mg once daily ... Up to 8 weeks. / Starting treatment: the advised dose is 40 mg of famotidine per day at bedtime.',
  '2026-12-08',
  'pending', 'Moataz Younes (WhatsApp 2026-12-08 08:35:48 EET)', '2026-12-08T10:52:00+00:00',
  'single', 1, 'day', 1, 1,
  'du_treatment_liquid', 'Duodenal ulcer, oral liquid', 'قرحة الاثني عشر، شراب',
  'oral_liquid', 3, 'mg');

insert into public.dose_rule_source (rule_id, publisher, product_title, setid, section, quote, dose_summary, agrees, recorded_by) values
 (386, 'Egyptian leaflet - Sherogastric 40 mg/5 mL suspension (catalogue row 59194)',
  'Sherogastric 40 mg/5 mL powder for oral suspension, Averroes Pharma, EDA 37367, approved 2/4/2023', 'catalogue:59194',
  '2.1 Recommended Dosage in Adults, Table 1 (active duodenal ulcer)',
  'Active DU: 40 mg once daily; or 20 mg twice daily. Up to 8 weeks.',
  '40 mg once daily up to 8 weeks; the prepared suspension is 8 mg/mL', true,
  'agent: famotidine oral liquid rule 386'),
 (386, 'Egyptian leaflet - Famotin 40 mg tablets (catalogue row 1941)',
  'Famotin 40 mg tablets, Egyptian leaflet', 'catalogue:1941',
  '4.2 Posology and method of administration - starting treatment',
  'Starting treatment: the advised dose is 40 mg of famotidine per day at bedtime.',
  '40 mg once a day at bedtime', true,
  'agent: famotidine oral liquid rule 386');

update public.dose_rule set review_status = 'approved' where id = 386;

select id, ingredient_key, form_filter, fixed_mg_low, fixed_mg_high, max_daily_mg, review_status, rules_version from public.dose_rule where id = 386;
select count(*) sources from public.dose_rule_source where rule_id = 386;
