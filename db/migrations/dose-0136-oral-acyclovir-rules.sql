-- dose-0136: oral acyclovir, the missing rules. 49 acyclovir rows exist in the map and every oral one
-- was dark because the only two rules in the set (215, 216) are injection-only and pending.
--
-- Source, one documented label: ZOVIRAX 400 mg tablets, Egyptian EDA leaflet EDA-23536, section 4.2.
-- Its own words:
--   "Treatment of herpes simplex infections: 200 mg Aciclovir should be taken five times daily at
--    approximately four hourly intervals omitting the night timed dose. Treatment should continue for
--    5 days" (double to 400 mg in severely immunocompromised patients).
--   "Suppression of herpes simplex infections in immunocompetent patients: 200 mg Aciclovir should be
--    taken four times daily ... Many patients may be conveniently managed on a regimen of 400 mg
--    Aciclovir twice daily at approximately twelve-hourly intervals."
--   "Prophylaxis of herpes simplex infections in immunocompromised patients: 200 mg Aciclovir should
--    be taken four times daily."
--   "Treatment of varicella and herpes zoster infections: 800 mg Aciclovir should be taken five times
--    daily at approximately four-hourly intervals, omitting the night time dose."
--   Renal impairment: "for patients with severe renal impairment (creatinine clearance less than
--    10 ml/minute) an adjustment of dosage to 200 mg aciclovir twice daily ... is recommended"; for
--    zoster "800 mg aciclovir twice daily ... for severe renal impairment ... and to 800 mg aciclovir
--    three times daily ... for moderate renal impairment (creatinine clearance in the range
--    10-25 ml/minute)".
-- The same leaflet covers the oral suspension regimens ("200mg Aciclovir suspension ... five times
-- daily"), so the liquid rule rests on it too; the row's own concentration decides the volume.
--
-- 391 solid 200 mg: herpes simplex treatment, 200 mg five times a day.
-- 392 solid 400 mg: herpes simplex suppression, 400 mg twice a day.
-- 393 solid 800 mg: herpes zoster and varicella, 800 mg five times a day.
-- 394 oral liquid: herpes simplex treatment, 200 mg five times a day (volume from the row).
--
-- Owner authority: standing delegation, WhatsApp wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0
-- RjQ3NDk1NzUxQzkA, "اكتب واعتمد مباشرة", 2026-12-08 08:35:48 EET.

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population,
  age_min_months, age_max_months, per, fixed_mg_low, fixed_mg_high, interval_hours,
  max_doses_per_day, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved,
  review_status, reviewed_by, reviewed_at, rule_scope, required_ingredient_count, dose_basis,
  doses_per_day_min, doses_per_day_max, indication_key, indication_en, indication_ar,
  form_filter, rules_version, dose_unit, unit_strength_mg)
values
(391, 'acyclovir', 'Aciclovir', 'oral', 'adult', 216, null, 'dose', 200, 200, 4, 5, 1000,
 '200 mg five times a day, about every 4 hours, skipping the night dose, for 5 days',
 '٢٠٠ مجم خمس مرات يوميًا، كل ٤ ساعات تقريبًا، مع تخطي جرعة الليل، لمدة ٥ أيام',
 'Oral aciclovir 200 mg tablets: herpes simplex treatment. ZOVIRAX 400 mg leaflet (EDA-23536) section 4.2: 200 mg five times daily at four-hourly intervals omitting the night dose, for 5 days; doubled to 400 mg in severely immunocompromised patients. Renal impairment: 200 mg twice daily when creatinine clearance is below 10 ml/min.',
 'أسيكلوفير أقراص ٢٠٠ مجم: علاج الهربس البسيط. نشرة زوفيراكس ٤٠٠ مجم (هيئة الدواء ٢٣٥٣٦) البند ٤.٢: ٢٠٠ مجم خمس مرات يوميًا كل ٤ ساعات مع تخطي جرعة الليل لمدة ٥ أيام، وتُضاعف إلى ٤٠٠ مجم في نقص المناعة الشديد. في القصور الكلوي: ٢٠٠ مجم مرتين يوميًا عند تصفية الكرياتينين أقل من ١٠ مل/دقيقة.',
 'Egyptian leaflet - ZOVIRAX 400 mg tablets (EDA 23536)', 'ZOVIRAX 400 mg tablets',
 '4.2 Posology and method of administration - treatment of herpes simplex infections',
 'Treatment of herpes simplex infections: 200 mg Aciclovir should be taken five times daily at approximately four hourly intervals omitting the night timed dose.',
 '2026-12-08', 'pending',
 'Moataz Younes (WhatsApp 2026-12-08 08:35:48 EET); single documented label exception - ZOVIRAX 400 mg tablets (EDA 23536)',
 '2026-12-08T12:08:00+00:00', 'single', 1, 'dose', 5, 5,
 'herpes_simplex_treatment', 'Herpes simplex, treatment', 'الهربس البسيط، علاج', 'oral_solid', 3, 'mg', 200),
