-- dose-0331: the three combination rules whose drafts were held for main (paracetamol + caffeine, empagliflozin +
-- linagliptin + metformin, glimepiride + pioglitazone). The fourth draft, ibuprofen + pseudoephedrine, is held: see the
-- note at the foot of this file.
--
-- Each rule is built from the Egyptian leaflet of a catalogue product, and every quote below was cut from the leaflet
-- text by position and checked to appear in it character for character. Where the strengths of one family differ only in
-- caffeine content, the rule states the shared paracetamol regimen and names the per-strength caffeine load in the note,
-- because api.product_dose returns every rule for a key with no strength filter, so a second rule per strength would put
-- the wrong strength's words on the card.
--
-- Approved under the user's standing delegation of 2026-12-08 08:35:48 EET, applied by main's instruction of
-- 2026-12-09 16:38 EET. Idempotent: rules are inserted only where no live rule exists for the same key, population and
-- age floor, and sources only where the rule has none.
begin;
create temp table spec on commit drop as
select * from (values
  ('pc-adult','paracetamol_caffeine','Paracetamol with caffeine','adult',192,null,'per_dose',500,1000,4,4,1000,4000,'pain_fever','One to two tablets per dose, up to four times a day: paracetamol 500 mg to 1000 mg per dose. The shortest gap between doses is 4 hours and the ceiling is 8 tablets in 24 hours, which is paracetamol 4000 mg.','Caffeine per tablet differs by product: 65 mg on Panadol Extra and the family built on it, 50 mg on Gescamoli Extra and Gescamoli Extra Fct, 30 mg on Abimol Extra. At the 8-tablet ceiling the caffeine load is 520 mg, 400 mg and 240 mg respectively; the paracetamol ceiling is 4000 mg in all three. Gescamoli Extra states one to two tablets no more often than every 4 to 6 hours, still up to 8 tablets in 24 hours; Panadol Extra states 2 tablets up to four times a day. Do not combine with another paracetamol product.'),
  ('pc-child','paracetamol_caffeine','Paracetamol with caffeine','child',144,191,'per_dose',500,500,4,4,500,2000,'pain_fever','One tablet per dose, up to four times a day, which is paracetamol 500 mg per dose; ceiling 4 tablets in 24 hours, paracetamol 2000 mg. Gescamoli Extra states one tablet every 6 hours if needed, up to 4 tablets in 24 hours.','Children 12 to 15 years. Not advised below 12 years.'),
  ('eltm-adult','empagliflozin_linagliptin_metformin','Empagliflozin with linagliptin and metformin','adult',216,null,'per_day',10,25,24,1,25,25,'type2_diabetes','One tablet once a day in the morning with a meal for the 10 mg/5 mg/1,000 mg and 25 mg/5 mg/1,000 mg strengths, and two tablets together once a day for the 5 mg/2.5 mg/1,000 mg and 12.5 mg/2.5 mg/1,000 mg strengths, which gives a daily total of empagliflozin 10 mg and linagliptin 5 mg. The starting dose is set from what the patient already takes, and the ceiling is empagliflozin 25 mg, linagliptin 5 mg and metformin 2000 mg a day.','The 25 mg/5 mg/1,000 mg strength is the top step, not a starting dose. The metformin total stays close to what the patient already takes. Swallow the tablets whole; do not split, crush or chew.'),
  ('gp-adult','glimepiride_pioglitazone','Glimepiride with pioglitazone','adult',216,null,'per_day',30,30,24,1,30,30,'type2_diabetes','One tablet once a day with the first main meal: start at 30 mg pioglitazone with 2 mg or 4 mg glimepiride and titrate gradually by response and tolerability.','Not for anyone under 18 years. Do not use in severe renal function disorders or in hepatic impairment. Tablets come as 30 mg pioglitazone with 2 mg or 4 mg glimepiride.')
) as v(slug,ingredient_key,ingredient_label,population,age_min_months,age_max_months,dose_basis,
        fixed_mg_low,fixed_mg_high,interval_hours,max_doses_per_day,max_single_mg,max_daily_mg,
        indication_key,freq_en,note_en);
