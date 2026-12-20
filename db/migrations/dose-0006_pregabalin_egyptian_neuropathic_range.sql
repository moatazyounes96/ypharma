-- 0006: correct pregabalin's two neuropathic pain rules from the US caps to the Egyptian range.
--
-- Rule 259, diabetic peripheral neuropathy: was 150 to 300 mg a day, maximum 300 mg a day (100 mg
-- three times a day, US label). Now 150 to 600 mg a day in two or three divided doses, start 150 mg,
-- 300 mg after 3 to 7 days, maximum 600 mg a day. Egyptian source: Irenypathic, catalogue row 3073.
-- Rule 260, postherpetic neuralgia: was 75 to 150 mg twice a day (150 to 300 mg a day) with above
-- 300 mg reserved for tolerant patients. Now the same 150 to 600 mg a day range. Egyptian source:
-- Hexgabalin, catalogue row 3131.
--
-- Both rules are pending after this and pregabalin is under the ingredient gate, so its 106 products
-- are dark until the owner approves. Rule 261 (adult seizures, 150 to 600 mg a day) was confirmed
-- against the same leaflets and keeps its approval; rules 264 (fibromyalgia) and 265 (spinal injury
-- pain) are not named in the Egyptian leaflets, so they keep their US source and their approval.
--
-- The old numbers are recorded here on purpose, so the change can be read without the database.

begin;

update public.dose_rule set
  fixed_mg_high = 600, max_daily_mg = 600, max_single_mg = 200,
  doses_per_day_min = 2, doses_per_day_max = 3, interval_hours = 8, max_doses_per_day = 3,
  freq_en = '150 mg to 600 mg a day in two or three divided doses; start at 150 mg a day, 300 mg a day after 3 to 7 days, maximum 600 mg a day',
  source_publisher = 'Egyptian leaflet - Irenypathic (catalogue row 3073)',
  source_title = 'Irenypathic', source_section = 'Dosage (catalogue row 3073)',
  source_quote = 'The dose range is 150 to 600 mg per day, given in two or three divided doses. Pregabalin treatment can start at 150 mg per day in two or three divided doses. Depending on the individual patient''s response and tolerability, the dose may go up to 300 mg per day after 3 to 7 days, and if needed to a maximum of 600 mg per day after another 7 days.', source_retrieved = '2026-12-08',
  source_label_id = null, source_url = null,
  note_en = 'Corrected on 2026-12-08 to the Egyptian leaflets, which give 150 to 600 mg a day for neuropathic pain in two or three divided doses, starting at 150 mg and rising to 300 mg after 3 to 7 days. The US label this rule used to follow caps diabetic peripheral neuropathy at 300 mg a day; that cap is not in the Egyptian leaflets and no longer applies. Doses assume creatinine clearance of at least 60 mL/min: the leaflet requires a reduction below that and this calculator does not take renal function.', note_ar = 'عُدّلت في ٢٠٢٦-١٢-٠٨ وفق النشرات المصرية التي تعطي ١٥٠ إلى ٦٠٠ مجم يوميًا لألم الاعتلال العصبي في جرعتين أو ثلاث، بدءًا من ١٥٠ مجم والرفع إلى ٣٠٠ مجم بعد ٣ إلى ٧ أيام. وكانت النشرة الأمريكية التي كانت القاعدة تتبعها تحدد سقفًا ٣٠٠ مجم يوميًا لاعتلال الأعصاب السكري، وهذا السقف غير موجود في النشرات المصرية ولم يعد ينطبق. الجرعات تفترض تصفية كرياتينين ٦٠ مل/دقيقة أو أكثر، والنشرة توجب التخفيض تحت ذلك وهذه الحاسبة لا تأخذ وظائف الكلى.',
  review_status = 'pending', reviewed_by = null, reviewed_at = null
 where id = 259;

