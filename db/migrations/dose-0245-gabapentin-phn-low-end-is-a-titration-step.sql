-- dose-0245: rule 243 gabapentin postherpetic neuralgia, on main's decision of 16:48.
--
-- The rule stated 900 to 3,600 mg/day. The cited label never states that as a range: 900 mg/day is the
-- Day 3 titration step ("on Day 3 as 900 mg/day (300 mg three times a day)") and 1,800 to 3,600 mg/day is
-- the range in which efficacy was studied ("efficacy was demonstrated over a range of doses from 1,800
-- mg/day to 3,600 mg/day ... the additional benefit of using doses greater than 1,800 mg/day was not
-- demonstrated"). A card reading 900 to 3,600 therefore tells a prescriber that 900 mg/day is a therapeutic
-- dose for this indication, which the label does not support.
--
-- The range becomes 1,800 to 3,600 mg/day. The titration is kept in the note, verbatim from the label, so a
-- prescriber can still see how a patient reaches the dose. source_quote becomes the studied-range sentence,
-- verbatim and contiguous in the document.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA), with the before and after figures and
-- the deciding sentences in the approval note. This is the same transaction shape as dose-0244.
begin;

update public.dose_rule
   set fixed_mg_low = 1800,
       fixed_mg_high = 3600,
       source_quote = 'In clinical studies, efficacy was demonstrated over a range of doses from 1,800 mg/day to 3,600 mg/day with comparable effects across the dose range; however, in these clinical studies, the additional benefit of using doses greater than 1,800 mg/day was not demonstrated.',
       note_en = note_en || ' Corrected 2026-12-08: the range read 900 to 3,600 mg/day, but 900 mg/day is the Day 3 titration step, not a therapeutic dose, and the label states that the additional benefit above 1,800 mg/day was not demonstrated. The label''s titration, verbatim: "In adults with postherpetic neuralgia, gabapentin may be initiated on Day 1 as a single 300 mg dose, on Day 2 as 600 mg/day (300 mg two times a day), and on Day 3 as 900 mg/day (300 mg three times a day). The dose can subsequently be titrated up as needed for pain relief to a dose of 1,800 mg/day (600 mg three times a day)." The range is now the studied range, 1,800 to 3,600 mg/day.'
 where id = 243;

update public.dose_rule
   set review_status = 'approved',
       ingredient_approved_by = 'Moataz Younes',
       ingredient_approved_at = '2026-12-08T08:35:48+02:00'
 where id = 243 and review_status = 'pending';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('gabapentin', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'gabapentin'),
        $$Approved by the user's own instruction: WhatsApp from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"). Re-granted after a content correction on rule 243 (postherpetic neuralgia): the range was 900 to 3,600 mg/day and is now 1,800 to 3,600 mg/day. The label states 900 mg/day as the Day 3 titration step and that the additional benefit above 1,800 mg/day was not demonstrated. The titration is recorded in the rule note, verbatim.$$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select id, ingredient_key, indication_key, fixed_mg_low as low, fixed_mg_high as high, max_daily_mg as maxday, review_status,
       left(source_quote, 90) as quote
  from public.dose_rule where id = 243;

select public.dose_check_approval_record();
