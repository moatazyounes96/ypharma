-- dose-0111: rule 384, the ketoprofen 75 mg immediate-release capsule (50-100 mg twice a day,
-- maximum 200 mg a day), written from two independent Egyptian leaflets.
--
-- Why: ketoprofen had rules at 25, 100, 150 and 200 mg and nothing at 75, which is the strength
-- most of the Egyptian market sells. Seven 75 mg packs are switched on and were printing nothing.
--
-- The two documents that carry this rule, both Egyptian and independent of each other:
--   Alcofan 50 mg hard gelatin capsules, Alexandria Co., EDA 21123, approved 5/8/2024, section 4.2:
--     "Adults: 50-100 mg twice daily. The dosage can be altered depending on the patient weight
--      and on the severity of symptoms."
--   Kupan 50 mg hard gelatin capsules, Chemipharm, EDA 21603, approved 14/2/2023, section 4.2:
--     "50 - 100mg twice daily depending on patient weight and on severity of symptoms.
--      The maximum daily dose is 200mg."
--
-- The Egyptian corpus disagrees on the daily ceiling, and that is recorded rather than hidden:
-- Ketofan 75 mg (EDA 26882) and Ketogesic 50 mg (EDA 21954) both give 75 mg three times daily up
-- to 300 mg a day. The owner's decision (main, 2026-12-08 12:33 EET) is that where two Egyptian
-- sets disagree on a maximum, the app teaches the lower one, so this rule carries 200 mg a day.
-- The Ketofan 75 mg leaflet declares "According to: DailyMed", so it is not used as the second
-- document for a label it was copied from.
--
-- Written and approved under the owner's standing delegation (WhatsApp
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, "اكتب واعتمد مباشرة",
-- 2026-12-08 08:35:48 EET).

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population,
  age_min_months, age_max_months, per, fixed_mg_low, fixed_mg_high, interval_hours,
  max_doses_per_day, max_single_mg, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved,
  review_status, reviewed_by, reviewed_at, rule_scope, required_ingredient_count, dose_basis,
  doses_per_day_min, doses_per_day_max, indication_key, indication_en, indication_ar,
  form_filter, rules_version, unit_strength_mg, dose_unit)
values (384, 'ketoprofen', 'Ketoprofen', 'oral', 'adult',
  216, null, 'per_dose', 50, 100, 12,
  2, 100, 200,
  '50 to 100 mg (one 75 mg capsule) twice a day; no more than 200 mg in 24 hours',
  'من ٥٠ إلى ١٠٠ مجم (كبسولة ٧٥ مجم واحدة) مرتين يوميًا؛ ولا يزيد المجموع عن ٢٠٠ مجم في ٢٤ ساعة',
  'Bound to the 75 mg immediate-release capsule by unit strength. The Egyptian leaflets disagree on the daily ceiling: Alcofan 50 mg (EDA 21123) and Kupan 50 mg (EDA 21603) give 50 to 100 mg twice daily, and Kupan states the maximum daily dose is 200 mg; Ketofan 75 mg (EDA 26882) and Ketogesic 50 mg (EDA 21954) give 75 mg three times daily up to 300 mg a day. The app teaches the lower ceiling, 200 mg a day, on the owner decision of 2026-12-08 12:33 EET. The Ketofan 75 mg leaflet declares that it follows DailyMed, so it is not used as a second document for those numbers.',
  'مرتبط بكبسولة ٧٥ مجم سريعة الإطلاق بحسب قوة الوحدة. النشرات المصرية تختلف على الحد اليومي: ألكوفان ٥٠ مجم (هيئة الدواء ٢١١٢٣) وكوبان ٥٠ مجم (هيئة الدواء ٢١٦٠٣) تعطي ٥٠ إلى ١٠٠ مجم مرتين يوميًا، وكوبان تنص على أن الحد الأقصى ٢٠٠ مجم يوميًا؛ أما كيتوفان ٧٥ مجم (هيئة الدواء ٢٦٨٨٢) وكيتوجيسيك ٥٠ مجم (هيئة الدواء ٢١٩٥٤) فتعطي ٧٥ مجم ثلاث مرات يوميًا حتى ٣٠٠ مجم. التطبيق يعلّم الحد الأقصى الأدنى (٢٠٠ مجم) بقرار المالك. نشرة كيتوفان ٧٥ مجم تذكر أنها وفق DailyMed، لذلك لا تُستخدم كمستند ثانٍ.',
  'Egyptian leaflets - Alcofan 50 mg (EDA 21123) and Kupan 50 mg (EDA 21603)',
  'Alcofan 50 mg hard gelatin capsules (Alexandria Co.); Kupan 50 mg hard gelatin capsules (Chemipharm)',
  '4.2 Posology and method of administration - adults',
  'Adults: 50-100 mg twice daily. The dosage can be altered depending on the patient weight and on the severity of symptoms. / 50 - 100mg twice daily depending on patient weight and on severity of symptoms. The maximum daily dose is 200mg.',
  '2026-12-08',
  'pending', 'Moataz Younes (WhatsApp 2026-12-08 08:35:48 EET)', '2026-12-08T10:39:00+00:00',
  'single', 1, 'per_dose', 2, 2,
  'pain_ir_75mg_capsule', 'Pain and inflammation, 75 mg immediate-release capsule', 'ألم والتهاب، كبسولة ٧٥ مجم سريعة الإطلاق',
  'oral_solid', 3, 75, 'mg');