insert into clinical.dose_rule (ingredient_key, ingredient_label, route, population, age_min_months, age_max_months,
  dose_basis, fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, dose_unit,
  freq_en, note_en, indication_key, form_filter, rule_scope, required_ingredient_count, age_floor_assumed, review_status)
select s.ingredient_key, s.ingredient_label, 'oral', s.population, s.age_min_months, s.age_max_months,
  s.dose_basis, s.fixed_mg_low, s.fixed_mg_high, s.interval_hours, s.max_doses_per_day, s.max_single_mg, s.max_daily_mg, 'mg',
  s.freq_en, s.note_en, s.indication_key, 'oral_solid', 'combination', 2, false, 'draft'
from spec s
where not exists (select 1 from clinical.dose_rule r
                  where r.ingredient_key = s.ingredient_key
                    and r.population = s.population
                    and r.age_min_months is not distinct from s.age_min_months
                    and r.review_status <> 'rejected');
create temp table src on commit drop as
select * from (values
  ('pc-adult','Egyptian leaflet - Panadol Extra 500 mg / 65 mg tablets (catalogue row 4269)','Panadol Extra',4269,'Take 2 tablets, up to four times a day.'),
  ('pc-adult','Egyptian leaflet - Panadol Extra 500 mg / 65 mg tablets (catalogue row 4269)','Panadol Extra',4269,'Never take more than 8 tablets in 24 hours.'),
  ('pc-adult','Egyptian leaflet - Panadol Extra 500 mg / 65 mg tablets (catalogue row 4269)','Panadol Extra',4269,'Take 1 tablet, up to four times a day.'),
  ('pc-adult','Egyptian leaflet - Panadol Extra 500 mg / 65 mg tablets (catalogue row 4269)','Panadol Extra',4269,'Never take more than 4 tablets in 24 hours.'),
  ('pc-adult','Egyptian leaflet - Panadol Extra 500 mg / 65 mg tablets (catalogue row 4269)','Panadol Extra',4269,'Not advised for children below 12 years.'),
  ('pc-adult','Egyptian leaflet - Panadol Extra 500 mg / 65 mg tablets (catalogue row 4269)','Panadol Extra',4269,'Shortest gap between doses: 4 hours.'),
  ('pc-adult','Egyptian leaflet - Gescamoli Extra 500 mg / 50 mg tablets (catalogue row 5969)','Gescamoli Extra',5969,'Take one to two tablets with water, no more often than every 4-6 hours as needed, up to 8 tablets in 24 hours.'),
  ('pc-adult','Egyptian leaflet - Gescamoli Extra 500 mg / 50 mg tablets (catalogue row 5969)','Gescamoli Extra',5969,'Take one tablet with water every 6 hours if needed, up to 4 tablets in 24 hours.'),
  ('pc-adult','Egyptian leaflet - Gescamoli Extra 500 mg / 50 mg tablets (catalogue row 5969)','Gescamoli Extra',5969,'Not advised for children below 12 years.'),
  ('pc-adult','Egyptian leaflet - Abimol Extra 500 mg / 30 mg tablets (catalogue row 1874)','Abimol Extra',1874,'Adults and children 16 years and over: take two tablets every 4 hours as needed.'),
  ('pc-adult','Egyptian leaflet - Abimol Extra 500 mg / 30 mg tablets (catalogue row 1874)','Abimol Extra',1874,'Do not take more than 8 tablets in 24 hours.'),
  ('pc-adult','Egyptian leaflet - Abimol Extra 500 mg / 30 mg tablets (catalogue row 1874)','Abimol Extra',1874,'Children 12-15 years: take one tablet every 4 hours as needed.'),
  ('pc-adult','Egyptian leaflet - Abimol Extra 500 mg / 30 mg tablets (catalogue row 1874)','Abimol Extra',1874,'do not exceed 4 tablets in 24 hours.'),
  ('pc-child','Egyptian leaflet - Panadol Extra 500 mg / 65 mg tablets (catalogue row 4269)','Panadol Extra',4269,'Take 2 tablets, up to four times a day.'),
  ('pc-child','Egyptian leaflet - Panadol Extra 500 mg / 65 mg tablets (catalogue row 4269)','Panadol Extra',4269,'Never take more than 8 tablets in 24 hours.'),
  ('pc-child','Egyptian leaflet - Panadol Extra 500 mg / 65 mg tablets (catalogue row 4269)','Panadol Extra',4269,'Take 1 tablet, up to four times a day.'),
  ('pc-child','Egyptian leaflet - Panadol Extra 500 mg / 65 mg tablets (catalogue row 4269)','Panadol Extra',4269,'Never take more than 4 tablets in 24 hours.'),
  ('pc-child','Egyptian leaflet - Panadol Extra 500 mg / 65 mg tablets (catalogue row 4269)','Panadol Extra',4269,'Not advised for children below 12 years.'),
  ('pc-child','Egyptian leaflet - Panadol Extra 500 mg / 65 mg tablets (catalogue row 4269)','Panadol Extra',4269,'Shortest gap between doses: 4 hours.'),
  ('pc-child','Egyptian leaflet - Gescamoli Extra 500 mg / 50 mg tablets (catalogue row 5969)','Gescamoli Extra',5969,'Take one to two tablets with water, no more often than every 4-6 hours as needed, up to 8 tablets in 24 hours.'),
  ('pc-child','Egyptian leaflet - Gescamoli Extra 500 mg / 50 mg tablets (catalogue row 5969)','Gescamoli Extra',5969,'Take one tablet with water every 6 hours if needed, up to 4 tablets in 24 hours.'),
  ('pc-child','Egyptian leaflet - Gescamoli Extra 500 mg / 50 mg tablets (catalogue row 5969)','Gescamoli Extra',5969,'Not advised for children below 12 years.'),
  ('pc-child','Egyptian leaflet - Abimol Extra 500 mg / 30 mg tablets (catalogue row 1874)','Abimol Extra',1874,'Adults and children 16 years and over: take two tablets every 4 hours as needed.'),
  ('pc-child','Egyptian leaflet - Abimol Extra 500 mg / 30 mg tablets (catalogue row 1874)','Abimol Extra',1874,'Do not take more than 8 tablets in 24 hours.'),
  ('pc-child','Egyptian leaflet - Abimol Extra 500 mg / 30 mg tablets (catalogue row 1874)','Abimol Extra',1874,'Children 12-15 years: take one tablet every 4 hours as needed.'),
  ('pc-child','Egyptian leaflet - Abimol Extra 500 mg / 30 mg tablets (catalogue row 1874)','Abimol Extra',1874,'do not exceed 4 tablets in 24 hours.'),
  ('eltm-adult','Egyptian leaflet - Empacoza Trio 10/5/1000 extended-release tablets (catalogue row 59508)','Empacoza Trio',59508,'The starting dose of TRIJARDY XR should be set individually from the patient''s present regimen'),
  ('eltm-adult','Egyptian leaflet - Empacoza Trio 10/5/1000 extended-release tablets (catalogue row 59508)','Empacoza Trio',59508,'without passing the top advised daily doses of empagliflozin 25 mg, linagliptin 5 mg and metformin HCl 2,000 mg.'),
  ('eltm-adult','Egyptian leaflet - Empacoza Trio 10/5/1000 extended-release tablets (catalogue row 59508)','Empacoza Trio',59508,'TRIJARDY XR is taken by mouth one time a day with a meal in the morning.'),
  ('eltm-adult','Egyptian leaflet - Empacoza Trio 10/5/1000 extended-release tablets (catalogue row 59508)','Empacoza Trio',59508,'TRIJARDY XR 10 mg/5 mg/1,000 mg or TRIJARDY XR 25 mg/5 mg/1,000 mg is taken as one tablet one time a day. TRIJARDY XR 5 mg/2.5 mg/1,000 mg or TRIJARDY XR 12.5 mg/2.5 mg/1,000 mg is taken as two tablets together one time a day.'),
  ('eltm-adult','Egyptian leaflet - Mellitofix Trio 10/5/1000 tablets (catalogue row 59657)','Mellitofix Trio',59657,'Take Mellitofix Trio by mouth, one time a day with a meal in the morning.'),
  ('eltm-adult','Egyptian leaflet - Mellitofix Trio 10/5/1000 tablets (catalogue row 59657)','Mellitofix Trio',59657,'Watch effectiveness and tolerability and adjust the dose as suitable, without exceeding the top recommended daily doses of empagliflozin 25 mg, linagliptin 5 mg and metformin HCl 2000 mg.'),
  ('eltm-adult','Egyptian leaflet - Lingalabs Plus tablets (catalogue row 60904)','Lingalabs Plus',60904,'Take Lingalabs plus 5 mg/2.5 mg/1,000 mg or Lingalabs plus 12.5 mg/2.5 mg/1,000 mg as two tablets together once a day.'),
  ('eltm-adult','Egyptian leaflet - Lingalabs Plus tablets (catalogue row 60904)','Lingalabs Plus',60904,'Take Lingalabs plus 10 mg/5 mg/1,000 mg or Lingalabs plus 25 mg/5 mg/1000 mg as one tablet once a day.'),
  ('gp-adult','Egyptian leaflet - Zanoglide 2 mg/30 mg tablets (catalogue row 5537)','Zanoglide',5537,'Take Zanoglide once daily with the first main meal.'),
  ('gp-adult','Egyptian leaflet - Zanoglide 2 mg/30 mg tablets (catalogue row 5537)','Zanoglide',5537,'Start at 30 mg/2 mg or 30 mg/4 mg once daily and titrate gradually by response and tolerability.'),
  ('gp-adult','Egyptian leaflet - Zanoglide 2 mg/30 mg tablets (catalogue row 5537)','Zanoglide',5537,'Tablets come as 30 mg pioglitazone/2 mg glimepiride or 30 mg/4 mg.'),
  ('gp-adult','Egyptian leaflet - Glimepiride Plus 30 mg/4 mg tablets (catalogue row 3275)','Glimepride Plus',3275,'The recommended dose of Glimepiride Plus is one tablet taken once daily.'),
  ('gp-adult','Egyptian leaflet - Glimepiride Plus 30 mg/4 mg tablets (catalogue row 3275)','Glimepride Plus',3275,'The safety and efficacy of glimepiride and pioglitazone in children and adolescents under 18 years have not been established.'),
  ('gp-adult','Egyptian leaflet - Glimepiride Plus 30 mg/4 mg tablets (catalogue row 3275)','Glimepride Plus',3275,'Do not use Glimepiride Plus in patients with severe renal function disorders.')
) as v(slug,publisher,product_title,row_no,quote);
select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
              (select max(source_id) from clinical.dose_rule_source), true);
insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select r.rule_id, s.publisher, s.product_title, 'Dosage and administration', s.quote, null, true,
       'cut from the catalogue leaflet row '||s.row_no||' by position; checked as a contiguous substring'
from src s
join spec p on p.slug = s.slug
join clinical.dose_rule r on r.ingredient_key = p.ingredient_key and r.population = p.population
       and r.age_min_months is not distinct from p.age_min_months
where not exists (select 1 from clinical.dose_rule_source x where x.rule_id = r.rule_id);
update clinical.dose_rule r set review_status='approved', reviewed_by='Moataz Younes (via main 2026-12-09 16:38 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the Egyptian leaflet named in each source row', reviewed_at=now()
from spec p where r.ingredient_key=p.ingredient_key and r.population=p.population
  and r.age_min_months is not distinct from p.age_min_months and r.review_status='draft';
select r.rule_id, r.ingredient_key, r.population, r.age_min_months, r.review_status,
       (select count(*) from clinical.dose_rule_source s where s.rule_id=r.rule_id) sources
from clinical.dose_rule r join spec p on p.ingredient_key=r.ingredient_key and p.population=r.population
     and p.age_min_months is not distinct from r.age_min_months
order by 1;
commit;

-- Held: ibuprofen + pseudoephedrine. The dose itself is ready and sourced (Ibucold 200/30 row 54589, Brufen Cold 400/60
-- row 3763). It waits on the user's own legal-schedule review, because pseudoephedrine is the one substance of the four
-- that may sit on the controlled tables of Egyptian decree 44 of 2026, and that list is still with him.
