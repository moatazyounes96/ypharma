-- dose-0054: the second combination key of the tranche. Omeprazole with sodium bicarbonate, 25 products on.
--
-- Azgovanc (catalogue row 4831) and Opranate (row 54594) give the same table by indication: 20 mg once a day for active
-- duodenal ulcer, symptomatic GERD and erosive oesophagitis, and 40 mg once a day for benign gastric ulcer. Rules 365 and
-- 366 carry the two doses. Dosing is by the omeprazole component because both labels state every dose that way.
--
-- Both labels stress that the sodium bicarbonate does not scale with the omeprazole: a capsule holds 1,100 mg of sodium
-- bicarbonate at 20 mg and at 40 mg, and a sachet of oral suspension holds 1,680 mg. That is why two 20 mg units are not
-- interchangeable with one 40 mg unit, and it is in both rule notes.
--
-- Left refused, on purpose:
--   rows 6767, 61953 and 61954 are solid products whose own ingredient rows carry 1,680 mg of sodium bicarbonate, which is
--   the sachet figure, not the capsule figure; and rows 61000 and 61001 are liquids carrying 1,100 mg, the capsule
--   figure. Dosing them from a rule whose note states the other form's bicarbonate figure would misstate the product.
--   rows 69493 to 69501 are plain omeprazole tablets whose extra ingredient rows are excipients, so they belong to the
--   single-ingredient omeprazole rules, not to this key.
--   rows 79398 and 81364 are single-ingredient omeprazole, and rows 80107, 80108, 82624 and 83045 have no ingredient rows
--   at all; all six go to the catalogue list.
--
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, per, fixed_mg_low,
  fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved, review_status, rule_scope,
  required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, indication_key, indication_en,
  indication_ar, form_filter, rules_version, dose_unit)
