-- dose-0339-ibuprofen-600-tablets: ibuprofen 600 mg oral tablets, one rule at the strength the Egyptian 600 mg leaflets state
--
-- Quotes cut from the catalogue leaflet text by position and checked as contiguous substrings before the write.
-- Idempotent: inserted only where no live rule exists for the same key and unit strength.
begin;
insert into clinical.dose_rule (ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
  fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, max_doses_per_day, max_single_mg, max_daily_mg, dose_unit,
  unit_strength_mg, freq_en, freq_ar, note_en, note_ar, indication_key, indication_en, form_filter, rule_scope,
  required_ingredient_count, age_floor_assumed, weight_floor_kg, review_status)
select 'ibuprofen', 'Ibuprofen', 'oral', 'adult', 144, 'per_dose',
  600, 600, null, 2, 4, 600, 2400, 'mg',
  600, '600 mg (one tablet) two to three times a day, which is the leaflet''s 1,200 to 1,800 mg a day in divided doses; no more than 2,400 mg in 24 hours', '٦٠٠ مجم (قرص واحد) مرتين إلى ثلاث مرات يوميًا، وهي ١٢٠٠ إلى ١٨٠٠ مجم يوميًا مقسمة على جرعات كما تنص النشرة؛ وبحد أقصى ٢٤٠٠ مجم في ٢٤ ساعة', 'One tablet is the dose at this strength. The Egyptian 600 mg leaflets state the daily amount as 1,200 to 1,800 mg in divided doses, a maintenance range of 600 to 1,200 mg, and a ceiling of 2,400 mg in divided doses; one of them also caps a single adult dose at 800 mg. The leaflets print no interval for this strength, so none is set. The 400 mg rule is untouched: 200, 400 and 600 mg are three products with three different ceilings.', 'القرص الواحد هو الجرعة في هذا التركيز. نشرات ٦٠٠ مجم المصرية تذكر المقدار اليومي ١٢٠٠ إلى ١٨٠٠ مجم مقسمة على جرعات، ومدى صيانة ٦٠٠ إلى ١٢٠٠ مجم، وسقفًا ٢٤٠٠ مجم مقسمة، وإحداها تحدّ الجرعة الواحدة للبالغ عند ٨٠٠ مجم. النشرات لا تطبع فاصلًا زمنيًا لهذا التركيز، فلم يُوضع فاصل. قاعدة ٤٠٠ مجم لا تُمسّ: ٢٠٠ و٤٠٠ و٦٠٠ ثلاثة منتجات بثلاثة سقوف مختلفة.', 'pain', 'Pain', 'oral_solid', 'single_ingredient',
  1, false, 40, 'draft'
where not exists (select 1 from clinical.dose_rule r
                  where r.ingredient_key='ibuprofen' and r.unit_strength_mg = 600 and r.review_status <> 'rejected');
select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
              (select max(source_id) from clinical.dose_rule_source), true);
insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, agrees, recorded_by)
select r.rule_id, s.publisher, s.product_title, 'Dosage and administration', s.quote, true,
       'cut from the catalogue leaflet row '||s.row_no||' by position; checked as a contiguous substring'
from (values
  ('Egyptian leaflet - Alphafen 600 mg tablets (catalogue row 1966)','Alphafen','1966','A 600-1200 mg/day maintenance dose suits some patients.'),
  ('Egyptian leaflet - Flabu 600 mg tablets (catalogue row 3345)','Flabu','3345','Adults and children over 12 years of age: The recommended dosage of Flabu is 1200-1800 mg daily in divided doses.'),
  ('Egyptian leaflet - Flabu 600 mg tablets (catalogue row 3345)','Flabu','3345','Some patients can be maintained on 600-1200 mg daily.'),
  ('Egyptian leaflet - Brufen Cold 600 mg tablets (catalogue row 80744)','Brufen Cold','80744','For rheumatic conditions, the suggested first dose of ibuprofen is 1200-1800 mg a day, split into several daily doses.'),
  ('Egyptian leaflet - Brufen Cold 600 mg tablets (catalogue row 80744)','Brufen Cold','80744','The highest daily dose is 2400 mg.'),
  ('Egyptian leaflet - Profusol 600 mg tablets (catalogue row 4432)','Profusol','4432','A single dose for adults must not be higher than 800 mg of ibuprofen.'),
  ('Egyptian leaflet - Profusol 600 mg tablets (catalogue row 4432)','Profusol','4432','The advised amount is 1200-1800 mg a day, split into several doses.')
) as s(publisher, product_title, row_no, quote)
join clinical.dose_rule r on r.ingredient_key='ibuprofen' and r.unit_strength_mg = 600
where not exists (select 1 from clinical.dose_rule_source x where x.rule_id = r.rule_id);
update clinical.dose_rule r set review_status='approved',
  reviewed_by='Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the Egyptian 600 mg leaflets named in the sources',
  reviewed_at=now()
where r.ingredient_key='ibuprofen' and r.unit_strength_mg=600 and r.review_status='draft';
select r.rule_id, r.unit_strength_mg, r.review_status,
       (select count(*) from clinical.dose_rule_source s where s.rule_id=r.rule_id) sources
from clinical.dose_rule r where r.ingredient_key='ibuprofen' and r.unit_strength_mg=600;
commit;
