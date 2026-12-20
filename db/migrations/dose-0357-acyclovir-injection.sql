-- dose-0357 (acyclovir): intravenous aciclovir at 500 mg and 250 mg vials, adults only, from the Egyptian Zovirax and
-- Aciclovir Viatris leaflets. Both state the same adult regimen: 5 mg/kg every 8 hours for Herpes simplex or Varicella
-- zoster, 10 mg/kg every 8 hours for immunocompromised patients with Varicella zoster or for herpes encephalitis, by slow
-- intravenous infusion over one hour, reduced by creatinine clearance in renal impairment. Children and infants are dosed
-- differently in both leaflets, so this rule is adults only and says so.
begin;

select setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'),
              (select max(rule_id) from clinical.dose_rule), true);

insert into clinical.dose_rule
  (ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
   unit_strength_mg, mg_per_kg_low, mg_per_kg_high, interval_hours, dose_unit,
   freq_en, note_en, indication_key, form_filter, rule_scope, required_ingredient_count,
   age_floor_assumed, review_status, reviewed_by, rules_version)
select 'acyclovir', 'Aciclovir', 'injection', 'adult', 216, 'per_dose',
       500, 5, 10, 8, 'mg',
       '5 mg per kg of body weight every 8 hours for Herpes simplex, except herpes encephalitis, or for Varicella zoster; 10 mg per kg every 8 hours for immunocompromised patients with Varicella zoster or for herpes encephalitis. Given by slow intravenous infusion over one hour, with the dose reduced in renal impairment according to creatinine clearance as the leaflet sets out.', 'Aciclovir for intravenous infusion. The rule covers adults only: the leaflet doses children over 3 months by body surface area and infants at 20 mg/kg every 8 hours, which this rule does not state, and it reduces the dose by creatinine clearance in renal impairment rather than giving a single figure.', 'herpes_infection', 'injection', 'single_ingredient', 1,
       false, 'draft', 'Moataz Younes (via main 2026-12-09 22:16 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the Egyptian aciclovir intravenous leaflets named in the sources', 1
 where not exists (select 1 from clinical.dose_rule r
                    where r.ingredient_key='acyclovir' and r.form_filter='injection' and r.unit_strength_mg = 500);

insert into clinical.dose_rule
  (ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
   unit_strength_mg, mg_per_kg_low, mg_per_kg_high, interval_hours, dose_unit,
   freq_en, note_en, indication_key, form_filter, rule_scope, required_ingredient_count,
   age_floor_assumed, review_status, reviewed_by, rules_version)
select 'acyclovir', 'Aciclovir', 'injection', 'adult', 216, 'per_dose',
       250, 5, 10, 8, 'mg',
       '5 mg per kg of body weight every 8 hours for Herpes simplex, except herpes encephalitis, or for Varicella zoster; 10 mg per kg every 8 hours for immunocompromised patients with Varicella zoster or for herpes encephalitis. Given by slow intravenous infusion over one hour, with the dose reduced in renal impairment according to creatinine clearance as the leaflet sets out.', 'Aciclovir for intravenous infusion. The rule covers adults only: the leaflet doses children over 3 months by body surface area and infants at 20 mg/kg every 8 hours, which this rule does not state, and it reduces the dose by creatinine clearance in renal impairment rather than giving a single figure.', 'herpes_infection', 'injection', 'single_ingredient', 1,
       false, 'draft', 'Moataz Younes (via main 2026-12-09 22:16 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the Egyptian aciclovir intravenous leaflets named in the sources', 1
 where not exists (select 1 from clinical.dose_rule r
                    where r.ingredient_key='acyclovir' and r.form_filter='injection' and r.unit_strength_mg = 250);

select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
              (select max(source_id) from clinical.dose_rule_source), true);

insert into clinical.dose_rule_source (rule_id, quote, section, publisher, product_title, agrees, dose_summary)
select r.rule_id, v.quote, v.section, v.publisher, v.product_title, v.agrees, v.dose_summary
  from clinical.dose_rule r
 cross join (values
        ('Route of administration: slow intravenous infusion over a period of 1 hour.
', 'Dosage and method of administration', 'Egyptian leaflet - Zovirax 500 mg powder for solution for infusion (catalogue row 4441)', 'Zovirax', true, 'the dose is given by slow intravenous infusion over one hour'),
        ('Patients with Herpes simplex (except herpes encephalitis) or Varicella zoster infections should receive Zovirax at 5 mg/kg body weight every 8 hours, as long as renal function is not impaired (see Dosage in renal impairment).
', 'Dosage and method of administration', 'Egyptian leaflet - Zovirax 500 mg powder for solution for infusion (catalogue row 4441)', 'Zovirax', true, '5 mg/kg body weight every 8 hours for Herpes simplex, except herpes encephalitis, or Varicella zoster'),
        ('Immunocompromised patients with Varicella zoster infections, or patients with herpes encephalitis, should receive Zovirax at 10 mg/kg body weight every 8.
', 'Dosage and method of administration', 'Egyptian leaflet - Zovirax 500 mg powder for solution for infusion (catalogue row 4441)', 'Zovirax', true, '10 mg/kg body weight for immunocompromised patients with Varicella zoster or for herpes encephalitis'),
        ('Dose adjustment for patients with renal impairment depends on creatinine clearance, in ml/min for adults and adolescents and in ml/min/1.73 m2 for infants and children under 12 years of age.
', 'Dosage and method of administration', 'Egyptian leaflet - Zovirax 500 mg powder for solution for infusion (catalogue row 4441)', 'Zovirax', true, 'the dose is reduced in renal impairment according to creatinine clearance'),
        ('The dose is determined according to the disease treated and the patient''s age and weight: in adults: 5 to 10 mg/kg every 8 hours; in children over 3 months old: the dose is calculated as a function of body surface area, i.e. 250 to 500 mg/m2 every 8 hours; in infants: 20 mg/kg every 8 hours.
', 'Dosage and method of administration', 'Egyptian leaflet - Aciclovir Viatris 250 mg powder for solution for injection (catalogue row 5773)', 'Aciclovir Viatris', true, 'in adults 5 to 10 mg/kg every 8 hours; children over 3 months are dosed by body surface area and infants at 20 mg/kg'),
        ('Caution is recommended during administration of aciclovir by IV infusion in patients with impaired kidney function.
', 'Dosage and method of administration', 'Egyptian leaflet - Aciclovir Viatris 250 mg powder for solution for injection (catalogue row 5773)', 'Aciclovir Viatris', true, 'caution when giving aciclovir by intravenous infusion to patients with impaired kidney function')
       ) as v(quote, section, publisher, product_title, agrees, dose_summary)
 where r.ingredient_key='acyclovir' and r.form_filter='injection' and r.unit_strength_mg in (500,250)
   and not exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.quote=v.quote);

update clinical.dose_rule set review_status='approved', reviewed_at=now()
 where ingredient_key='acyclovir' and form_filter='injection' and review_status<>'approved';

set constraints all immediate;
commit;

select rule_id, unit_strength_mg, review_status, mg_per_kg_low, mg_per_kg_high, interval_hours, age_min_months,
       (select count(*) from clinical.dose_rule_source s where s.rule_id=clinical.dose_rule.rule_id) srcs
  from clinical.dose_rule where ingredient_key='acyclovir' and form_filter='injection' order by unit_strength_mg;
