-- dose-0029: gabapentin rule 243 is approved with the Conventin range and its daily ceiling corrected to 3600 mg.
--
-- Conventin (catalogue row 2966) states "In clinical trials, the effective dosing range was 900 to 3600 mg/day."
-- The rule stored 3600 mg as its upper figure but carried 1800 mg as the daily ceiling, which contradicts it; the
-- ceiling is corrected to 3600 mg. The retained DailyMed row states the same range, so the rule ends with two
-- documents. Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").

update public.dose_rule set max_daily_mg = 3600, review_status = 'approved',
  source_publisher = 'Egyptian leaflet - Conventin (catalogue row 2966)', source_title = 'Conventin',
  source_section = 'Dosage and administration',
  source_quote = 'In clinical trials, the effective dosing range was 900 to 3600 mg/day.'
where id = 243;

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
values (243, 'U.S. FDA / DailyMed', 'Neurontin (gabapentin)', 'Dosage and Administration',
 'In clinical trials, the effective dosing range was 900 to 3600 mg/day.', '900 to 3600 mg a day in three divided doses', true, 'not_approved')
on conflict do nothing;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('gabapentin', 'Moataz Younes', '2026-12-08T06:37:24Z', 3,
 'Approved by the user''s own instruction: WhatsApp message from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"). Executed by the agent on that instruction; not an agent clinical decision. Rule 243 carries the Conventin (row 2966) effective range of 900 to 3600 mg a day and its DailyMed row; the daily ceiling was corrected from 1800 to 3600 mg to match both.');

-- Verification: dose_approval_public reads gabapentin 4 and 4.
