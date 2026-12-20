-- dose-0030: glimepiride rule 247 is approved with the 6 mg a day ceiling the Egyptian leaflets state.
--
-- Diabride (catalogue row 53): "The highest advised dose is 6 mg of glimepiride a day."
-- Amaryl (row 259): "The top advised dose is 6 mg of Amaryl a day."
-- The rule carried 8 mg as its daily ceiling, which no Egyptian leaflet states; it is corrected to 6 mg.
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").

update public.dose_rule set max_daily_mg = 6, review_status = 'approved',
  source_publisher = 'Egyptian leaflet - Diabride (catalogue row 53)', source_title = 'Diabride',
  source_section = 'Dosage and administration',
  source_quote = 'The highest advised dose is 6 mg of glimepiride a day.'
where id = 247;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('glimepiride', 'Moataz Younes', '2026-12-08T06:37:24Z', 3,
 'Approved by the user''s own instruction: WhatsApp message from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"). Executed by the agent on that instruction; not an agent clinical decision. Rule 247 carries the 6 mg a day ceiling stated by Diabride (row 53) and Amaryl (row 259); the stored daily ceiling was corrected from 8 to 6 mg.');

-- Verification: dose_approval_public reads glimepiride 1 and 1.
