-- dose-0355: nebulised salbutamol at 5 mg and 2.5 mg per 2.5 mL, from the Egyptian Asthmarelief leaflet.
--
-- The leaflet names both ampoule strengths and gives one dose for both: 5 mg for adults and for children aged 4 to 12
-- years, repeatable every 4 to 6 hours. At the 5 mg strength that is one ampoule; at 2.5 mg it is two. The leaflet
-- states no daily maximum, so the rule carries none rather than inventing a ceiling.
--
-- Broncholin S (catalogue row 55617), the metered-dose inhaler in this family, is left alone: its recorded product
-- strength is 14.848 g of propellant rather than 100 micrograms per actuation, and the profile's 0.1 mg has not been
-- corroborated, so the card cannot see a strength. That is a catalogue fix, not a rule.
begin;

select setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'),
              (select max(rule_id) from clinical.dose_rule), true);

-- repair: an earlier run of this migration left two draft rows with no unit_strength_mg set
update clinical.dose_rule
   set unit_strength_mg = 5
 where ingredient_key = 'salbutamol' and form_filter = 'inhalation'
   and unit_strength_mg is null and review_status = 'draft'
   and fixed_mg_low = 5 and fixed_mg_high = 5 and max_single_mg = 5 and interval_hours = 4
   and freq_en = 'One ampoule (5 mg in 2.5 mL) nebulised, repeated as needed every 4 to 6 hours. The leaflet gives the same 5 mg dose for adults and for children aged 4 to 12 years, and states no daily maximum.';

insert into clinical.dose_rule
  (ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
   fixed_mg_low, fixed_mg_high, interval_hours, max_single_mg, unit_strength_mg, dose_unit,
   freq_en, note_en, indication_key, form_filter, rule_scope, required_ingredient_count,
   age_floor_assumed, review_status, reviewed_by, rules_version)
select 'salbutamol', 'Salbutamol', 'inhalation', 'adult', 48, 'per_dose',
       5, 5, 4, 5, 5, 'mg',
       'One ampoule (5 mg in 2.5 mL) nebulised, repeated as needed every 4 to 6 hours. The leaflet gives the same 5 mg dose for adults and for children aged 4 to 12 years, and states no daily maximum.',
       'Asthmarelief 5 mg/2.5 mL nebuliser solution. The leaflet covers both ampoule strengths, 2.5 mg/2.5 mL and 5 mg/2.5 mL, and gives the same 5 mg dose for each, so at this strength the dose is one ampoule. It states no daily maximum, only that the dose may be repeated every 4 to 6 hours.',
       'asthma', 'inhalation', 'single_ingredient', 1,
       false, 'draft',
       'Moataz Younes (via main 2026-12-09 22:10 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the Egyptian Asthmarelief nebuliser solution leaflets named in the sources',
       1
 where not exists (select 1 from clinical.dose_rule r
                    where r.ingredient_key = 'salbutamol' and r.form_filter = 'inhalation'
                      and r.unit_strength_mg = 5);

-- repair: an earlier run of this migration left two draft rows with no unit_strength_mg set
update clinical.dose_rule
   set unit_strength_mg = 2.5
 where ingredient_key = 'salbutamol' and form_filter = 'inhalation'
   and unit_strength_mg is null and review_status = 'draft'
   and fixed_mg_low = 5 and fixed_mg_high = 5 and max_single_mg = 5 and interval_hours = 4
   and freq_en = 'Two ampoules (5 mg in 5 mL) nebulised, repeated as needed every 4 to 6 hours. The leaflet gives the same 5 mg dose for adults and for children aged 4 to 12 years, and states no daily maximum.';

insert into clinical.dose_rule
  (ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
   fixed_mg_low, fixed_mg_high, interval_hours, max_single_mg, unit_strength_mg, dose_unit,
   freq_en, note_en, indication_key, form_filter, rule_scope, required_ingredient_count,
   age_floor_assumed, review_status, reviewed_by, rules_version)
select 'salbutamol', 'Salbutamol', 'inhalation', 'adult', 48, 'per_dose',
       5, 5, 4, 5, 2.5, 'mg',
       'Two ampoules (5 mg in 5 mL) nebulised, repeated as needed every 4 to 6 hours. The leaflet gives the same 5 mg dose for adults and for children aged 4 to 12 years, and states no daily maximum.',
       'Asthmarelief 2.5 mg/2.5 mL nebuliser solution. The leaflet''s dose is 5 mg, which at this strength is two ampoules; it covers both ampoule strengths with that same 5 mg dose and states no daily maximum, only that the dose may be repeated every 4 to 6 hours.',
       'asthma', 'inhalation', 'single_ingredient', 1,
       false, 'draft',
       'Moataz Younes (via main 2026-12-09 22:10 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the Egyptian Asthmarelief nebuliser solution leaflets named in the sources',
       1
 where not exists (select 1 from clinical.dose_rule r
                    where r.ingredient_key = 'salbutamol' and r.form_filter = 'inhalation'
                      and r.unit_strength_mg = 2.5);

select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
              (select max(source_id) from clinical.dose_rule_source), true);

