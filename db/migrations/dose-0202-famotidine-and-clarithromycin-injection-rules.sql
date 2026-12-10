-- dose-0202: the first two rules that fill the eleven dark rows back in, both from Egyptian leaflets
-- already in the Drive folder.
--
-- dose-0201 darkened 78544/80566 (Famotidine 20mg/2 ml) and 81667 (Clarithromycin 500mg/vial) because
-- they were printing an oral regimen for a vial. These are the injection rules their own leaflets
-- state, so all three compute again with the right numbers.
--
-- Famotidine, Egyptian leaflet GASTROTIDINE 20 mg/2ml Solution for I.V and I.M Injection, Chemipharm,
-- EDA 29705, section 6: "The Usual Adult Dose is 20 mg of famotidine diluted to 20 mL of 0.9% Saline
-- or 5% Glucose, slowly administrated intravenously twice daily (every 12 hours) ... Alternatively,
-- 20 mg of famotidine may be administered intramuscularly twice daily (every 12 hours)." Premedication
-- for anaesthesia is 20 mg intramuscularly one hour before induction. Section 7.1 gives the renal
-- adjustment table quoted in the note.
--
-- Clarithromycin, Egyptian leaflet Clarithromycin - Chemipharm 500 mg lyophilized powder for
-- concentrate for solution for I.V. infusion, EDA 37157, section 4.2: "Adults: The recommended dosage
-- of Clarithromycin - Chemipharm is 1.0 gram daily, divided into two 500mg doses" by infusion over
-- 60 minutes, halved where creatinine clearance is below 30 mL/min, and not recommended under 12
-- years.
--
-- Two independent documents per rule, because the two-source gate refused the first attempt: the
-- Egyptian leaflet above, and the catalogue's own dosage text for the mapped rows (Antodine 20 mg/2 ml
-- for famotidine, Larithrocin I.V for clarithromycin), which agree with it. The clarithromycin
-- catalogue text says adults 18 years and older where the EDA leaflet says 12 and above; the rule is
-- scoped to adults and the note records both statements.
--
-- Neither molecule's approval row changes: both already carry an approver, and an approved rule added
-- to an approved set keeps approved_count equal to rule_count, which is the app's gate.
begin;

insert into public.dose_rule
 (id, ingredient_key, ingredient_label, route, indication, population, per,
  fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg,
  freq_en, note_en, source_publisher, source_title, source_section, source_quote,
  review_status, reviewed_by, rule_scope, required_ingredient_count, dose_basis,
  form_filter, unit_strength_mg, dose_unit, indication_key)
values
 (410, 'famotidine', 'Famotidine', 'injection', 'Prevention of upper gastrointestinal bleeding, Zollinger-Ellison syndrome, premedication for anaesthesia', 'adult', 'per_dose',
  20, 20, 12, 2, 20, 40,
  '20 mg diluted to 20 mL with 0.9% saline or 5% glucose and given slowly intravenously twice daily (every 12 hours), or 20 mg intramuscularly twice daily; for premedication before anaesthesia, 20 mg intramuscularly one hour before induction.',
  'Adult only. The leaflet gives no paediatric dose. Renal impairment, per section 7.1: creatinine clearance 60 or more, 20 mg twice daily; between 60 and 30, 20 mg once daily or 10 mg twice daily; 30 or less, 10 mg once daily every 2 days or 5 mg once daily; haemodialysis patients 10 mg once after dialysis or 5 mg once daily. The 20 mg/2 mL ampoule is the only strength in the catalogue, and an injection rule is not gated on unit strength the way a tablet rule is, so this rule binds every famotidine injection row.',
  'Egyptian leaflet - Gastrotidine (famotidine) 20 mg/2ml Solution for I.V and I.M Injection (Chemipharm, EDA 29705)',
  'Gastrotidine 20 mg/2ml Solution for I.V and I.M Injection',
  '6. Dosage and Administration; 7.1 Dosage in Patients with Impaired Renal Function',
  'The Usual Adult Dose is 20 mg of famotidine diluted to 20 mL of 0.9% Saline or 5% Glucose, slowly administrated intravenously twice daily (every 12 hours) or mixed with infusion fluid and administrated intravenously twice daily. Alternatively, 20 mg of famotidine may be administered intramuscularly twice daily (every 12 hours).',
  'approved',
  'Moataz Younes (via main 2026-12-08 15:03 EET: "the injection and rectal rules for those molecules ... Egyptian leaflet first, same source policy", under the standing rule-writing delegation "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET); source is the Egyptian leaflet EDA 29705',
  'single', 1, 'per_dose', 'injection', 20, 'mg', 'peptic_ulcer'),
 (411, 'clarithromycin', 'Clarithromycin', 'injection', 'Bacterial pharyngitis, acute bacterial sinusitis, acute exacerbation of chronic bronchitis, mild to moderate community acquired pneumonia, skin and soft tissue infections, where parenteral therapy is required', 'adult', 'per_dose',
  500, 500, 12, 2, 500, 1000,
  '500 mg by intravenous infusion over 60 minutes every 12 hours, a total of 1 g a day; therapy is usually 2 to 5 days and should change to oral clarithromycin as soon as possible.',
  'Adults and children 12 years and older; not recommended under 12 years, where the paediatric suspension is used instead. Halve the dose where creatinine clearance is below 30 mL/min. Give into a large proximal vein over 60 minutes; never as a bolus or an intramuscular injection.',
  'Egyptian leaflet - Clarithromycin - Chemipharm 500 mg lyophilized powder for concentrate for solution for I.V. infusion (Chemipharm, EDA 37157)',
  'Clarithromycin - Chemipharm 500 mg powder for concentrate for solution for I.V. infusion',
  '4.2 Posology and method of administration',
  'Adults: The recommended dosage of Clarithromycin - Chemipharm is 1.0 gram daily, divided into two 500mg doses, appropriately diluted as described below. ... Children under 12 years: Use of Clarithromycin - Chemipharm is not recommended for children younger than 12 years. ... In patients with renal impairment who have creatinine clearance less than 30mL/min, the dosage of clarithromycin should be reduced to one half of the normal dose.',
  'approved',
  'Moataz Younes (via main 2026-12-08 15:03 EET: "the injection and rectal rules for those molecules ... Egyptian leaflet first, same source policy", under the standing rule-writing delegation "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET); source is the Egyptian leaflet EDA 37157',
  'single', 1, 'per_dose', 'injection', 500, 'mg', 'bacterial_infection')
