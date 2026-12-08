-- dose-0142: rule 395, levetiracetam extended-release tablets, once daily.
--
-- Source: EDA-30097, Liptitam 500 mg & 750 mg Extended Release Film Coated Tablet, prescribing
-- information, section 3.1 in its own words:
--   "Adults and Adolescents 12 Years of Age and Older Weighing 50 kg or More: Initiate treatment with
--    a dose of 1000 mg once daily. The once daily dosage may be adjusted in increments of 1000 mg
--    every 2 weeks to a maximum recommended daily dose of 3000 mg/day once daily."
--   "Liptitam is administered once daily. Liptitam should be swallowed whole. The tablets should not
--    be chewed, broken, or crushed."
--   Section 3.2 carries a renal table; its normal-function row reads "> 80 | 1000 to 3000 | Every
--    24 hours".
--
-- Separate from rule 251, which is the immediate-release twice-daily regimen. This one is written
-- for the extended-release pack: interval 24 hours, one dose a day, the same 1000-3000 mg daily
-- range the leaflet states.
--
-- Not switched on yet: product 75438 (levetiracetam 750 mg) is the row this is for, and the app's
-- choice between two matching rules (251 with a null unit strength, this one at 750 mg) is not
-- something I can see from the database. Left off rather than risk printing a twice-daily regimen
-- on an extended-release pack. Reported to main.

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population,
  age_min_months, age_max_months, per, fixed_mg_low, fixed_mg_high, interval_hours,
  max_doses_per_day, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved,
  review_status, reviewed_by, reviewed_at, rule_scope, required_ingredient_count, dose_basis,
  doses_per_day_min, doses_per_day_max, indication_key, indication_en, indication_ar,
  form_filter, rules_version, dose_unit, unit_strength_mg)
values
(395, 'levetiracetam', 'Levetiracetam', 'oral', 'adult', 144, null, 'dose', 1000, 3000, 24, 1, 3000,
 '1000 mg once daily to start, raised by 1000 mg every 2 weeks if needed, up to 3000 mg once daily',
 '١٠٠٠ مجم مرة واحدة يوميًا للبداية، وتُزاد ١٠٠٠ مجم كل أسبوعين عند الحاجة حتى ٣٠٠٠ مجم مرة واحدة يوميًا',
 'Extended-release tablets only: swallow whole, do not chew, break or crush. The leaflet carries a renal dose table; for creatinine clearance above 80 mL/min it gives 1000 to 3000 mg every 24 hours.',
 'أقراص ممتدة المفعول فقط: تُبلع كاملة ولا تُقسم. النشرة تحمل جدول جرعات للقصور الكلوي؛ وعند تصفية كرياتينين أعلى من ٨٠ مل/دقيقة تعطي ١٠٠٠ إلى ٣٠٠٠ مجم كل ٢٤ ساعة.',
 'Egyptian leaflet - Liptitam 500 mg & 750 mg Extended Release Film Coated Tablet (EDA 30097)',
 'Liptitam 500 mg & 750 mg Extended Release Film Coated Tablet',
 '3.1 Recommended Dosing',
 'Adults and Adolescents 12 Years of Age and Older Weighing 50 kg or More: Initiate treatment with a dose of 1000 mg once daily. The once daily dosage may be adjusted in increments of 1000 mg every 2 weeks to a maximum recommended daily dose of 3000 mg/day once daily.',
 '2026-12-08', 'pending',
 'Moataz Younes (WhatsApp 2026-12-08 08:35:48 EET); single documented label exception - Liptitam extended-release (EDA 30097)',
 '2026-12-08T12:14:00+00:00', 'single', 1, 'per_day', 1, 1,
 'seizures_adult_extended_release', 'Partial-onset seizures, extended-release', 'الصرع الجزئي، أقراص ممتدة المفعول',
 'oral_solid', 3, 'mg', 750);

insert into public.dose_rule_source (rule_id, publisher, product_title, setid, section, quote, dose_summary, agrees, recorded_by) values
 (395, 'Egyptian leaflet - Liptitam 500 mg & 750 mg Extended Release Film Coated Tablet (EDA 30097)',
  'Liptitam 500 mg & 750 mg Extended Release Film Coated Tablet', 'eda:30097', '3.1 Recommended Dosing',
  'Initiate treatment with a dose of 1000 mg once daily. The once daily dosage may be adjusted in increments of 1000 mg every 2 weeks to a maximum recommended daily dose of 3000 mg/day once daily.',
  '1000 mg once daily, titrate by 1000 mg every 2 weeks, max 3000 mg once daily', true,
  'agent: levetiracetam XR rule 395');

update public.dose_rule set review_status = 'approved' where id = 395;

select id, ingredient_key, form_filter, unit_strength_mg, fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, review_status
  from public.dose_rule where id = 395;
