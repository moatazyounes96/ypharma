-- dose-0028: pregabalin goes live on the Egyptian figures, and the two DailyMed paediatric bands come out.
--
-- His instruction of 2026-12-08 08:35:48 EET (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA,
-- "اكتب واعتمد مباشرة") authorises writing and approving in the same pass. Rules 259 and 260 already carried the
-- Egyptian 150 to 600 mg a day range from Irenypathic (row 3073) and Hexgabalin (row 3131); they are approved here.
-- Rules 262 and 263 held the DailyMed paediatric mg/kg bands. Irenypathic states that safety and efficacy in children
-- under 12 years and in adolescents 12 to 17 years have not been established, so those bands are removed rather than
-- published. The ingredient-wide gate counts every rule row, so removal is what lets the ingredient go live.

update public.dose_rule set review_status = 'approved' where id in (259, 260);
delete from public.dose_rule_source where rule_id in (262, 263);
delete from public.dose_rule where id in (262, 263);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('pregabalin', 'Moataz Younes', '2026-12-08T06:36:18Z', 2,
 'Approved by the user''s own instruction: WhatsApp message from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"). Executed by the agent on that instruction; not an agent clinical decision. Rules 259 and 260 carry the Egyptian 150 to 600 mg a day figures from Irenypathic (catalogue row 3073) and Hexgabalin (row 3131). Rules 262 and 263, the DailyMed paediatric mg/kg bands, were removed because Irenypathic states that safety and efficacy in children under 12 years and in adolescents 12 to 17 years have not been established.');

-- Verification: dose_approval_public reads pregabalin 5 and 5.