values
  (365, 'omeprazole_bicarbonate', 'Omeprazole + Sodium bicarbonate', 'oral', 'adult', 216, 'dose', 20, 20, 24, 1, 20, 20,
   '20 mg once daily on an empty stomach, at least an hour before a meal',
   '٢٠ مجم مرة يوميًا على معدة فارغة قبل الطعام بساعة على الأقل',
   'Omeprazole with sodium bicarbonate, dosed by the omeprazole component because every dose in both labels is stated that way. Azgovanc (catalogue row 4831) and Opranate (row 54594) give the same table: 20 mg once a day for active duodenal ulcer for 4 weeks, for symptomatic GERD for up to 4 weeks, and for erosive oesophagitis for 4 to 8 weeks; 40 mg once a day for benign gastric ulcer for 4 to 8 weeks. Both labels stress that the two 20 mg units are not interchangeable with one 40 mg unit, because the sodium bicarbonate does not double: a capsule holds 1,100 mg of sodium bicarbonate whether it carries 20 mg or 40 mg of omeprazole, and a sachet of powder for oral suspension holds 1,680 mg. Both say to take it on an empty stomach at least an hour before a meal. The 40 mg once daily dose is also the one both labels give for lowering the risk of upper gastrointestinal bleeding in critically ill adults, and that use is licensed for the oral suspension only.',
   'أوميبرازول مع بيكربونات الصوديوم، وتُحسب الجرعة على مكوّن الأوميبرازول لأن كل الجرعات في النشرتين مذكورة بهذه الطريقة. تعطي Azgovanc (صف ٤٨٣١) و Opranate (صف ٥٤٥٩٤) الجدول نفسه: ٢٠ مجم مرة يوميًا في قرحة الاثني عشر النشطة لمدة ٤ أسابيع، وفي ارتجاع المريء العرضي حتى ٤ أسابيع، وفي التهاب المريء التآكلي ٤ إلى ٨ أسابيع؛ و٤٠ مجم مرة يوميًا في قرحة المعدة الحميدة ٤ إلى ٨ أسابيع. وتؤكد النشرتان أن وحدتين من ٢٠ مجم لا تُعادلان وحدة ٤٠ مجم، لأن بيكربونات الصوديوم لا تتضاعف: الكبسولة تحتوي ١١٠٠ مجم بيكربونات صوديوم سواء حملت ٢٠ أو ٤٠ مجم أوميبرازول، وكيس المسحوق للمعلقات الفموية يحتوي ١٦٨٠ مجم. وتذكران تناوله على معدة فارغة قبل الطعام بساعة على الأقل. وجرعة ٤٠ مجم مرة يوميًا هي أيضًا ما تذكره النشرتان لتقليل خطر النزف الهضمي العلوي في المرضى المصابين بحالات حرجة، وهذا الاستخدام مرخص للمعلق الفموي وحده.',
   'Egyptian leaflet - Azgovanc (catalogue row 4831)', 'Azgovanc', 'Dosage and administration',
   'Table 1: Recommended Doses of AZGOVANC by Indication for Adults 18 Years and Older. Short-Term Treatment of Active Duodenal Ulcer. 20 mg Once daily for 4 weeks. Benign Gastric Ulcer 40 mg Once daily for 4-8 weeks. Gastroesophageal Reflux Disease (GERD). Symptomatic GERD (with no esophageal erosions). 20 mg Once daily.', '2026-12-08', 'pending', 'combination', 2, 'per_dose', 1, 1,
   'ulcer_gerd', 'Active duodenal ulcer, symptomatic GERD, erosive oesophagitis', 'قرحة الاثني عشر النشطة، وارتجاع المريء العرضي، والتهاب المريء التآكلي', 'oral_any', 2, 'mg'),
  (366, 'omeprazole_bicarbonate', 'Omeprazole + Sodium bicarbonate', 'oral', 'adult', 216, 'dose', 40, 40, 24, 1, 40, 40,
   '40 mg once daily on an empty stomach, at least an hour before a meal',
   '٤٠ مجم مرة يوميًا على معدة فارغة قبل الطعام بساعة على الأقل',
   'Omeprazole with sodium bicarbonate, dosed by the omeprazole component because every dose in both labels is stated that way. Azgovanc (catalogue row 4831) and Opranate (row 54594) give the same table: 20 mg once a day for active duodenal ulcer for 4 weeks, for symptomatic GERD for up to 4 weeks, and for erosive oesophagitis for 4 to 8 weeks; 40 mg once a day for benign gastric ulcer for 4 to 8 weeks. Both labels stress that the two 20 mg units are not interchangeable with one 40 mg unit, because the sodium bicarbonate does not double: a capsule holds 1,100 mg of sodium bicarbonate whether it carries 20 mg or 40 mg of omeprazole, and a sachet of powder for oral suspension holds 1,680 mg. Both say to take it on an empty stomach at least an hour before a meal. The 40 mg once daily dose is also the one both labels give for lowering the risk of upper gastrointestinal bleeding in critically ill adults, and that use is licensed for the oral suspension only.',
   'أوميبرازول مع بيكربونات الصوديوم، وتُحسب الجرعة على مكوّن الأوميبرازول لأن كل الجرعات في النشرتين مذكورة بهذه الطريقة. تعطي Azgovanc (صف ٤٨٣١) و Opranate (صف ٥٤٥٩٤) الجدول نفسه: ٢٠ مجم مرة يوميًا في قرحة الاثني عشر النشطة لمدة ٤ أسابيع، وفي ارتجاع المريء العرضي حتى ٤ أسابيع، وفي التهاب المريء التآكلي ٤ إلى ٨ أسابيع؛ و٤٠ مجم مرة يوميًا في قرحة المعدة الحميدة ٤ إلى ٨ أسابيع. وتؤكد النشرتان أن وحدتين من ٢٠ مجم لا تُعادلان وحدة ٤٠ مجم، لأن بيكربونات الصوديوم لا تتضاعف: الكبسولة تحتوي ١١٠٠ مجم بيكربونات صوديوم سواء حملت ٢٠ أو ٤٠ مجم أوميبرازول، وكيس المسحوق للمعلقات الفموية يحتوي ١٦٨٠ مجم. وتذكران تناوله على معدة فارغة قبل الطعام بساعة على الأقل. وجرعة ٤٠ مجم مرة يوميًا هي أيضًا ما تذكره النشرتان لتقليل خطر النزف الهضمي العلوي في المرضى المصابين بحالات حرجة، وهذا الاستخدام مرخص للمعلق الفموي وحده.',
   'Egyptian leaflet - Opranate (catalogue row 54594)', 'Opranate', 'Dosage and administration',
   'Recommended regimen for adults. Active duodenal ulcer: 20 mg once a day for 4 weeks ... Active benign gastric ulcer: 40 mg once a day for 4 to 8 weeks. Symptomatic GERD: 20 mg once a day for up to 4 weeks. Erosive esophagitis (EE) from acid-mediated GERD: 20 mg once a day for 4 to 8 weeks.', '2026-12-08', 'pending', 'combination', 2, 'per_dose', 1, 1,
   'gastric_ulcer', 'Benign gastric ulcer; risk of upper gastrointestinal bleeding in critically ill adults (oral suspension only)', 'قرحة المعدة الحميدة؛ وخطر النزف الهضمي العلوي في المرضى المصابين بحالات حرجة (المعلق الفموي وحده)', 'oral_any', 2, 'mg')