(392, 'acyclovir', 'Aciclovir', 'oral', 'adult', 216, null, 'dose', 400, 400, 12, 2, 800,
 '400 mg twice a day, about every 12 hours',
 '٤٠٠ مجم مرتين يوميًا، كل ١٢ ساعة تقريبًا',
 'Oral aciclovir 400 mg tablets: herpes simplex suppression in immunocompetent patients. ZOVIRAX 400 mg leaflet (EDA-23536) section 4.2: 200 mg four times daily, and "many patients may be conveniently managed on a regimen of 400 mg Aciclovir twice daily at approximately twelve-hourly intervals"; 200 mg four times daily is the prophylaxis dose in immunocompromised patients.',
 'أسيكلوفير أقراص ٤٠٠ مجم: تثبيط الهربس البسيط في المرضى ذوي المناعة السليمة. نشرة زوفيراكس ٤٠٠ مجم (٢٣٥٣٦) البند ٤.٢: ٢٠٠ مجم أربع مرات يوميًا، وكثير من المرضى يمكن ضبطهم على ٤٠٠ مجم مرتين يوميًا كل ١٢ ساعة؛ و٢٠٠ مجم أربع مرات يوميًا هي جرعة الوقاية في نقص المناعة.',
 'Egyptian leaflet - ZOVIRAX 400 mg tablets (EDA 23536)', 'ZOVIRAX 400 mg tablets',
 '4.2 Posology and method of administration - suppression of herpes simplex infections',
 'Many patients may be conveniently managed on a regimen of 400 mg Aciclovir twice daily at approximately twelve-hourly intervals.',
 '2026-12-08', 'pending',
 'Moataz Younes (WhatsApp 2026-12-08 08:35:48 EET); single documented label exception - ZOVIRAX 400 mg tablets (EDA 23536)',
 '2026-12-08T12:08:00+00:00', 'single', 1, 'dose', 2, 2,
 'herpes_simplex_suppression', 'Herpes simplex, suppression', 'الهربس البسيط، تثبيط', 'oral_solid', 3, 'mg', 400),
(393, 'acyclovir', 'Aciclovir', 'oral', 'adult', 216, null, 'dose', 800, 800, 4, 5, 4000,
 '800 mg five times a day, about every 4 hours, skipping the night dose',
 '٨٠٠ مجم خمس مرات يوميًا، كل ٤ ساعات تقريبًا، مع تخطي جرعة الليل',
 'Oral aciclovir 800 mg tablets: herpes zoster and varicella. ZOVIRAX 400 mg leaflet (EDA-23536) section 4.2: 800 mg five times daily at four-hourly intervals omitting the night dose. Renal impairment: 800 mg twice daily when creatinine clearance is below 10 ml/min, 800 mg three times daily when it is 10 to 25 ml/min.',
 'أسيكلوفير أقراص ٨٠٠ مجم: الهربس النطاقي والجديري. نشرة زوفيراكس ٤٠٠ مجم (٢٣٥٣٦) البند ٤.٢: ٨٠٠ مجم خمس مرات يوميًا كل ٤ ساعات مع تخطي جرعة الليل. في القصور الكلوي: ٨٠٠ مجم مرتين يوميًا عند تصفية أقل من ١٠ مل/دقيقة، و٨٠٠ مجم ثلاث مرات يوميًا عند ١٠ إلى ٢٥ مل/دقيقة.',
 'Egyptian leaflet - ZOVIRAX 400 mg tablets (EDA 23536)', 'ZOVIRAX 400 mg tablets',
 '4.2 Posology and method of administration - treatment of varicella and herpes zoster infections',
 'Treatment of varicella and herpes zoster infections: 800 mg Aciclovir should be taken five times daily at approximately four-hourly intervals, omitting the night time dose.',
 '2026-12-08', 'pending',
 'Moataz Younes (WhatsApp 2026-12-08 08:35:48 EET); single documented label exception - ZOVIRAX 400 mg tablets (EDA 23536)',
 '2026-12-08T12:08:00+00:00', 'single', 1, 'dose', 5, 5,
 'herpes_zoster', 'Herpes zoster and varicella', 'الهربس النطاقي والجديري', 'oral_solid', 3, 'mg', 800),
