-- dose-0022: cefixime's two rules re-sourced to Egyptian leaflets, both rules cleared in one pass,
-- numbers unchanged and his approval carried.
--
-- 201, children at 8 mg/kg a day in two doses: Suprax (catalogue row 533) states "Children (6 months or
-- older): the recommended dose is 8 mg/kg/day of SUPRAX oral suspension, as one daily dose or in two
-- divided doses of 4 mg/kg every 12 hours", and Flavicef (row 3149) states the same. Hebixime (row
-- 2067) states it too.
-- 227, adults at 400 mg a day: Hebixime (row 2067) gives 200 mg every 12 hours or 400 mg once daily,
-- and Flavicef (row 3149) gives 400 mg daily.
-- Two different Egyptian trade names on each rule, plus the retained DailyMed row.

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select * from (values
 (201,'Egyptian leaflet - Suprax (catalogue row 533)','Suprax','Dosage and administration','Children (6 months or older): the recommended dose is 8 mg/kg/day of SUPRAX oral suspension, as one daily dose or in two divided doses of 4 mg/kg every 12 hours.','8 mg/kg a day, once daily or 4 mg/kg every 12 hours',true,'not_approved'),
 (201,'Egyptian leaflet - Flavicef (catalogue row 3149)','Flavicef','Dosage and administration','Children 6 months and older: 8 mg/kg/day of suspension.','8 mg/kg a day',true,'not_approved'),
 (227,'Egyptian leaflet - Hebixime (catalogue row 2067)','Hebixime','Dosage and administration','Posology: the recommended daily dose for adults and children over 12 years of age is 200 mg every 12 hours or 400 mg once daily.','400 mg a day',true,'not_approved'),
 (227,'Egyptian leaflet - Flavicef (catalogue row 3149)','Flavicef','Dosage and administration','Recommended adult dose of cefixime is 400 mg daily.','400 mg a day',true,'not_approved')
) v(rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
where not exists (select 1 from public.dose_rule_source s where s.rule_id = v.rule_id and s.publisher = v.publisher);

update public.dose_rule set source_publisher = 'Egyptian leaflet - Suprax (catalogue row 533)', source_title = 'Suprax',
  source_section = 'Dosage and administration',
  source_quote = 'Children (6 months or older): the recommended dose is 8 mg/kg/day of SUPRAX oral suspension, as one daily dose or in two divided doses of 4 mg/kg every 12 hours.' where id = 201;
update public.dose_rule set source_publisher = 'Egyptian leaflet - Hebixime (catalogue row 2067)', source_title = 'Hebixime',
  source_section = 'Dosage and administration',
  source_quote = 'Posology: the recommended daily dose for adults and children over 12 years of age is 200 mg every 12 hours or 400 mg once daily.' where id = 227;

update public.dose_rule set review_status = 'approved' where id in (201,227);

-- Verification: dose_approval_public reads cefixime 2 and 2.
