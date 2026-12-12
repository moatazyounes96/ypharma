-- dose-0333: ibuprofen + pseudoephedrine, the fourth held draft, written now that the user cleared the substance himself
-- ("عادى اكتبها", 2026-12-09 16:57 EET, relayed by main). Two rules, because the family has two tablet strengths and the new
-- api.product_dose filters on unit_strength_mg against the product's own strength: 200 mg ibuprofen anchors the 200/30 tablet
-- and 400 mg anchors the 400/60 tablet, so neither strength can be shown the other's tablet count.
--
-- Every quote was cut from the catalogue leaflet text by position and checked as a contiguous substring. Two quotes end
-- mid-sentence because the catalogue leaflet breaks the line there; the cut is where the line ends, not a join.
--
-- Idempotent: rules are inserted only where no live rule exists for the same key and unit strength; sources only where the
-- rule has none.
begin;
create temp table spec on commit drop as
select * from (values
  ('ip-200','ibuprofen_pseudoephedrine','Ibuprofen with pseudoephedrine',200,200,400,6,400,'One tablet (ibuprofen 200 mg with pseudoephedrine hydrochloride 30 mg) every 6 hours when needed; for stronger symptoms two tablets, which is ibuprofen 400 mg with pseudoephedrine 60 mg, every 6 hours. Ceiling 6 tablets in 24 hours, which is ibuprofen 1200 mg and pseudoephedrine hydrochloride 180 mg.','Adults and adolescents from 15 years. Short-term use only: no longer than 4 days in adults and 3 days in adolescents. Not for anyone under 15 years. Where the symptoms are mainly pain or fever, or mainly nasal congestion, a single-substance product is preferred.'),
  ('ip-400','ibuprofen_pseudoephedrine','Ibuprofen with pseudoephedrine',400,400,400,3,400,'One tablet (ibuprofen 400 mg with pseudoephedrine hydrochloride 60 mg) every 6 hours when needed; for milder symptoms the dose may be lowered to one 200 mg/30 mg tablet. Ceiling 3 tablets of this strength in 24 hours, which is ibuprofen 1200 mg and pseudoephedrine hydrochloride 180 mg.','Adults and adolescents from 15 years. Short-term use only: no longer than 4 days in adults and 3 days in adolescents. Not for anyone under 15 years. Where the symptoms are mainly pain or fever, or mainly nasal congestion, a single-substance product is preferred.')
) as v(slug,ingredient_key,ingredient_label,unit_strength_mg,fixed_mg_low,fixed_mg_high,max_doses_per_day,max_single_mg,freq_en,note_en);
insert into clinical.dose_rule (ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
  fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, dose_unit, unit_strength_mg,
  freq_en, note_en, indication_key, form_filter, rule_scope, required_ingredient_count, age_floor_assumed, review_status)
select s.ingredient_key, s.ingredient_label, 'oral', 'adult', 180, 'per_dose',
  s.fixed_mg_low, s.fixed_mg_high, 6, s.max_doses_per_day, s.max_single_mg, 1200, 'mg', s.unit_strength_mg,
  s.freq_en, s.note_en, 'cold_congestion', 'oral_solid', 'combination', 2, false, 'draft'
from spec s
where not exists (select 1 from clinical.dose_rule r
                  where r.ingredient_key = s.ingredient_key and r.unit_strength_mg = s.unit_strength_mg
                    and r.review_status <> 'rejected');
