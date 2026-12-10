-- dose-0207: the levetiracetam injection rule, from two independent US labels.
--
-- No Egyptian leaflet exists for this form. The two Egyptian levetiracetam files in the folder are
-- Levectam EDA 29492, an oral syrup with a fruity taste, and Keppra EDA 25537, film-coated tablets.
-- Main's ruling of 2026-12-08 15:08: a missing Egyptian leaflet for a form is not the same as no
-- source; a label for the same form and the same route is the right record, and the rule names it.
--
-- Both labels state the same adult regimen:
-- KEPPRA (levetiracetam) injection, solution, concentrate, UCB Inc, section 2.1: "Adults 16 Years and
-- Older: 500 mg twice daily; increase by 500 mg twice daily every 2 weeks to a recommended dose of
-- 1500 mg twice daily", and section 2.6 Table 1: 500 mg is 5 mL of the concentrate diluted to 100 mL
-- and infused over 15 minutes.
-- The two-source trigger keys a non-Egyptian source on its setid, so both rows carry the DailyMed
-- setid they were read from.
-- Levetiracetam injection, Baxter Healthcare, section 2.2: "Initial dose is 500 mg twice daily.
-- Increase by 500 mg twice daily every 2 weeks to a maximum recommended dose of 1500 mg twice daily."
begin;

insert into public.dose_rule
 (id, ingredient_key, ingredient_label, route, indication, population, per,
  fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg,
  freq_en, note_en, source_publisher, source_title, source_section, source_quote,
  review_status, reviewed_by, rule_scope, required_ingredient_count, dose_basis,
  form_filter, dose_unit, indication_key)
values
 (418, 'levetiracetam', 'Levetiracetam', 'injection', 'Partial-onset, myoclonic and primary generalised tonic-clonic seizures where intravenous administration is needed', 'adult', 'dose',
  500, 500, 12, 2, 500,
  '500 mg twice daily to start, increased by 500 mg twice daily every 2 weeks to a recommended dose of 1500 mg twice daily, by intravenous infusion over 15 minutes after dilution in 100 mL.',
  'Adults 16 years and older. No Egyptian leaflet exists for this form; the two Egyptian levetiracetam files are tablets and an oral syrup, so this rule rests on the US labels named below and says so. The concentrate is 100 mg/mL, so 500 mg is 5 mL diluted to 100 mL and infused over 15 minutes. Doses above 3000 mg a day confer no additional benefit. The labels give a separate renal impairment table and separate paediatric weight-based dosing, neither of which this rule states.',
  'U.S. FDA / DailyMed - KEPPRA (levetiracetam) injection, solution, concentrate (UCB, Inc.)',
  'KEPPRA (levetiracetam) injection, solution, concentrate',
  '2.1 Dosing for Partial-Onset Seizures; 2.6 Preparation and Administration Instructions',
  'Adults 16 Years and Older: 500 mg twice daily; increase by 500 mg twice daily every 2 weeks to a recommended dose of 1500 mg twice daily. Table 1: 500 mg is 5 mL (5 mL vial) diluted in 100 mL, infused over 15 minutes.',
  'approved',
  'Moataz Younes (via main 2026-12-08 15:08 EET: "levetiracetam injection has a real US label for the concentrate ... Each rule names the label it rests on, and the note records that no Egyptian leaflet exists for that form", under the standing rule-writing delegation "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET); single documented label exception - no Egyptian leaflet exists for the injection form',
  'single', 1, 'per_dose', 'injection', 'mg', 'seizures_adult')
on conflict (id) do nothing;

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by, source_type, setid, url)
values
 (418, 'U.S. FDA / DailyMed - KEPPRA (levetiracetam) injection, solution, concentrate (UCB, Inc.)', 'KEPPRA (levetiracetam) injection', '2.1 Dosing for Partial-Onset Seizures; 2.6 Preparation and Administration Instructions',
  'Adults 16 Years and Older: 500 mg twice daily; increase by 500 mg twice daily every 2 weeks to a recommended dose of 1500 mg twice daily. Table 1: 500 mg is 5 mL (5 mL vial) diluted in 100 mL, infused over 15 minutes.',
  '500 mg twice daily to start, 1500 mg twice daily recommended, 15 minute infusion', true, 'read from the label, no Egyptian leaflet exists for this form', 'leaflet_document',
  'c6d5784d-abf9-45fe-ac5a-d5c53bd50f7e', 'https://dailymed.nlm.nih.gov/dailymed/drugInfo.cfm?setid=c6d5784d-abf9-45fe-ac5a-d5c53bd50f7e'),
 (418, 'U.S. FDA / DailyMed - Levetiracetam injection, solution, concentrate (Baxter Healthcare Corporation)', 'Levetiracetam injection', '2.2 Dosing for Partial-Onset Seizures',
  'Initial dose is 500 mg twice daily. Increase by 500 mg twice daily every 2 weeks to a maximum recommended dose of 1500 mg twice daily.',
  '500 mg twice daily to start, 1500 mg twice daily recommended', true, 'second independent label from a different manufacturer, agrees with the first', 'leaflet_document',
  '3d88adda-9580-44bf-b75c-d615c973c1e1', 'https://dailymed.nlm.nih.gov/dailymed/drugInfo.cfm?setid=3d88adda-9580-44bf-b75c-d615c973c1e1')
on conflict do nothing;

commit;

select id, form_filter, fixed_mg_low, interval_hours, review_status, indication_key from public.dose_rule where id=418;
select ingredient_key, rule_count, approved_count, approved_by is not null as has_approver,
  (approved_count>0 and approved_count>=rule_count and approved_by is not null) as app_would_approve
 from public.dose_approval_public where ingredient_key='levetiracetam';
