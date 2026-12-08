-- dose-0208: the amoxicillin and amoxicillin with clavulanate injection rules, from EU SmPCs.
--
-- No Egyptian leaflet exists for either injection form. AMOFLUXIN EDA 29220 is amoxicillin with
-- flucloxacillin, a different product, and there is no amoxicillin with clavulanate injection leaflet
-- in the folder. Under main's ruling of 15:08 a label for the same form and route is the right record,
-- so both rules rest on two independent SmPCs from two manufacturers, and the notes say plainly that
-- the gap is in the Egyptian source.
--
-- Amoxicillin: Wockhardt UK, Amoxicillin 1g Powder for Solution for Injection, section 4.2, and
-- Panpharma UK, Amoxicillin 1g powder for solution for injection/infusion, section 4.2, both state for
-- adults and children 40 kg or more: "750 mg to 2 g every 8 hours, or 2 g every 12 hours, maximum of
-- 12 g/day".
--
-- Amoxicillin with clavulanate: Sandoz, Co-Amoxiclav 1000 mg/200 mg Powder for Solution for
-- Injection/Infusion, section 4.2: "For treatment of infections as indicated in section 4.1: 1000 mg/
-- 200 mg every 8 hours", and Esteve, Co-amoxiclav 1000/200 mg, section 4.2: "Co-amoxiclav 1000 mg/200
-- mg every 8 hours."
begin;

insert into public.dose_rule
 (id, ingredient_key, ingredient_label, route, indication, population, per,
  fixed_mg_low, fixed_mg_high, interval_hours, max_daily_mg,
  freq_en, note_en, source_publisher, source_title, source_section, source_quote,
  review_status, reviewed_by, rule_scope, required_ingredient_count, dose_basis,
  form_filter, dose_unit, indication_key)
values
 (419, 'amoxicillin', 'Amoxicillin', 'injection', 'Severe infections of the ear, nose and throat, acute exacerbations of chronic bronchitis, community acquired pneumonia, acute cystitis, acute pyelonephritis, severe dental abscess with spreading cellulitis, prosthetic joint infections', 'adult', 'dose',
  750, 2000, 8, 12000,
  '750 mg to 2 g every 8 hours, or 2 g every 12 hours, maximum of 12 g a day, for adults and children of 40 kg or more.',
  'Adults and children 40 kg or more. No Egyptian leaflet exists for this form; the only Egyptian amoxicillin injection leaflet in the folder is AMOFLUXIN EDA 29220, which is amoxicillin with flucloxacillin, a different product, so this rule rests on the EU SmPCs named below. It states the general regimen only: the same SmPCs give higher or different regimens for endocarditis and bacterial meningitis (1 to 2 g every 4 to 6 hours), late Lyme disease (2 g every 8 hours), bacteraemia (1 to 2 g every 4, 6 or 8 hours) and endocarditis prophylaxis (2 g as a single dose), none of which this rule states. Intramuscular use is capped at 4 g a day and 1 g as a single dose.',
  'SmPC - Amoxicillin 1g Powder for Solution for Injection (Wockhardt UK Ltd), emc product 8740', 'Amoxicillin 1g Powder for Solution for Injection', '4.2 Posology and method of administration',
  'Adults and children 40 kg or more: 750 mg to 2 g every 8 hours, or 2 g every 12 hours, maximum of 12 g/day.',
  'approved', 'Moataz Younes (via main 2026-12-08 15:08 EET: "amoxicillin for injection has one, amoxicillin with clavulanate for injection has one ... Each rule names the label it rests on, and the note records that no Egyptian leaflet exists for that form", under the standing rule-writing delegation "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET); single documented label exception - no Egyptian leaflet exists for the injection form', 'single', 1, 'per_dose', 'injection', 'mg', 'bacterial_infection'),
 (420, 'amoxicillin_clavulanate', 'Amoxicillin with clavulanic acid', 'injection', 'Infections where parenteral therapy is required, and surgical prophylaxis', 'adult', 'dose',
  1000, 1000, 8, 3000,
  '1000 mg amoxicillin with 200 mg clavulanic acid every 8 hours, for adults and children of 40 kg or more. Doses are stated as the amoxicillin with clavulanic acid content.',
  'Adults and children 40 kg or more, dose of the amoxicillin component. No Egyptian leaflet exists for this form, so this rule rests on the two EU SmPCs named below and says so. It states the treatment regimen only: surgical prophylaxis is 1000/200 mg to 2000/200 mg at induction of anaesthesia with up to three 1000/200 mg doses in 24 hours, children from 3 months are dosed by weight at 25 mg with 5 mg per kg every 8 hours, and the SmPCs give a separate renal impairment schedule, none of which this rule states.',
  'SmPC - Co-Amoxiclav 1000 mg/200 mg Powder for Solution for Injection/Infusion (Sandoz Limited), emc product 7211', 'Co-Amoxiclav 1000 mg/200 mg Powder for Solution for Injection/Infusion', '4.2 Posology and method of administration',
  'Adults and children 40 kg or more: for treatment of infections as indicated in section 4.1: 1000 mg/200 mg every 8 hours.',
  'approved', 'Moataz Younes (via main 2026-12-08 15:08 EET: "amoxicillin for injection has one, amoxicillin with clavulanate for injection has one ... Each rule names the label it rests on, and the note records that no Egyptian leaflet exists for that form", under the standing rule-writing delegation "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET); single documented label exception - no Egyptian leaflet exists for the injection form', 'combination', 2, 'per_dose', 'injection', 'mg', 'bacterial_infection')
