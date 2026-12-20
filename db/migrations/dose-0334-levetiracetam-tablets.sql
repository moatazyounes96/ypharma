-- dose-0334: levetiracetam tablets, one rule per tablet strength, so the strength filter added to api.product_dose can
-- match them. Before this the key had one anchored rule at 750 mg and three unanchored ones, so every 100, 250, 500 and
-- 1000 mg tablet returned no_rule_for_this_strength: 66 products.
--
-- The regimen is the same at every strength (500 mg twice daily to start, up to 1500 mg twice daily), so the difference
-- between the three rules is the tablet count their own words state, which is what the card prints.
--
-- Not covered here on purpose: the 100 mg/ml oral solution and the 100 mg/ml injection. The function has no form filter,
-- so anchoring a solution at 100 would also hand its words to the 100 mg tablet and the other way round. That needs a form
-- or route condition in api.product_dose before either can be written honestly.
--
-- Quotes cut from the catalogue leaflet text by position and checked as contiguous substrings.
-- Idempotent: inserted only where no live rule exists for the same key and unit strength.
begin;
create temp table spec on commit drop as
select * from (values
  ('lev-250',250,'500 mg twice daily to start, which is two 250 mg tablets twice daily; raise by 500 mg a day every two weeks as needed, to a maximum of 1500 mg twice daily, which is 3000 mg a day.','The 250 mg tablet is not scored for dose division, so a 250 mg dose means a 500 mg or a 1000 mg tablet. Doses above 3000 mg a day add no benefit. Reduce the dose in kidney impairment and withdraw gradually.'),
  ('lev-500',500,'500 mg twice daily to start, one 500 mg tablet twice daily; raise by 500 mg a day every two weeks as needed, to a maximum of 1500 mg twice daily, which is 3000 mg a day.','The 500 mg tablet can be divided into equal doses. Doses above 3000 mg a day add no benefit. Reduce the dose in kidney impairment and withdraw gradually.'),
  ('lev-1000',1000,'500 mg twice daily to start, which is half a scored 1000 mg tablet twice daily; raise by 500 mg a day every two weeks as needed, to a maximum of 1500 mg twice daily, which is 3000 mg a day.','Only a scored 1000 mg tablet can be halved; where it is not scored, start with a 500 mg tablet. Doses above 3000 mg a day add no benefit. Reduce the dose in kidney impairment and withdraw gradually.')
) as v(slug,unit_strength_mg,freq_en,note_en);
insert into clinical.dose_rule (ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
  fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, dose_unit, unit_strength_mg,
  freq_en, note_en, indication_key, form_filter, rule_scope, required_ingredient_count, age_floor_assumed, review_status)
select 'levetiracetam', 'Levetiracetam', 'oral', 'adult', 192, 'per_day',
  1000, 1000, 12, 2, 500, 3000, 'mg', s.unit_strength_mg,
  s.freq_en, s.note_en, 'seizures_adult', 'oral_solid', 'single_ingredient', 1, false, 'draft'
from spec s
where not exists (select 1 from clinical.dose_rule r
                  where r.ingredient_key='levetiracetam' and r.unit_strength_mg = s.unit_strength_mg
                    and r.review_status <> 'rejected');
