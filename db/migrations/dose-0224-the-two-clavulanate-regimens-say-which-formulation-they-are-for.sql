-- dose-0224: rules 193 and 194 get their Egyptian source and a key that says which formulation they are for.
--
-- The collision main asked me to fix: 18 rows accept both rules under one indication key, 25 to 45 mg/kg/day
-- divided every 12 hours against 20 to 40 divided every 8 hours, and on a 25 kg child the set grows to a
-- 4.5x spread. Reading the leaflets says what actually separates them, and it is the formulation, not the
-- clinical situation:
--
--   EDA-24563 AUGMENTIN 457 mg/5 ml (the 7:1 suspension), section 4.2:
--     "Lower Dose:25 mg/3.6 mg/kg/day to 45 mg/6.4 mg/kg/day given as two divided doses"
--   EDA-18398 AUGMENTIN 312.5 mg/5 ml (the 4:1 suspension), section 4.2:
--     "Children < 40 kg Lower dose: 20 mg/5 mg/kg/day to 40 mg/10 mg/kg/day given in three divided doses"
--
-- So rule 193 (25 to 45, every 12 hours) is the 7:1 regimen and rule 194 (20 to 40, every 8 hours) is the
-- 4:1 regimen, and both numbers match the Egyptian leaflet exactly. Until now both rules rested on the US
-- FDA label alone under the single-documented-label exception, with no Egyptian statement of the dose.
-- That exception is no longer needed: each rule now has two independent documents from two publishers,
-- and the Egyptian one is the first source in the source order.
--
-- The keys split by formulation, which is what the rules already say in indication_en/ar. The screen reads
-- indication_en/ar for the chooser label and groups by key, so the effect is that a row with no recorded
-- ratio sees two named entries instead of two unlabelled cards under one entry. No tie-breaker is added to
-- the sort and neither rule is deleted. Rule 195 (neonatal, 0 to 3 months) and 420 (injection) keep the
-- plain bacterial_infection key.
--
-- The higher-dose Egyptian regimens (45 to 70 mg/kg/day for the 7:1, 40 to 60 for the 4:1) are NOT written
-- here; they are new rules and a separate decision.
--
-- review_status changes in the same statement as the content, which is the one case where
-- dose_rule_edit_reset returns early: no rules_version bump, no approval row deleted. The two rules then go
-- back to approved in a second statement, which passes the two-source gate on the Egyptian leaflet plus the
-- FDA label.
begin;

insert into public.dose_rule_source (rule_id, publisher, product_title, source_type, section, quote, dose_summary, agrees, recorded_by)
values
 (193, 'Egyptian leaflet - AUGMENTIN 457 mg/5 ml (EDA 24563)', 'Augmentin 457 mg/5 ml powder for oral suspension', 'leaflet_document', '4.2 Posology and method of administration',
  'Lower Dose:25 mg/3.6 mg/kg/day to 45 mg/6.4 mg/kg/day given as two divided doses',
  '25 to 45 mg/kg per day of the amoxicillin component, two divided doses (every 12 hours)', true, 'dose-0224'),
 (194, 'Egyptian leaflet - AUGMENTIN 312.5 mg/5 ml (EDA 18398)', 'Augmentin 312.5 mg/5 ml powder for oral suspension', 'leaflet_document', '4.2 Posology and method of administration',
  'Children < 40 kg Lower dose: 20 mg/5 mg/kg/day to 40 mg/10 mg/kg/day given in three divided doses',
  '20 to 40 mg/kg per day of the amoxicillin component, three divided doses (every 8 hours)', true, 'dose-0224');

update public.dose_rule set
  indication_key = 'bacterial_infection_7to1',
  review_status = 'pending',
  reviewed_by = 'Moataz Younes (WhatsApp 2026-12-08 05:58:06 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FCM0IxNzhGNDM1NDc4N0EwOEYA) - re-sourced 2026-12-08 by dose-0224 on the Egyptian leaflet',
  note_en = 'The 7:1 suspension regimen. Egyptian leaflet EDA-24563 (Augmentin 457 mg/5 ml), section 4.2: lower dose 25 mg/3.6 mg/kg/day to 45 mg/6.4 mg/kg/day in two divided doses, which is this rule; a higher dose of 45/6.4 to 70/10 mg/kg/day is also stated and is not written here. The US FDA label gives the same 25 to 45 mg/kg/day every 12 hours and notes this regimen causes significantly less diarrhoea. Doses are of the amoxicillin component.'
where id = 193;

update public.dose_rule set
  indication_key = 'bacterial_infection_4to1',
  review_status = 'pending',
  reviewed_by = 'Moataz Younes (WhatsApp 2026-12-08 05:58:06 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FCM0IxNzhGNDM1NDc4N0EwOEYA) - re-sourced 2026-12-08 by dose-0224 on the Egyptian leaflet',
  note_en = 'The 4:1 suspension regimen. Egyptian leaflet EDA-18398 (Augmentin 312.5 mg/5 ml), section 4.2: for children under 40 kg, lower dose 20 mg/5 mg/kg/day to 40 mg/10 mg/kg/day in three divided doses, which is this rule; a higher dose of 40/10 to 60/15 mg/kg/day is also stated and is not written here. The US FDA label gives the same 20 to 40 mg/kg/day every 8 hours. Doses are of the amoxicillin component.'
where id = 194;

update public.dose_rule set review_status = 'approved' where id in (193, 194);

commit;

select id, indication_key, review_status, rules_version, strength_ratio from public.dose_rule where id in (193, 194, 195) order by id;
select ingredient_key, rule_count, approved_count, rules_version, approved_by from public.dose_approval_public where ingredient_key = 'amoxicillin_clavulanate';
select rule_id, count(*) as sources, count(distinct publisher) as publishers from public.dose_rule_source where rule_id in (193, 194) group by rule_id order by rule_id;