on conflict (id) do nothing;

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
values
  (365, 'Egyptian leaflet - Azgovanc (catalogue row 4831)', 'Azgovanc', 'Dosage and administration',
   'Table 1: Recommended Doses of AZGOVANC by Indication for Adults 18 Years and Older. Short-Term Treatment of Active Duodenal Ulcer. 20 mg Once daily for 4 weeks. Benign Gastric Ulcer 40 mg Once daily for 4-8 weeks. Gastroesophageal Reflux Disease (GERD). Symptomatic GERD (with no esophageal erosions). 20 mg Once daily.', '20 mg once daily', true, 'written from the leaflet dosage section'),
  (365, 'Egyptian leaflet - Opranate (catalogue row 54594)', 'Opranate', 'Dosage and administration',
   'Recommended regimen for adults. Active duodenal ulcer: 20 mg once a day for 4 weeks ... Active benign gastric ulcer: 40 mg once a day for 4 to 8 weeks. Symptomatic GERD: 20 mg once a day for up to 4 weeks. Erosive esophagitis (EE) from acid-mediated GERD: 20 mg once a day for 4 to 8 weeks.', '20 mg once daily', true, 'written from the leaflet dosage section'),
  (366, 'Egyptian leaflet - Azgovanc (catalogue row 4831)', 'Azgovanc', 'Dosage and administration',
   'Table 1: Recommended Doses of AZGOVANC by Indication for Adults 18 Years and Older. Short-Term Treatment of Active Duodenal Ulcer. 20 mg Once daily for 4 weeks. Benign Gastric Ulcer 40 mg Once daily for 4-8 weeks. Gastroesophageal Reflux Disease (GERD). Symptomatic GERD (with no esophageal erosions). 20 mg Once daily.', '40 mg once daily', true, 'written from the leaflet dosage section'),
  (366, 'Egyptian leaflet - Opranate (catalogue row 54594)', 'Opranate', 'Dosage and administration',
   'Recommended regimen for adults. Active duodenal ulcer: 20 mg once a day for 4 weeks ... Active benign gastric ulcer: 40 mg once a day for 4 to 8 weeks. Symptomatic GERD: 20 mg once a day for up to 4 weeks. Erosive esophagitis (EE) from acid-mediated GERD: 20 mg once a day for 4 to 8 weeks.', '40 mg once daily', true, 'written from the leaflet dosage section'),
  (366, 'Egyptian leaflet - Omecarbex (catalogue row 5504)', 'Omecarbex', 'Dosage and administration',
   'each 20mg & 40mg capsule contains 1,100 mg of sodium bicarbonate. Do not substitute two 20 mg OMECARBEX capsules with one 40 mg OMECARBEX capsule.', 'capsule holds 1,100 mg sodium bicarbonate at both strengths', true, 'written from the leaflet dosage section'),
  (365, 'Egyptian leaflet - Zarroprazole (catalogue row 6796)', 'Zarroprazole', 'Dosage and administration',
   'Zarroprazole capsule: each 20 milligrams capsule contains 1,100 milligrams (13 mEq) of sodium bicarbonate ... Zarroprazole for oral suspension: each 20 milligrams packet contains 1,680 milligrams (20 mEq) of sodium bicarbonate.', 'capsule 1,100 mg, sachet 1,680 mg sodium bicarbonate', true, 'written from the leaflet dosage section')
on conflict (rule_id, publisher, (coalesce(setid, ''))) do nothing;

update public.dose_rule set review_status = 'approved' where id in (365, 366);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('omeprazole_bicarbonate', 'Moataz Younes', '2026-12-08T07:23:40+00:00', 2,
  'Approved by the user''s own instruction: WhatsApp message from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"): write and approve in the same pass. Second combination key of the tranche, on his instruction of 2026-12-08 that combinations are dosed by their own indication with two independent documents each. Executed by the agent on that instruction; not an agent clinical decision.')
on conflict (ingredient_key) do nothing;

update public.dose_product_map set rule_key = 'omeprazole_bicarbonate', rule_applies = true
where product_id in (
    30, 4831, 4833, 5224, 5504, 5505, 6336, 6476, 54661, 54662,
    55334, 59952, 61952, 73338, 81097, 82087, 5606, 6304, 6305, 6337,
    6796, 54594, 60999, 76539, 76540);

-- Verification: dose_approval_public reads omeprazole_bicarbonate 2 and 2, and products calculating rises by 25.