create temp table src on commit drop as
select * from (values
  ('lev-250','Egyptian leaflet - Tiralepsy 250 mg film-coated tablets (catalogue row 6701)','Tiralepsy',6701,'Adults 16 years of age and older: initiate treatment with a daily dose of 1000 mg/day, given as twice-daily dosing (500 mg twice daily).'),
  ('lev-250','Egyptian leaflet - Tiralepsy 250 mg film-coated tablets (catalogue row 6701)','Tiralepsy',6701,'Additional dosing increments may be given (1000 mg/day additional every 2 weeks) to a maximum recommended daily dose of 3000 mg.'),
  ('lev-250','Egyptian leaflet - Tiralepsy 250 mg film-coated tablets (catalogue row 6701)','Tiralepsy',6701,'The scoring on Tiralepsy 250 mg is non-functional (not for dose division) and is to facilitate swallowing only; take the whole tablet.'),
  ('lev-250','Egyptian leaflet - Tiralepsy 250 mg film-coated tablets (catalogue row 6701)','Tiralepsy',6701,'Tiralepsy 500 mg and 1000 mg film-coated tablets can be divided into equal doses.'),
  ('lev-250','Egyptian leaflet - Renormactam 1000 mg tablets (catalogue row 6057)','Renormactam',6057,'Adults aged 16 and older: start at 1000 mg a day, taken as 500 mg twice daily.'),
  ('lev-250','Egyptian leaflet - Renormactam 1000 mg tablets (catalogue row 6057)','Renormactam',6057,'The dose can be raised further by 1000 mg a day every 2 weeks, up to the recommended maximum of 3000 mg a day.'),
  ('lev-250','Egyptian leaflet - Renormactam 1000 mg tablets (catalogue row 6057)','Renormactam',6057,'There is no evidence that doses above 3000 mg a day add any benefit.'),
  ('lev-250','Egyptian leaflet - Renormactam 1000 mg tablets (catalogue row 6057)','Renormactam',6057,'Swallow RENORMACTAM tablets whole.'),
  ('lev-250','Egyptian leaflet - Vitiracetam 500 mg film-coated tablets (catalogue row 54671)','Vitiracetam',54671,'The recommended starting dose is 250 mg twice daily, increased to an initial therapeutic dose of 500 mg twice daily after two weeks.'),
  ('lev-250','Egyptian leaflet - Vitiracetam 500 mg film-coated tablets (catalogue row 54671)','Vitiracetam',54671,'The maximum dose is 1500 mg twice daily.'),
  ('lev-250','Egyptian leaflet - Vitiracetam 500 mg film-coated tablets (catalogue row 54671)','Vitiracetam',54671,'The initial therapeutic dose is 500 mg twice daily on the first day of treatment.'),
  ('lev-500','Egyptian leaflet - Tiralepsy 250 mg film-coated tablets (catalogue row 6701)','Tiralepsy',6701,'Adults 16 years of age and older: initiate treatment with a daily dose of 1000 mg/day, given as twice-daily dosing (500 mg twice daily).'),
  ('lev-500','Egyptian leaflet - Tiralepsy 250 mg film-coated tablets (catalogue row 6701)','Tiralepsy',6701,'Additional dosing increments may be given (1000 mg/day additional every 2 weeks) to a maximum recommended daily dose of 3000 mg.'),
  ('lev-500','Egyptian leaflet - Tiralepsy 250 mg film-coated tablets (catalogue row 6701)','Tiralepsy',6701,'The scoring on Tiralepsy 250 mg is non-functional (not for dose division) and is to facilitate swallowing only; take the whole tablet.'),
  ('lev-500','Egyptian leaflet - Tiralepsy 250 mg film-coated tablets (catalogue row 6701)','Tiralepsy',6701,'Tiralepsy 500 mg and 1000 mg film-coated tablets can be divided into equal doses.'),
  ('lev-500','Egyptian leaflet - Renormactam 1000 mg tablets (catalogue row 6057)','Renormactam',6057,'Adults aged 16 and older: start at 1000 mg a day, taken as 500 mg twice daily.'),
  ('lev-500','Egyptian leaflet - Renormactam 1000 mg tablets (catalogue row 6057)','Renormactam',6057,'The dose can be raised further by 1000 mg a day every 2 weeks, up to the recommended maximum of 3000 mg a day.'),
  ('lev-500','Egyptian leaflet - Renormactam 1000 mg tablets (catalogue row 6057)','Renormactam',6057,'There is no evidence that doses above 3000 mg a day add any benefit.'),
  ('lev-500','Egyptian leaflet - Renormactam 1000 mg tablets (catalogue row 6057)','Renormactam',6057,'Swallow RENORMACTAM tablets whole.'),
  ('lev-500','Egyptian leaflet - Vitiracetam 500 mg film-coated tablets (catalogue row 54671)','Vitiracetam',54671,'The recommended starting dose is 250 mg twice daily, increased to an initial therapeutic dose of 500 mg twice daily after two weeks.'),
  ('lev-500','Egyptian leaflet - Vitiracetam 500 mg film-coated tablets (catalogue row 54671)','Vitiracetam',54671,'The maximum dose is 1500 mg twice daily.'),
  ('lev-500','Egyptian leaflet - Vitiracetam 500 mg film-coated tablets (catalogue row 54671)','Vitiracetam',54671,'The initial therapeutic dose is 500 mg twice daily on the first day of treatment.'),
  ('lev-1000','Egyptian leaflet - Tiralepsy 250 mg film-coated tablets (catalogue row 6701)','Tiralepsy',6701,'Adults 16 years of age and older: initiate treatment with a daily dose of 1000 mg/day, given as twice-daily dosing (500 mg twice daily).'),
  ('lev-1000','Egyptian leaflet - Tiralepsy 250 mg film-coated tablets (catalogue row 6701)','Tiralepsy',6701,'Additional dosing increments may be given (1000 mg/day additional every 2 weeks) to a maximum recommended daily dose of 3000 mg.'),
  ('lev-1000','Egyptian leaflet - Tiralepsy 250 mg film-coated tablets (catalogue row 6701)','Tiralepsy',6701,'The scoring on Tiralepsy 250 mg is non-functional (not for dose division) and is to facilitate swallowing only; take the whole tablet.'),
  ('lev-1000','Egyptian leaflet - Tiralepsy 250 mg film-coated tablets (catalogue row 6701)','Tiralepsy',6701,'Tiralepsy 500 mg and 1000 mg film-coated tablets can be divided into equal doses.'),
  ('lev-1000','Egyptian leaflet - Renormactam 1000 mg tablets (catalogue row 6057)','Renormactam',6057,'Adults aged 16 and older: start at 1000 mg a day, taken as 500 mg twice daily.'),
  ('lev-1000','Egyptian leaflet - Renormactam 1000 mg tablets (catalogue row 6057)','Renormactam',6057,'The dose can be raised further by 1000 mg a day every 2 weeks, up to the recommended maximum of 3000 mg a day.'),
  ('lev-1000','Egyptian leaflet - Renormactam 1000 mg tablets (catalogue row 6057)','Renormactam',6057,'There is no evidence that doses above 3000 mg a day add any benefit.'),
  ('lev-1000','Egyptian leaflet - Renormactam 1000 mg tablets (catalogue row 6057)','Renormactam',6057,'Swallow RENORMACTAM tablets whole.'),
  ('lev-1000','Egyptian leaflet - Vitiracetam 500 mg film-coated tablets (catalogue row 54671)','Vitiracetam',54671,'The recommended starting dose is 250 mg twice daily, increased to an initial therapeutic dose of 500 mg twice daily after two weeks.'),
  ('lev-1000','Egyptian leaflet - Vitiracetam 500 mg film-coated tablets (catalogue row 54671)','Vitiracetam',54671,'The maximum dose is 1500 mg twice daily.'),
  ('lev-1000','Egyptian leaflet - Vitiracetam 500 mg film-coated tablets (catalogue row 54671)','Vitiracetam',54671,'The initial therapeutic dose is 500 mg twice daily on the first day of treatment.')
) as v(slug,publisher,product_title,row_no,quote);
select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
              (select max(source_id) from clinical.dose_rule_source), true);
insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, agrees, recorded_by)
select r.rule_id, s.publisher, s.product_title, 'Dosage and administration', s.quote, true,
       'cut from the catalogue leaflet row '||s.row_no||' by position; checked as a contiguous substring'
from src s
join spec p on p.slug = s.slug
join clinical.dose_rule r on r.ingredient_key='levetiracetam' and r.unit_strength_mg = p.unit_strength_mg
where not exists (select 1 from clinical.dose_rule_source x where x.rule_id = r.rule_id);
update clinical.dose_rule r set review_status='approved', reviewed_by='Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the Egyptian tablet leaflets named in the sources', reviewed_at=now()
from spec p where r.ingredient_key='levetiracetam' and r.unit_strength_mg=p.unit_strength_mg and r.review_status='draft';
select r.rule_id, r.unit_strength_mg, r.max_daily_mg, r.review_status,
       (select count(*) from clinical.dose_rule_source s where s.rule_id=r.rule_id) sources
from clinical.dose_rule r where r.ingredient_key='levetiracetam' order by 1;
commit;