(394, 'acyclovir', 'Aciclovir', 'oral', 'adult', 216, null, 'dose', 200, 200, 4, 5, 1000,
 '200 mg five times a day, about every 4 hours, skipping the night dose, for 5 days',
 '٢٠٠ مجم خمس مرات يوميًا، كل ٤ ساعات تقريبًا، مع تخطي جرعة الليل، لمدة ٥ أيام',
 'Oral aciclovir suspension: herpes simplex treatment. ZOVIRAX 400 mg leaflet (EDA-23536) section 4.2 gives the suspension regimen in the same words as the tablets, "200mg Aciclovir suspension ... five times daily at approximately four hourly intervals omitting the night timed dose". The dose is 200 mg; the app divides it by the row concentration, so a 200 mg/5 mL suspension prints 5 mL and a 400 mg/5 mL suspension prints 2.5 mL.',
 'أسيكلوفير معلق فموي: علاج الهربس البسيط. نشرة زوفيراكس ٤٠٠ مجم (٢٣٥٣٦) البند ٤.٢ تعطي المعلق بنفس صيغة الأقراص: ٢٠٠ مجم خمس مرات يوميًا كل ٤ ساعات مع تخطي جرعة الليل. الجرعة ٢٠٠ مجم، ويقسمها التطبيق على تركيز الصنف، فيطبع ٥ مل لمعلق ٢٠٠ مجم/٥ مل و٢.٥ مل لمعلق ٤٠٠ مجم/٥ مل.',
 'Egyptian leaflet - ZOVIRAX 400 mg tablets (EDA 23536)', 'ZOVIRAX 400 mg tablets',
 '4.2 Posology and method of administration - herpes simplex, oral suspension',
 'For treatment of herpes simplex infections, 200mg Aciclovir suspension should be taken five times daily at approximately four hourly intervals omitting the night time dose.',
 '2026-12-08', 'pending',
 'Moataz Younes (WhatsApp 2026-12-08 08:35:48 EET); single documented label exception - ZOVIRAX 400 mg tablets (EDA 23536)',
 '2026-12-08T12:08:00+00:00', 'single', 1, 'dose', 5, 5,
 'herpes_simplex_treatment_liquid', 'Herpes simplex, oral suspension', 'الهربس البسيط، معلق', 'oral_liquid', 3, 'mg', null);

insert into public.dose_rule_source (rule_id, publisher, product_title, setid, section, quote, dose_summary, agrees, recorded_by) values
 (391, 'Egyptian leaflet - ZOVIRAX 400 mg tablets (EDA 23536)', 'ZOVIRAX 400 mg tablets, EDA 23536', 'eda:23536',
  '4.2 Posology - treatment of herpes simplex infections',
  'Treatment of herpes simplex infections: 200 mg Aciclovir should be taken five times daily at approximately four hourly intervals omitting the night timed dose.',
  '200 mg five times daily, 5 days', true, 'agent: oral acyclovir rule 391'),
 (392, 'Egyptian leaflet - ZOVIRAX 400 mg tablets (EDA 23536)', 'ZOVIRAX 400 mg tablets, EDA 23536', 'eda:23536',
  '4.2 Posology - suppression of herpes simplex infections',
  'Many patients may be conveniently managed on a regimen of 400 mg Aciclovir twice daily at approximately twelve-hourly intervals.',
  '400 mg twice daily', true, 'agent: oral acyclovir rule 392'),
 (393, 'Egyptian leaflet - ZOVIRAX 400 mg tablets (EDA 23536)', 'ZOVIRAX 400 mg tablets, EDA 23536', 'eda:23536',
  '4.2 Posology - treatment of varicella and herpes zoster infections',
  'Treatment of varicella and herpes zoster infections: 800 mg Aciclovir should be taken five times daily at approximately four-hourly intervals, omitting the night time dose.',
  '800 mg five times daily', true, 'agent: oral acyclovir rule 393'),
 (394, 'Egyptian leaflet - ZOVIRAX 400 mg tablets (EDA 23536)', 'ZOVIRAX 400 mg tablets, EDA 23536', 'eda:23536',
  '4.2 Posology - herpes simplex, oral suspension',
  'For treatment of herpes simplex infections, 200mg Aciclovir suspension should be taken five times daily at approximately four hourly intervals omitting the night time dose.',
  '200 mg five times daily (volume from the row concentration)', true, 'agent: oral acyclovir rule 394');

update public.dose_rule set review_status = 'approved' where id in (391, 392, 393, 394);

select id, ingredient_key, form_filter, unit_strength_mg, fixed_mg_low, max_doses_per_day, review_status from public.dose_rule where id between 391 and 394 order by id;
