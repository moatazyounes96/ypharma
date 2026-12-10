-- dose-0032: both dexamethasone rules are approved on Egyptian leaflets.
--
-- Rule 314, the 0.75 to 9 mg a day starting range: Deltasone (catalogue row 2078) "The starting dose ranges from 0.75
-- to 9 mg a day depending on the disease treated", Dexaphen (row 1177) "For reference, the dexamethasone dose range is
-- 0.75 mg to 9 mg per day for adults", Phenadone (row 2343) "Dexamethasone dose range for adults is 0.75 mg to 9 mg a
-- day." Rule 315, the 30 mg multiple sclerosis flare course: Deltasone (row 2078) with its retained DailyMed row.
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
values
 (314, 'Egyptian leaflet - Dexaphen (catalogue row 1177)', 'Dexaphen', 'Dosage and administration',
  'For reference, the dexamethasone dose range is 0.75 mg to 9 mg per day for adults', '0.75 to 9 mg a day', true, 'not_approved'),
 (314, 'Egyptian leaflet - Phenadone (catalogue row 2343)', 'Phenadone', 'Dosage and administration',
  'Dexamethasone dose range for adults is 0.75 mg to 9 mg a day.', '0.75 to 9 mg a day', true, 'not_approved')
on conflict do nothing;

update public.dose_rule set review_status = 'approved' where id in (314, 315);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('dexamethasone', 'Moataz Younes', '2026-12-08T06:38:58Z', 3,
 'Approved by the user''s own instruction: WhatsApp message from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"). Executed by the agent on that instruction; not an agent clinical decision. Rule 314 carries the 0.75 to 9 mg a day starting range stated by Deltasone (row 2078), Dexaphen (row 1177) and Phenadone (row 2343). Rule 315 carries the 30 mg a day multiple sclerosis flare regimen from Deltasone (row 2078) with its retained DailyMed row.');

-- Verification: dose_approval_public reads dexamethasone 2 and 2.
