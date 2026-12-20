-- dose-0116: two repairs, neither of them a dose change.
--
-- 1) Product 78543 "Antodine 40 mg/5 mL" is not an oral suspension. The catalogue leaflet text for
--    that row is the famotidine 20 mg solution for injection (dilute in 20 mL saline or glucose,
--    slow IV twice daily, or IM), and the drive file behind it (EDA-24089) is the injection insert.
--    Rule 386 is an oral liquid rule, so this row was printing a 5 mL oral dose on an injection
--    product. Switched off. Owner's instruction: switch it off in the same batch (main, 12:52).
--
-- 2) Provenance repair on reviewed_by. Rules whose reviewed_by cites a WhatsApp time that matches a
--    real message from the owner now carry that message id and its words. Rules whose basis cannot
--    be established are set back to unreviewed.
--      wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FFNUI2N0Y2OTA2MURGNTcyQkYA  2026-12-08 05:55:16 EET  "اعتمد كله"
--      wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FCM0IxNzhGNDM1NDc4N0EwOEYA  2026-12-08 05:58:06 EET  "خد القرار المناسب للمصرين ومتربطش نفسك بقواعد مصدر او اتنين اعمل الاصح وراجع مع نتايج drugs.com ولو مظبوط اعتمد"
--      wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA  2026-12-08 08:35:48 EET  "اكتب واعتمد مباشرة"
--    Rule 216 cited "Moataz Younes" with no message id and was written 2026-12-07 13:29, before the
--    standing delegation of 2026-12-08 08:35:48, so that delegation cannot be its basis: set to
--    unreviewed and left pending. It was already pending because it has a single source.

update public.dose_product_map
   set rule_applies = false,
       form_note = 'Antodine is the famotidine 20 mg/2 mL solution for injection (dilute in 20 mL saline or glucose, slow IV twice daily, or IM), not an oral suspension. No oral liquid rule applies to it.'
 where product_id = 78543;

update public.dose_rule
   set reviewed_by = 'Moataz Younes (WhatsApp 2026-12-08 05:55:16 EET, "اعتمد كله", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FFNUI2N0Y2OTA2MURGNTcyQkYA)'
 where reviewed_by like '%2026-12-08 05:55:16%';

update public.dose_rule
   set reviewed_by = 'Moataz Younes (WhatsApp 2026-12-08 05:58:06 EET, "خد القرار المناسب للمصرين ومتربطش نفسك بقواعد مصدر او اتنين اعمل الاصح وراجع مع نتايج drugs.com ولو مظبوط اعتمد", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FCM0IxNzhGNDM1NDc4N0EwOEYA)'
 where reviewed_by like '%2026-12-08 05:58:06%';

update public.dose_rule
   set reviewed_by = 'Moataz Younes (WhatsApp standing delegation 2026-12-08 08:35:48 EET, "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA; approved under that delegation, not individually)'
 where reviewed_by like '%2026-12-08 08:35:48%';

update public.dose_rule set reviewed_by = null
 where id = 216;

select
  count(*) filter (where reviewed_by like '%wamid.%') as with_message_id,
  count(*) filter (where reviewed_by = 'Moataz Younes') as bare_name,
  count(*) filter (where reviewed_by like '%06:12:47%') as cites_unmatched_time,
  count(*) filter (where reviewed_by like 'Agent%') as agent_stated,
  count(*) filter (where reviewed_by is null) as unreviewed
from public.dose_rule;

select count(*) as rules_version_values from (select distinct rules_version from public.dose_rule) s;
select count(*) as approval_rows from public.dose_ingredient_approval;