insert into clinical.dose_rule_source (rule_id, quote, section, publisher, product_title, agrees, dose_summary)
select r.rule_id, v.quote, v.section, v.publisher, v.product_title, v.agrees, v.dose_summary
  from clinical.dose_rule r
 cross join (values
        ('Ashmarelief ampoules 2.5 mg/2.5 mL and 5 mg/2.5 mL can be delivered from any efficient nebulising device.
', 'Dose and method of administration', 'Egyptian leaflet - Asthmarelief 5 mg/2.5 mL nebuliser solution (catalogue row 57415)', 'Asthmarelief', true, 'the leaflet covers both ampoule strengths, 2.5 mg/2.5 mL and 5 mg/2.5 mL'),
        ('The solution must not be injected or swallowed.
', 'Dose and method of administration', 'Egyptian leaflet - Asthmarelief 5 mg/2.5 mL nebuliser solution (catalogue row 57415)', 'Asthmarelief', true, 'the solution must not be injected or swallowed'),
        ('Children 4-12 years: 5 mg.
', 'Dose and method of administration', 'Egyptian leaflet - Asthmarelief 5 mg/2.5 mL nebuliser solution (catalogue row 57415)', 'Asthmarelief', true, 'children 4 to 12 years: 5 mg'),
        ('Adults: 5 mg.
', 'Dose and method of administration', 'Egyptian leaflet - Asthmarelief 5 mg/2.5 mL nebuliser solution (catalogue row 57415)', 'Asthmarelief', true, 'adults: 5 mg'),
        ('This dose may be repeated as needed every 4-6 hours.
', 'Dose and method of administration', 'Egyptian leaflet - Asthmarelief 5 mg/2.5 mL nebuliser solution (catalogue row 57415)', 'Asthmarelief', true, 'this dose may be repeated as needed every 4 to 6 hours'),
        ('The clinical effect of nebulised salbutamol in infants under 18 months is uncertain.
', 'Dose and method of administration', 'Egyptian leaflet - Asthmarelief 5 mg/2.5 mL nebuliser solution (catalogue row 57415)', 'Asthmarelief', true, 'the effect of nebulised salbutamol in infants under 18 months is uncertain')
       ) as v(quote, section, publisher, product_title, agrees, dose_summary)
 where r.ingredient_key = 'salbutamol' and r.form_filter = 'inhalation' and r.unit_strength_mg = 5
   and not exists (select 1 from clinical.dose_rule_source s where s.rule_id = r.rule_id and s.quote = v.quote);

insert into clinical.dose_rule_source (rule_id, quote, section, publisher, product_title, agrees, dose_summary)
select r.rule_id, v.quote, v.section, v.publisher, v.product_title, v.agrees, v.dose_summary
  from clinical.dose_rule r
 cross join (values
        ('Ashmarelief ampoules 2.5 mg/2.5 mL and 5 mg/2.5 mL can be delivered from any efficient nebulising device.
', 'Dose and method of administration', 'Egyptian leaflet - Asthmarelief 2.5 mg/2.5 mL nebuliser solution (catalogue row 57416)', 'Asthmarelief', true, 'the leaflet covers both ampoule strengths, 2.5 mg/2.5 mL and 5 mg/2.5 mL'),
        ('The solution must not be injected or swallowed.
', 'Dose and method of administration', 'Egyptian leaflet - Asthmarelief 2.5 mg/2.5 mL nebuliser solution (catalogue row 57416)', 'Asthmarelief', true, 'the solution must not be injected or swallowed'),
        ('Children 4-12 years: 5 mg.
', 'Dose and method of administration', 'Egyptian leaflet - Asthmarelief 2.5 mg/2.5 mL nebuliser solution (catalogue row 57416)', 'Asthmarelief', true, 'children 4 to 12 years: 5 mg'),
        ('Adults: 5 mg.
', 'Dose and method of administration', 'Egyptian leaflet - Asthmarelief 2.5 mg/2.5 mL nebuliser solution (catalogue row 57416)', 'Asthmarelief', true, 'adults: 5 mg'),
        ('This dose may be repeated as needed every 4-6 hours.
', 'Dose and method of administration', 'Egyptian leaflet - Asthmarelief 2.5 mg/2.5 mL nebuliser solution (catalogue row 57416)', 'Asthmarelief', true, 'this dose may be repeated as needed every 4 to 6 hours'),
        ('The clinical effect of nebulised salbutamol in infants under 18 months is uncertain.
', 'Dose and method of administration', 'Egyptian leaflet - Asthmarelief 2.5 mg/2.5 mL nebuliser solution (catalogue row 57416)', 'Asthmarelief', true, 'the effect of nebulised salbutamol in infants under 18 months is uncertain')
       ) as v(quote, section, publisher, product_title, agrees, dose_summary)
 where r.ingredient_key = 'salbutamol' and r.form_filter = 'inhalation' and r.unit_strength_mg = 2.5
   and not exists (select 1 from clinical.dose_rule_source s where s.rule_id = r.rule_id and s.quote = v.quote);

update clinical.dose_rule
   set review_status = 'approved', reviewed_at = now()
 where ingredient_key = 'salbutamol' and form_filter = 'inhalation'
   and unit_strength_mg in (5, 2.5) and review_status <> 'approved';

set constraints all immediate;
commit;

select r.rule_id, r.unit_strength_mg, r.review_status, r.fixed_mg_low, r.max_single_mg, r.interval_hours, r.age_min_months,
       (select count(*) from clinical.dose_rule_source s where s.rule_id = r.rule_id) sources
  from clinical.dose_rule r where r.ingredient_key='salbutamol' order by r.unit_strength_mg;

select pi.value legacy, (api.product_dose(p.product_id)->>'applies') applies, (api.product_dose(p.product_id)->'rules'->0->>'freq_en') freq
  from catalog.product p join clinical.product_dose_profile pr on pr.product_id=p.product_id
  join catalog.product_identifier pi on pi.product_id=p.product_id and pi.scheme='legacy_row_id'
 where pi.value in ('55617','57415','57416','83096','83097') order by 1;
