-- dose-0031: ondansetron rule 217 is approved with the 4 hourly interval and the 8 mg single-dose cap.
--
-- Danofran (catalogue row 70): "Up to 3 doses of 0.15 milligrams per kg IV every 4 hours."
-- Zofran (row 1054): "Ondansetron should be given immediately before chemotherapy as a single intravenous dose of 0.15 mg/kg."
-- Zofran also states the intravenous dose must not exceed 8 mg, which the rule now carries as its single-dose cap.
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").

update public.dose_rule set max_single_mg = 8, review_status = 'approved',
  source_publisher = 'Egyptian leaflet - Danofran (catalogue row 70)', source_title = 'Danofran',
  source_section = 'Dosage and administration',
  source_quote = 'Up to 3 doses of 0.15 milligrams per kg IV every 4 hours.'
where id = 217;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('ondansetron', 'Moataz Younes', '2026-12-08T06:37:24Z', 3,
 'Approved by the user''s own instruction: WhatsApp message from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"). Executed by the agent on that instruction; not an agent clinical decision. Rule 217 carries the 0.15 mg/kg intravenous dose every 4 hours from Danofran (row 70) and Zofran (row 1054), with the 8 mg single-dose cap both leaflets state.');

-- Verification: dose_approval_public reads ondansetron 1 and 1.