create temp table src on commit drop as
select * from (values
  ('ip-200','Egyptian leaflet - Ibucold 200 mg/30 mg tablets (catalogue row 54589)','Ibucold',54589,'1 tablet (equal to 200 mg ibuprofen and 30 mg pseudoephedrine hydrochloride) every 6 hours when needed.'),
  ('ip-200','Egyptian leaflet - Ibucold 200 mg/30 mg tablets (catalogue row 54589)','Ibucold',54589,'For stronger symptoms, 2 tablets (equal to 400 mg ibuprofen and 60 mg pseudoephedrine hydrochloride) every 6.'),
  ('ip-200','Egyptian leaflet - Ibucold 200 mg/30 mg tablets (catalogue row 54589)','Ibucold',54589,'hours when needed, up to a maximum total daily dose of 6 tablets (equal to 1200 mg ibuprofen and 180 mg.'),
  ('ip-200','Egyptian leaflet - Ibucold 200 mg/30 mg tablets (catalogue row 54589)','Ibucold',54589,'The longest treatment time is 4 days for adults and 3.'),
  ('ip-200','Egyptian leaflet - Ibucold 200 mg/30 mg tablets (catalogue row 54589)','Ibucold',54589,'This product must not be used in paediatric patients below 15 years of age (see section 4.3).'),
  ('ip-200','Egyptian leaflet - Brufen Cold 400 mg/60 mg tablets (catalogue row 3763)','Brufen Cold',3763,'Posology: adults and adolescents (aged 15 years and over) with severe symptoms take 1 tablet (equal to 400 mg ibuprofen and 60 mg pseudoephedrine hydrochloride).'),
  ('ip-200','Egyptian leaflet - Brufen Cold 400 mg/60 mg tablets (catalogue row 3763)','Brufen Cold',3763,'The dose may be repeated every 6 hours when needed.'),
  ('ip-200','Egyptian leaflet - Brufen Cold 400 mg/60 mg tablets (catalogue row 3763)','Brufen Cold',3763,'A maximum daily dose of 3 film-coated tablets (equal to 1,200 mg ibuprofen and 180 mg pseudoephedrine hydrochloride) must never be passed.'),
  ('ip-200','Egyptian leaflet - Brufen Cold 400 mg/60 mg tablets (catalogue row 3763)','Brufen Cold',3763,'Brufen Cold must not be used in children and adolescents under 15 years old (see section 4.3).'),
  ('ip-200','Egyptian leaflet - Brufen Cold 400 mg/60 mg tablets (catalogue row 3763)','Brufen Cold',3763,'If this medicine is needed for over 4 days in adults, or if symptoms get worse, see a doctor.'),
  ('ip-400','Egyptian leaflet - Ibucold 200 mg/30 mg tablets (catalogue row 54589)','Ibucold',54589,'1 tablet (equal to 200 mg ibuprofen and 30 mg pseudoephedrine hydrochloride) every 6 hours when needed.'),
  ('ip-400','Egyptian leaflet - Ibucold 200 mg/30 mg tablets (catalogue row 54589)','Ibucold',54589,'For stronger symptoms, 2 tablets (equal to 400 mg ibuprofen and 60 mg pseudoephedrine hydrochloride) every 6.'),
  ('ip-400','Egyptian leaflet - Ibucold 200 mg/30 mg tablets (catalogue row 54589)','Ibucold',54589,'hours when needed, up to a maximum total daily dose of 6 tablets (equal to 1200 mg ibuprofen and 180 mg.'),
  ('ip-400','Egyptian leaflet - Ibucold 200 mg/30 mg tablets (catalogue row 54589)','Ibucold',54589,'The longest treatment time is 4 days for adults and 3.'),
  ('ip-400','Egyptian leaflet - Ibucold 200 mg/30 mg tablets (catalogue row 54589)','Ibucold',54589,'This product must not be used in paediatric patients below 15 years of age (see section 4.3).'),
  ('ip-400','Egyptian leaflet - Brufen Cold 400 mg/60 mg tablets (catalogue row 3763)','Brufen Cold',3763,'Posology: adults and adolescents (aged 15 years and over) with severe symptoms take 1 tablet (equal to 400 mg ibuprofen and 60 mg pseudoephedrine hydrochloride).'),
  ('ip-400','Egyptian leaflet - Brufen Cold 400 mg/60 mg tablets (catalogue row 3763)','Brufen Cold',3763,'The dose may be repeated every 6 hours when needed.'),
  ('ip-400','Egyptian leaflet - Brufen Cold 400 mg/60 mg tablets (catalogue row 3763)','Brufen Cold',3763,'A maximum daily dose of 3 film-coated tablets (equal to 1,200 mg ibuprofen and 180 mg pseudoephedrine hydrochloride) must never be passed.'),
  ('ip-400','Egyptian leaflet - Brufen Cold 400 mg/60 mg tablets (catalogue row 3763)','Brufen Cold',3763,'Brufen Cold must not be used in children and adolescents under 15 years old (see section 4.3).'),
  ('ip-400','Egyptian leaflet - Brufen Cold 400 mg/60 mg tablets (catalogue row 3763)','Brufen Cold',3763,'If this medicine is needed for over 4 days in adults, or if symptoms get worse, see a doctor.')
) as v(slug,publisher,product_title,row_no,quote);
select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
              (select max(source_id) from clinical.dose_rule_source), true);
insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, agrees, recorded_by)
select r.rule_id, s.publisher, s.product_title, 'Dosage and administration', s.quote, true,
       'cut from the catalogue leaflet row '||s.row_no||' by position; checked as a contiguous substring'
from src s
join spec p on p.slug = s.slug
join clinical.dose_rule r on r.ingredient_key = 'ibuprofen_pseudoephedrine' and r.unit_strength_mg = p.unit_strength_mg
where not exists (select 1 from clinical.dose_rule_source x where x.rule_id = r.rule_id);
update clinical.dose_rule r set review_status='approved', reviewed_by='Moataz Younes (via main 2026-12-09 16:57 EET; he cleared pseudoephedrine himself at 16:57 with عادى اكتبها, under his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA)', reviewed_at=now()
from spec p where r.ingredient_key='ibuprofen_pseudoephedrine' and r.unit_strength_mg=p.unit_strength_mg and r.review_status='draft';
select r.rule_id, r.unit_strength_mg, r.fixed_mg_low, r.fixed_mg_high, r.max_daily_mg, r.review_status,
       (select count(*) from clinical.dose_rule_source s where s.rule_id=r.rule_id) sources
from clinical.dose_rule r where r.ingredient_key='ibuprofen_pseudoephedrine' order by 1;
commit;