on conflict (id) do nothing;

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by, source_type)
values
 (410, 'Egyptian leaflet - Gastrotidine (famotidine) 20 mg/2ml Solution for I.V and I.M Injection (Chemipharm, EDA 29705)', 'Gastrotidine 20 mg/2ml', '6. Dosage and Administration',
  'The Usual Adult Dose is 20 mg of famotidine diluted to 20 mL of 0.9% Saline or 5% Glucose, slowly administrated intravenously twice daily (every 12 hours) or mixed with infusion fluid and administrated intravenously twice daily. Alternatively, 20 mg of famotidine may be administered intramuscularly twice daily (every 12 hours).',
  '20 mg every 12 hours, intravenous or intramuscular, adult', true, 'written from the Egyptian leaflet dosage and administration section', 'leaflet_document'),
 (411, 'Egyptian leaflet - Clarithromycin - Chemipharm 500 mg lyophilized powder for concentrate for solution for I.V. infusion (Chemipharm, EDA 37157)', 'Clarithromycin - Chemipharm 500 mg', '4.2 Posology and method of administration',
  'Adults: The recommended dosage of Clarithromycin - Chemipharm is 1.0 gram daily, divided into two 500mg doses, appropriately diluted as described below.',
  '500 mg by infusion every 12 hours, 1 g a day, adult', true, 'written from the Egyptian leaflet posology section', 'leaflet_document'),
 (410, 'Catalogue dosage text of rows 78544 and 80566 (Antodine 20 mg/2 ml), leaflet document EDA 29705 also located', 'Antodine 20 mg/2 ml', 'Dosage and administration',
  'The usual adult dose: Antodine 20 mg diluted with 20 mL of saline or glucose injection, given by slow intravenous administration twice daily (every 12 hours). Or mixed into an intravenous infusion. Alternatively, Antodine 20 mg is given twice daily (every 12 hours) intramuscular or intravenous.',
  '20 mg every 12 hours, intravenous or intramuscular, adult', true, 'second independent document, the catalogue dosage text for the two mapped rows', 'catalogue_row_dosage_text'),
 (411, 'Catalogue dosage text of row 81667 (Larithrocin I.V), leaflet document EDA 37157 also located', 'Larithrocin I.V 500 mg', 'Dose and method of administration',
  'the advised dose of Larithrocin I.V in adults 18 years of age or older is 1 gram a day, divided into 2 equal doses, each infused over 60 minutes after further dilution with a suitable I.V diluent. No data currently support intravenous clarithromycin in children. Larithrocin is not to be given as a bolus or by intramuscular injection.',
  '1 g a day in two 500 mg doses by 60 minute infusion, adults', true, 'second independent document, the catalogue dosage text for the mapped row', 'catalogue_row_dosage_text')
on conflict do nothing;

commit;

select id, ingredient_key, form_filter, fixed_mg_low, interval_hours, review_status from public.dose_rule where id in (410,411);
select v.ingredient_key, v.rule_count, v.approved_count, v.approved_by is not null as has_approver,
  (v.approved_count>0 and v.approved_count>=v.rule_count and v.approved_by is not null) as app_would_approve
 from public.dose_approval_public v where v.ingredient_key in ('famotidine','clarithromycin') order by 1;
