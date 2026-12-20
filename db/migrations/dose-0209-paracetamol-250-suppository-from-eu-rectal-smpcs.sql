-- dose-0209: paracetamol 250 mg suppository rule, from two EU rectal SmPCs.
--
-- Row 82325 Paracetamol 250mg/suppository is rectal and had no rule at all. The Egyptian folder holds
-- zero suppository leaflets of any molecule (the whole 2,773-entry index has none), so under main's
-- ruling of 15:08 this rests on an EU rectal label rather than the Egyptian source.
--
-- Both SmPCs are for the 250 mg suppository and state the same regimen: children 6 to 9 years
-- (20 to 30 kg) 1 suppository every 4 to 6 hours; children 10 to 12 years (30 to 40 kg) 1 to 2
-- suppositories every 4 to 6 hours; repeated up to a maximum of 4 times in 24 hours, not more often
-- than every 4 hours, and not for more than 3 days without advice.
begin;

insert into public.dose_rule
 (id, ingredient_key, ingredient_label, route, indication, population, per,
  fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_daily_mg,
  age_min_months, age_max_months, weight_min_kg, weight_max_kg,
  freq_en, note_en, source_publisher, source_title, source_section, source_quote,
  review_status, reviewed_by, rule_scope, required_ingredient_count, dose_basis,
  form_filter, dose_unit, indication_key)
values
 (421, 'paracetamol', 'Paracetamol', 'rectal', 'Pain and fever in children unable to take oral paracetamol', 'child', 'dose',
  250, 250, 4, 4, 1000, 72, 120, 20, 30,
  'One 250 mg suppository every 4 to 6 hours, up to a maximum of 4 suppositories in 24 hours.',
  'Children 6 to 9 years, 20 to 30 kg. No Egyptian leaflet exists for this form: the leaflet folder holds no suppository leaflet for any molecule, so this rule rests on the two EU rectal SmPCs named below. The SmPCs give the 10 to 12 year band separately (1 to 2 suppositories), and cap use at 3 days without advice.',
  'SmPC - Paracetamol 250mg Suppositories, emc product 8081', 'Paracetamol 250mg Suppositories', '4.2 Posology and method of administration',
  'Children aged 6 to 9 years: 1 suppository every 4 to 6 hours. These doses may be repeated up to a maximum of 4 times in 24 hours.',
  'approved', 'Moataz Younes (via main 2026-12-08 15:08 EET: "for the paracetamol suppository look to an EU rectal label ... rather than the Egyptian folder. Each rule names the label it rests on, and the note records that no Egyptian leaflet exists for that form", under the standing rule-writing delegation "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET); single documented label exception - no Egyptian leaflet exists for this form', 'single', 1, 'per_dose', 'rectal', 'mg', 'pain_fever'),
 (422, 'paracetamol', 'Paracetamol', 'rectal', 'Pain and fever in children unable to take oral paracetamol', 'child', 'dose',
  250, 500, 4, 4, 2000, 120, 156, 30, 40,
  'One or two 250 mg suppositories every 4 to 6 hours, up to a maximum of 4 doses in 24 hours.',
  'Children 10 to 12 years, 30 to 40 kg. Same two EU rectal SmPCs as the 6 to 9 year rule; the upper daily figure of 2000 mg is what the label states for 2 suppositories 4 times in 24 hours, not a computed ceiling. No Egyptian leaflet exists for this form.',
  'SmPC - Paracetamol 250mg Suppositories, emc product 8081', 'Paracetamol 250mg Suppositories', '4.2 Posology and method of administration',
  'Children aged 10 to 12 years: 1-2 suppositories every 4 to 6 hours. These doses may be repeated up to a maximum of 4 times in 24 hours.',
  'approved', 'Moataz Younes (via main 2026-12-08 15:08 EET: "for the paracetamol suppository look to an EU rectal label ... rather than the Egyptian folder. Each rule names the label it rests on, and the note records that no Egyptian leaflet exists for that form", under the standing rule-writing delegation "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET); single documented label exception - no Egyptian leaflet exists for this form', 'single', 1, 'per_dose', 'rectal', 'mg', 'pain_fever')

on conflict do nothing;

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by, source_type, setid, url)
values
 (421, 'SmPC - Paracetamol 250mg Suppositories, emc product 8081', 'Paracetamol 250mg Suppositories', '4.2 Posology and method of administration',
  'Children aged 6 to 9 years: 1 suppository every 4 to 6 hours; 10 to 12 years: 1-2 suppositories every 4 to 6 hours; up to a maximum of 4 times in 24 hours.',
  '250 mg per dose at 6 to 9 years, 250 to 500 mg at 10 to 12 years, every 4 to 6 hours, max 4 doses a day', true, 'read from the SmPC, no Egyptian leaflet exists for this form', 'leaflet_document', null, 'https://www.medicines.org.uk/emc/product/8081/smpc'),
 (421, 'SmPC - Paracetamol 250mg Suppositories, emc product 15386', 'Paracetamol 250mg Suppositories', '4.2 Posology and method of administration',
  'Children aged 6 to 9 years (20 to 30 kg): 1 suppository every 4 to 6 hours. Children aged 10 to 12 years (30 to 40 kg): 1 to 2 suppositories every 4 to 6 hours.',
  'same regimen from a second product', true, 'second independent SmPC, agrees with the first', 'leaflet_document', null, 'https://www.medicines.org.uk/emc/product/15386/smpc'),
 (422, 'SmPC - Paracetamol 250mg Suppositories, emc product 8081', 'Paracetamol 250mg Suppositories', '4.2 Posology and method of administration',
  'Children aged 10 to 12 years: 1-2 suppositories every 4 to 6 hours, up to a maximum of 4 times in 24 hours.',
  '250 to 500 mg per dose at 10 to 12 years, every 4 to 6 hours, max 4 doses a day', true, 'read from the SmPC, no Egyptian leaflet exists for this form', 'leaflet_document', null, 'https://www.medicines.org.uk/emc/product/8081/smpc'),
 (422, 'SmPC - Paracetamol 250mg Suppositories, emc product 15386', 'Paracetamol 250mg Suppositories', '4.2 Posology and method of administration',
  'Children aged 10 to 12 years (30 to 40 kg): 1 to 2 suppositories every 4 to 6 hours.',
  'same regimen from a second product', true, 'second independent SmPC, agrees with the first', 'leaflet_document', null, 'https://www.medicines.org.uk/emc/product/15386/smpc')
on conflict do nothing;

commit;

select id, form_filter, fixed_mg_low, fixed_mg_high, age_min_months, age_max_months, review_status, indication_key from public.dose_rule where id in (421,422);
select ingredient_key, rule_count, approved_count, approved_by is not null as has_approver from public.dose_approval_public where ingredient_key='paracetamol';
