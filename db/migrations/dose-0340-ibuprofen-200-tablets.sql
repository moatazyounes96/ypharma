-- dose-0340-ibuprofen-200-tablets: ibuprofen 200 mg oral tablets, one rule at the strength the Egyptian 200 mg leaflets state
--
-- Quotes cut from the catalogue leaflet text by position and checked as contiguous substrings before the write.
-- Idempotent: inserted only where no live rule exists for the same key and unit strength.
begin;
insert into clinical.dose_rule (ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
  fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, max_doses_per_day, max_single_mg, max_daily_mg, dose_unit,
  unit_strength_mg, freq_en, freq_ar, note_en, note_ar, indication_key, indication_en, form_filter, rule_scope,
  required_ingredient_count, age_floor_assumed, weight_floor_kg, review_status)
select 'ibuprofen', 'Ibuprofen', 'oral', 'adult', 144, 'per_dose',
  200, 400, 4, 3, 6, 400, 1200, 'mg',
  200, '200 mg to 400 mg (one to two tablets) three to four times a day when needed, at least four hours between doses, no more than 1,200 mg (six tablets) in 24 hours', '٢٠٠ إلى ٤٠٠ مجم (قرص إلى قرصين) ثلاث إلى أربع مرات يوميًا عند الحاجة، بفاصل أربع ساعات على الأقل بين الجرعات، وبحد أقصى ١٢٠٠ مجم (ستة أقراص) في ٢٤ ساعة', 'The Egyptian 200 mg leaflets print 200 to 400 mg (one to two tablets) up to three or four times a day, at least four hours between doses, and a ceiling of 1,200 mg (six tablets) in 24 hours; one prints 2,400 mg only under medical supervision, which is noted and not used. The 400 mg rule stays as it is.', 'نشرات ٢٠٠ مجم المصرية تطبع ٢٠٠ إلى ٤٠٠ مجم (قرص إلى قرصين) حتى ثلاث أو أربع مرات يوميًا، بفاصل أربع ساعات على الأقل، وسقفًا ١٢٠٠ مجم (ستة أقراص) في ٢٤ ساعة؛ وإحداها تذكر ٢٤٠٠ مجم تحت إشراف طبي فقط، وهو مذكور ولا يُستخدم. قاعدة ٤٠٠ مجم تبقى كما هي.', 'pain', 'Pain', 'oral_solid', 'single_ingredient',
  1, false, 40, 'draft'
where not exists (select 1 from clinical.dose_rule r
                  where r.ingredient_key='ibuprofen' and r.unit_strength_mg = 200 and r.review_status <> 'rejected');
select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
              (select max(source_id) from clinical.dose_rule_source), true);
insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, agrees, recorded_by)
select r.rule_id, s.publisher, s.product_title, 'Dosage and administration', s.quote, true,
       'cut from the catalogue leaflet row '||s.row_no||' by position; checked as a contiguous substring'
from (values
  ('Egyptian leaflet - Ibuprofen 200 mg tablets (catalogue row 56372)','Ibuprofen','56372','200mg-400mg (1-2 tablets) with water, up to 3 times a day when needed.'),
  ('Egyptian leaflet - Ibuprofen 200 mg tablets (catalogue row 56372)','Ibuprofen','56372','Wait at least four hours between doses and take no more than 1200mg (6 tablets) in any 24-hour period.'),
  ('Egyptian leaflet - Ibuprofen - Eva Pharma 200 mg tablets (catalogue row 60205)','Ibuprofen - Eva Pharma','60205','Adults, elderly patients and children over 12 years: 200-400mg with water, up to three times a day as needed.'),
  ('Egyptian leaflet - Profinal 200 mg tablets (catalogue row 71755)','Profinal','71755','The recommended dose is 200 to 400 mg three to four times daily.'),
  ('Egyptian leaflet - Profinal 200 mg tablets (catalogue row 71755)','Profinal','71755','The maximum daily dose is 1200 mg for over-the-counter use and 2400 mg under medical supervision.')
) as s(publisher, product_title, row_no, quote)
join clinical.dose_rule r on r.ingredient_key='ibuprofen' and r.unit_strength_mg = 200
where not exists (select 1 from clinical.dose_rule_source x where x.rule_id = r.rule_id);
update clinical.dose_rule r set review_status='approved',
  reviewed_by='Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the Egyptian 200 mg leaflets named in the sources',
  reviewed_at=now()
where r.ingredient_key='ibuprofen' and r.unit_strength_mg=200 and r.review_status='draft';
select r.rule_id, r.unit_strength_mg, r.review_status,
       (select count(*) from clinical.dose_rule_source s where s.rule_id=r.rule_id) sources
from clinical.dose_rule r where r.ingredient_key='ibuprofen' and r.unit_strength_mg=200;
commit;
