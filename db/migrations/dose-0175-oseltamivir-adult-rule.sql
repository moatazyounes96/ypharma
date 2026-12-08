-- dose-0175: there was no adult oseltamivir rule at all: 218 to 226 stop at 155 months, so an adult over
-- 40 kg had nothing. Main ordered it written from the same Egyptian Tamiflu leaflet (14:32 item 6).
-- The leaflet states the adult band separately from the child weight table:
-- "The recommended oral dose of Tamiflu capsules in adults and adolescents >=13 years of age is 75 mg
-- twice daily for 5 days." Unit strength 75 so the 75 mg capsules bind it, and the two rows that state
-- only the phosphate salt are filled to 75 mg base from the leaflet's own equivalence (98.5 mg phosphate).
select nextval('dose_rule_id_seq') as rid \gset
insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, per,
  fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, freq_en, note_en,
  source_publisher, source_title, source_section, source_quote, review_status, rule_scope,
  required_ingredient_count, dose_basis, form_filter, unit_strength_mg, dose_unit, indication_key)
select :rid, 'oseltamivir', ingredient_label, route, 'adult', 156, per,
  75, 75, 12, 2, '75 mg twice daily for 5 days',
  'The adult and adolescent band, stated in the leaflet as its own sentence and not only as the top weight band of the child table. Written because rules 218 to 226 stop at 155 months and left adults with no rule.',
  'Egyptian leaflet - Tamiflu 75 mg (EDA 22122, catalogue row 1187)', 'Tamiflu', 'Dosage, adults and adolescents',
  'The recommended oral dose of Tamiflu capsules in adults and adolescents >=13 years of age is 75 mg twice daily for 5 days.',
  'pending', 'single', 1, 'per_dose', 'oral_any', 75, 'mg', indication_key
  from public.dose_rule where id = 219;
insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
values (:rid, 'Egyptian leaflet - Tamiflu 75 mg (EDA 22122, catalogue row 1187)', 'Tamiflu', 'Dosage, adults and adolescents',
  'The recommended oral dose of Tamiflu capsules in adults and adolescents >=13 years of age is 75 mg twice daily for 5 days.',
  '75 mg twice daily for 5 days, adults and adolescents 13 years and over', true, 'written from the leaflet dosage section');
update public.dose_rule set review_status='approved',
  reviewed_by = 'Moataz Younes (via main 2026-12-08 14:32 EET: "If there is none, write it from the same leaflet, 75 mg twice daily for five days"); single documented label exception - Egyptian Tamiflu leaflet EDA-22122 (catalogue row 1187)'
 where id = :rid;
update public.dose_product_map set
  strength_mg_per_unit = 75,
  form_note = 'Strength filled 2026-12-08 (dose-0175): the ingredient row states only the salt, oseltamivir phosphate 98.5 mg; the Egyptian Tamiflu leaflet (EDA-22122) states "Tamiflu 75 mg: capsule containing 75 mg oseltamivir, corresponding to 98.5 mg oseltamivir phosphate", so the base is 75 mg.'
 where product_id in (822,54604);
select id, population, age_min_months, form_filter, unit_strength_mg, fixed_mg_low, interval_hours, review_status from public.dose_rule where ingredient_key='oseltamivir' and population='adult';
select product_id, strength_mg_per_unit, rule_applies from public.dose_product_map where product_id in (822,54604);
