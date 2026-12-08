-- dose-0046: esomeprazole gets its intravenous rule, 16 of its vials come alive, and one capsule stops pretending to be
-- an injection.
--
-- Megaprazole (catalogue row 6341) and Esomeprazole - Advocure Pharmaceuticals (row 57425) both state parenteral
-- treatment with 20 to 40 mg once a day where the oral route is not possible, with 40 mg once daily for reflux
-- oesophagitis, as a slow intravenous injection over at least 3 minutes or an infusion over 10 to 30 minutes. Rule 359
-- carries the 20 to 40 mg range with a 40 mg daily ceiling.
--
-- The high-dose rebleeding regimen that Esomeprazole-Eva (row 71547) and Esomelodan (row 71599) carry, 80 mg as a bolus
-- then 8 mg an hour continuously, is recorded in the rule note and not published as a rule: the two labels the rule
-- rests on do not state it.
--
-- Catalogue row 55550 (Meprazole) is a capsule whose map row was classified as an injection; its leaflet text is the
-- capsule leaflet and its strength is 88.86 mg of esomeprazole magnesium, which matches neither oral rule. It is moved
-- to the solid class and left refused, so it goes to the oral-strength queue rather than the injection queue.
--
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, per, fixed_mg_low,
  fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved, review_status, rule_scope,
  required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, indication_key, indication_en,
  indication_ar, form_filter, rules_version, dose_unit)
values
  (359, 'esomeprazole', 'Esomeprazole', 'iv', 'adult', 216, 'dose', 20, 40, 24, 1, 40, 40,
   '20 to 40 mg once daily by slow intravenous injection or infusion; 40 mg once daily for reflux oesophagitis',
   '٢٠ إلى ٤٠ مجم مرة يوميًا بالحقن أو التسريب الوريدي البطيء؛ و٤٠ مجم مرة يوميًا في ارتجاع المريء',
   'Esomeprazole powder for intravenous injection or infusion. Megaprazole (catalogue row 6341) and Esomeprazole - Advocure Pharmaceuticals (row 57425) both state parenteral treatment with 20 to 40 mg once a day when the oral route is not possible, with 40 mg once daily for reflux oesophagitis, given as a slow intravenous injection over at least 3 minutes or an infusion over 10 to 30 minutes. Esomeprazole-Eva (row 71547) and Esomelodan (row 71599) carry a separate high-dose regimen for preventing rebleeding after endoscopic treatment, 80 mg as a bolus over 30 minutes followed by a continuous infusion of 8 mg an hour; that regimen is not part of this rule.',
   'إيزوميبرازول مسحوق للحقن أو التسريب الوريدي. نشرتا Megaprazole (صف ٦٣٤١) و Esomeprazole - Advocure Pharmaceuticals (صف ٥٧٤٢٥) تذكران العلاج بالحقن ٢٠ إلى ٤٠ مجم مرة يوميًا عندما يتعذر تناول الدواء بالفم، و٤٠ مجم مرة يوميًا في ارتجاع المريء، حقنًا وريديًا بطيئًا على مدى ٣ دقائق على الأقل أو تسريبًا على مدى ١٠ إلى ٣٠ دقيقة. وتحمل نشرتا Esomeprazole-Eva (صف ٧١٥٤٧) و Esomelodan (صف ٧١٥٩٩) نظامًا منفصلًا بجرعة عالية لمنع إعادة النزف بعد العلاج بالمنظار، ٨٠ مجم بلعة على مدى ٣٠ دقيقة ثم تسريب مستمر ٨ مجم في الساعة؛ وهذا النظام ليس جزءًا من هذه القاعدة.',
   'Egyptian leaflet - Megaprazole (catalogue row 6341)', 'Megaprazole', 'Dosage and administration',
   'Gastric acid-suppressing treatment when the oral route is not possible. Patients who cannot take oral medication may be treated parenterally with 20-40 mg once daily. Patients with reflux oesophagitis should receive 40 mg once daily.', '2026-12-08', 'pending', 'single_ingredient', 1, 'per_dose', 1, 1,
   'acid_suppression_iv',
   'Acid suppression when the oral route is not possible, reflux oesophagitis',
   'كبت حمض المعدة عندما يتعذر تناول الدواء بالفم، وارتجاع المريء',
   'injection', 3, 'mg')
on conflict (id) do nothing;

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
values
  (359, 'Egyptian leaflet - Megaprazole (catalogue row 6341)', 'Megaprazole', 'Dosage and administration',
   'Gastric acid-suppressing treatment when the oral route is not possible. Patients who cannot take oral medication may be treated parenterally with 20-40 mg once daily. Patients with reflux oesophagitis should receive 40 mg once daily.', '20 to 40 mg once daily', true, 'written from the leaflet dosage section'),
  (359, 'Egyptian leaflet - Esomeprazole - Advocure Pharmaceuticals (catalogue row 57425)',
   'Esomeprazole - Advocure Pharmaceuticals', 'Dosage and administration',
   'Adults, gastric antisecretory treatment when the oral route is not possible: patients unable to take oral medicine may be treated by injection with 20-40 mg once daily. Patients with reflux oesophagitis are to be treated with 40 mg once daily.', '20 to 40 mg once daily', true, 'written from the leaflet dosage section')
on conflict (rule_id, publisher, (coalesce(setid, ''))) do nothing;

update public.dose_rule set review_status = 'approved' where id = 359;

update public.dose_ingredient_approval
set approved_by = 'Moataz Younes',
    approved_at = '2026-12-08T07:11:00+00:00',
    note = note || ' Re-approved 2026-12-08 after rule 359 was added for the intravenous form, on his message of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"): write and approve in the same pass.'
where ingredient_key = 'esomeprazole';

update public.dose_product_map set form_class = 'solid'
where rule_key = 'esomeprazole' and product_id = 55550;

update public.dose_product_map set rule_applies = true
where rule_key = 'esomeprazole' and form_class = 'injection' and rule_applies = false and form_note is null
  and product_id in (
    5041, 5051, 5518, 6050, 6341, 6342, 6787, 55424, 57425, 58049,
    71547, 71599, 81827, 81828, 81849, 81850);

-- Verification: dose_approval_public reads esomeprazole 3 and 3, and products calculating rises by 16.