insert into public.dose_rule_source (rule_id, publisher, product_title, setid, section, quote, dose_summary, agrees, recorded_by) values
 (384, 'Egyptian leaflet - Alcofan 50 mg hard gelatin capsules (catalogue row 1519)',
  'Alcofan 50 mg hard gelatin capsules, Alexandria Co. for Pharmaceuticals and Chemical Industries, EDA 21123, approved 5/8/2024', 'catalogue:1519',
  '4.2 Posology and method of administration - Adults',
  'Adults: 50-100 mg twice daily. The dosage can be altered depending on the patient weight and on the severity of symptoms.',
  '50 to 100 mg twice daily, which is 200 mg a day at the top of the range', true,
  'agent: ketoprofen 75 mg immediate-release rule 384'),
 (384, 'Egyptian leaflet - Kupan 50 mg hard gelatin capsules (catalogue row 1347)',
  'Kupan 50 mg hard gelatin capsules, Chemipharm Pharmaceutical Industries, EDA 21603, approved 14/2/2023', 'eda:21603',
  '4.2 Posology and method of administration',
  '50 - 100mg twice daily depending on patient weight and on severity of symptoms. The maximum daily dose is 200mg.',
  '50 to 100 mg twice daily, maximum 200 mg a day', true,
  'agent: ketoprofen 75 mg immediate-release rule 384');

update public.dose_rule set review_status = 'approved' where id = 384;

update public.dose_ingredient_approval
   set note = note || ' 2026-12-08 12:39 EET: rule 384 added, the 75 mg immediate-release capsule, 50 to 100 mg twice a day with a 200 mg a day ceiling, from Alcofan 50 mg (EDA 21123) and Kupan 50 mg (EDA 21603). Ketofan 75 mg (EDA 26882) and Ketogesic 50 mg (EDA 21954) teach 75 mg three times daily up to 300 mg a day; the lower Egyptian ceiling is the one taught, on main decision at 12:33 EET.'
 where ingredient_key = 'ketoprofen';

select id, review_status, unit_strength_mg, fixed_mg_low, fixed_mg_high, max_daily_mg, max_single_mg, doses_per_day_max, rules_version
  from public.dose_rule where id = 384;
select rule_id, count(*) sources, bool_and(agrees) all_agree from public.dose_rule_source where rule_id = 384 group by 1;
select ingredient_key, rules_version, length(note) note_len from public.dose_ingredient_approval where ingredient_key = 'ketoprofen';
