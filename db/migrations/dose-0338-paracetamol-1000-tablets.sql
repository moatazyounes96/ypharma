-- dose-0338: paracetamol 1,000 mg oral tablets, one rule at the strength the leaflet states.
--
-- 23 paracetamol products at 1,000 mg were returning no_rule_for_this_strength. The existing anchored rule is the 500 mg
-- tablet rule (rule 184), whose leaflet prints one or two 500 mg tablets; that text does not state a 1,000 mg tablet dose,
-- so stretching it would invent one. Three Egyptian leaflets for 1,000 mg tablets do state it: one tablet every 6 to 8
-- hours, ceiling 4 tablets (4,000 mg) in 24 hours, and one of them prints 1 tablet 2 to 4 times a day.
--
-- Left out on purpose: Awadist Joint 665 mg (catalogue row 78496), whose leaflet states one tablet every 6 to 8 hours for a
-- 665 mg modified-release tablet. Different strength and different release, so it needs its own rule.
--
-- Quotes cut from the catalogue leaflet text by position and checked as contiguous substrings.
-- Idempotent: inserted only where no live rule exists for the same key and unit strength.
begin;
insert into clinical.dose_rule (ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
  fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, max_doses_per_day, max_single_mg, max_daily_mg, dose_unit,
  unit_strength_mg, freq_en, freq_ar, note_en, note_ar, indication_key, indication_en, form_filter, rule_scope,
  required_ingredient_count, age_floor_assumed, weight_floor_kg, review_status)
select 'paracetamol', 'Paracetamol', 'oral', 'adult', 144, 'per_dose',
  1000, 1000, 6, 1, 4, 1000, 4000, 'mg',
  1000, '1,000 mg (one tablet) every 6 to 8 hours when needed, no more than 4 tablets and no more than 4,000 mg in 24 hours', '١٠٠٠ مجم (قرص واحد) كل ٦ إلى ٨ ساعات عند الحاجة، بحد أقصى ٤ أقراص و٤٠٠٠ مجم في ٢٤ ساعة', 'One tablet is the dose at this strength, so the card prints a single tablet rather than a tablet count. The 500 mg tablet rule stays for 500 mg tablets; this rule is written from leaflets for 1,000 mg tablets and does not stretch the 500 mg text. The leaflets for this strength set the ceiling at 4 tablets (4,000 mg) in 24 hours, and both also lower the dose in kidney impairment and cap liver impairment at 2 g in 24 hours.', 'القرص الواحد هو الجرعة في هذا التركيز، فالبطاقة تطبع قرصًا واحدًا لا عددًا من الأقراص. قاعدة ٥٠٠ مجم تبقى لأقراص ٥٠٠ مجم؛ هذه القاعدة مكتوبة من نشرات أقراص ١٠٠٠ مجم ولا تمدّ نص ٥٠٠ مجم. النشرات لهذا التركيز تضع السقف عند ٤ أقراص (٤٠٠٠ مجم) في ٢٤ ساعة، وكلتاهما تخفض الجرعة في القصور الكلوي وتحدّ القصور الكبدي عند ٢ جم في ٢٤ ساعة.', 'pain_fever', 'Pain or fever', 'oral_solid', 'single_ingredient',
  1, false, 40, 'draft'
where not exists (select 1 from clinical.dose_rule r
                  where r.ingredient_key='paracetamol' and r.unit_strength_mg = 1000 and r.review_status <> 'rejected');
select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
              (select max(source_id) from clinical.dose_rule_source), true);
insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, agrees, recorded_by)
select r.rule_id, s.publisher, s.product_title, 'Dosage and administration', s.quote, true,
       'cut from the catalogue leaflet row '||s.row_no||' by position; checked as a contiguous substring'
from (values
  ('Egyptian leaflet - Awadist 1000 mg (catalogue row 58026)','Awadist','58026','Adults: swallow one tablet every 6 to 8 hours as required.'),
  ('Egyptian leaflet - Awadist 1000 mg (catalogue row 58026)','Awadist','58026','Do not go above 4 tablets (equal to 4000 mg paracetamol) in 24 hours.'),
  ('Egyptian leaflet - Awadist Migraine 1000 mg (catalogue row 83291)','Awadist Migraine','83291','Do not go above 4 tablets (equal to 4000 mg paracetamol) in 24 hours.'),
  ('Egyptian leaflet - Arkadolow 1000 mg (catalogue row 60745)','Arkadolow','60745','The usual dose of Arkadolow 1000 mg is 1 tablet 2 to 4 times a day.'),
  ('Egyptian leaflet - Arkadolow 1000 mg (catalogue row 60745)','Arkadolow','60745','Doses can be repeated every 6 to 8 hours.'),
  ('Egyptian leaflet - Arkadolow 1000 mg (catalogue row 60745)','Arkadolow','60745','The maximum daily dose of paracetamol must not be more than 4 g a day.'),
  ('Egyptian leaflet - Awadist Migraine 1000 mg (catalogue row 83291)','Awadist Migraine','83291','Adults: swallow one tablet every 6 to 8 hours as required.')
) as s(publisher, product_title, row_no, quote)
join clinical.dose_rule r on r.ingredient_key='paracetamol' and r.unit_strength_mg = 1000
where not exists (select 1 from clinical.dose_rule_source x where x.rule_id = r.rule_id);
update clinical.dose_rule r set review_status='approved',
  reviewed_by='Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the Egyptian 1,000 mg tablet leaflets named in the sources',
  reviewed_at=now()
where r.ingredient_key='paracetamol' and r.unit_strength_mg=1000 and r.review_status='draft';
select r.rule_id, r.unit_strength_mg, r.review_status,
       (select count(*) from clinical.dose_rule_source s where s.rule_id=r.rule_id) sources
from clinical.dose_rule r where r.ingredient_key='paracetamol' and r.unit_strength_mg=1000;
commit;