update public.dose_rule set
  fixed_mg_high = 600, max_daily_mg = 600, max_single_mg = 200,
  doses_per_day_min = 2, doses_per_day_max = 3, interval_hours = 8, max_doses_per_day = 3,
  freq_en = '150 mg to 600 mg a day in two or three divided doses; start at 150 mg a day, 300 mg a day after 3 to 7 days, maximum 600 mg a day',
  source_publisher = 'Egyptian leaflet - Hexgabalin (catalogue row 3131)',
  source_title = 'Hexgabalin', source_section = 'Dosage (catalogue row 3131)',
  source_quote = 'The dose range is 150 to 600 mg a day, given in two or three divided doses. Neuropathic pain. Pregabalin treatment can start at 150 mg a day, given in two or three divided doses. Depending on how the patient responds and tolerates the drug, the dose can be raised to 300 mg a day after 3 to 7 days, and if needed to a maximum of 600 mg a day after another 7-day interval.', source_retrieved = '2026-12-08',
  source_label_id = null, source_url = null,
  note_en = 'Corrected on 2026-12-08 to the Egyptian leaflets, which give 150 to 600 mg a day for neuropathic pain in two or three divided doses. The US label this rule used to follow starts postherpetic neuralgia at 75 to 150 mg twice a day and reserves above 300 mg a day for patients who tolerate that dose; the Egyptian leaflet states the 150 to 600 mg range directly. Doses assume creatinine clearance of at least 60 mL/min.', note_ar = 'عُدّلت في ٢٠٢٦-١٢-٠٨ وفق النشرات المصرية التي تعطي ١٥٠ إلى ٦٠٠ مجم يوميًا لألم الاعتلال العصبي في جرعتين أو ثلاث. وكانت النشرة الأمريكية التي كانت القاعدة تتبعها تبدأ من ٧٥ إلى ١٥٠ مجم مرتين يوميًا وتخصص ما فوق ٣٠٠ مجم يوميًا لمن يتحمل تلك الجرعة، أما النشرة المصرية فتذكر المدى ١٥٠ إلى ٦٠٠ مجم مباشرة. الجرعات تفترض تصفية كرياتينين ٦٠ مل/دقيقة أو أكثر.',
  review_status = 'pending', reviewed_by = null, reviewed_at = null
 where id = 260;

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select 259, 'DailyMed (FDA label)', 'Pregabalin Capsule', 'Dosage and Administration', 'The maximum recommended dose of pregabalin capsules is 100 mg three times a day (300 mg/day) in patients with creatinine clearance of at least 60 mL/min. Begin dosing at 50 mg three times a day (150 mg/day).', '50 mg three times a day to start, up to 100 mg three times a day (300 mg/day)', true, 'backfill: the single source this rule was written from'
where not exists (select 1 from public.dose_rule_source where rule_id = 259 and publisher = 'DailyMed (FDA label)');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select 260, 'DailyMed (FDA label)', 'Pregabalin Capsule', 'Dosage and Administration', 'The recommended dose of pregabalin capsules is 75 mg to 150 mg two times a day, or 50 mg to 100 mg three times a day (150 mg to 300 mg/day) in patients with creatinine clearance of at least 60 mL/min.', '75 mg to 150 mg twice a day, or 50 mg to 100 mg three times a day', true, 'backfill: the single source this rule was written from'
where not exists (select 1 from public.dose_rule_source where rule_id = 260 and publisher = 'DailyMed (FDA label)');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select 259, 'Egyptian leaflet - Hexgabalin (catalogue row 3131)', 'Hexgabalin', 'Dosage (catalogue row 3131)', 'The dose range is 150 to 600 mg a day, given in two or three divided doses. Neuropathic pain. Pregabalin treatment can start at 150 mg a day, given in two or three divided doses. Depending on how the patient responds and tolerates the drug, the dose can be raised to 300 mg a day after 3 to 7 days, and if needed to a maximum of 600 mg a day after another 7-day interval.', '150 to 600 mg a day in two or three divided doses', true, 'Agent (catalogue read 2026-12-08)'
where not exists (select 1 from public.dose_rule_source where rule_id = 259 and publisher = 'Egyptian leaflet - Hexgabalin (catalogue row 3131)');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select 260, 'Egyptian leaflet - Irenypathic (catalogue row 3073)', 'Irenypathic', 'Dosage (catalogue row 3073)', 'The dose range is 150 to 600 mg per day, given in two or three divided doses. Pregabalin treatment can start at 150 mg per day in two or three divided doses. Depending on the individual patient''s response and tolerability, the dose may go up to 300 mg per day after 3 to 7 days, and if needed to a maximum of 600 mg per day after another 7 days.', '150 to 600 mg a day in two or three divided doses', true, 'Agent (catalogue read 2026-12-08)'
where not exists (select 1 from public.dose_rule_source where rule_id = 260 and publisher = 'Egyptian leaflet - Irenypathic (catalogue row 3073)');

commit;

-- Verification: 259 and 260 pending at 150 to 600 mg a day with Egyptian publishers, 261, 264 and 265
-- still approved, and no approval row until the owner signs the two corrections off.
--   select id, indication_key, review_status, fixed_mg_low, fixed_mg_high, max_daily_mg, source_publisher
--     from public.dose_rule where ingredient_key='pregabalin' order by id;
--   select * from public.dose_approval_public where ingredient_key='pregabalin';