on conflict (id) do nothing;

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by, source_type, setid, url)
values
 (419, 'SmPC - Amoxicillin 1g Powder for Solution for Injection (Wockhardt UK Ltd), emc product 8740', 'Amoxicillin 1g Powder for Solution for Injection', '4.2 Posology and method of administration',
  'Adults and children 40 kg or more: 750 mg to 2 g every 8 hours, or 2 g every 12 hours, maximum of 12 g/day.',
  '750 mg to 2 g every 8 hours or 2 g every 12 hours, maximum 12 g a day, adults 40 kg or more', true, 'read from the SmPC, no Egyptian leaflet exists for this form', 'leaflet_document', null, 'https://www.medicines.org.uk/emc/product/8740/smpc'),
 (419, 'SmPC - Amoxicillin 1g powder for solution for injection/infusion (Panpharma UK Ltd), emc product 102596', 'Amoxicillin 1g powder for solution for injection/infusion', '4.2 Posology and method of administration',
  'Adults and children 40 kg or more: 750 mg to 2 g every 8 hours, or 2 g every 12 hours, maximum of 12 g/day.',
  'same regimen from a second manufacturer', true, 'second independent SmPC, agrees with the first', 'leaflet_document', null, 'https://www.medicines.org.uk/emc/product/102596/smpc'),
 (420, 'SmPC - Co-Amoxiclav 1000 mg/200 mg Powder for Solution for Injection/Infusion (Sandoz Limited), emc product 7211', 'Co-Amoxiclav 1000 mg/200 mg Powder for Solution for Injection/Infusion', '4.2 Posology and method of administration',
  'Adults and children 40 kg or more: for treatment of infections as indicated in section 4.1: 1000 mg/200 mg every 8 hours.',
  '1000 mg/200 mg every 8 hours, adults 40 kg or more', true, 'read from the SmPC, no Egyptian leaflet exists for this form', 'leaflet_document', null, 'https://www.medicines.org.uk/emc/product/7211/smpc'),
 (420, 'SmPC - Co-amoxiclav 1000/200 mg powder for solution for injection/infusion vials (Esteve Pharmaceuticals), emc product 8753', 'Co-amoxiclav 1000/200 mg powder for solution for injection/infusion', '4.2 Posology and method of administration',
  'Adults and children 40 kg or more: Co-amoxiclav 1000 mg/200 mg every 8 hours.',
  'same regimen from a second manufacturer', true, 'second independent SmPC, agrees with the first', 'leaflet_document', null, 'https://www.medicines.org.uk/emc/product/8753/smpc')

on conflict do nothing;

commit;

select id, ingredient_key, form_filter, fixed_mg_low, fixed_mg_high, interval_hours, review_status, indication_key from public.dose_rule where id in (419,420);
select ingredient_key, rule_count, approved_count, approved_by is not null as has_approver,
  (approved_count>0 and approved_count>=rule_count and approved_by is not null) as app_would_approve
 from public.dose_approval_public where ingredient_key in ('amoxicillin','amoxicillin_clavulanate') order by 1;
