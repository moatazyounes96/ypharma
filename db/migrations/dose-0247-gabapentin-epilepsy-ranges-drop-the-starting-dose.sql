-- dose-0247: rules 244, 245 and 246 gabapentin epilepsy, on main's decision of 16:51.
--
-- 245 (3 to 4 years) and 246 (5 to 11 years) each stated a range running from an initiation figure to a
-- maintenance figure: 10 to 40 mg/kg/day and 10 to 35 mg/kg/day. The label states the starting range and the
-- maintenance dose separately:
--   "The starting dose range is 10 mg/kg/day to 15 mg/kg/day, given in three divided doses, and the
--    recommended maintenance dose reached by upward titration over a period of approximately 3 days. The
--    recommended maintenance dose of gabapentin in patients 3 to 4 years of age is 40 mg/kg/day, given in
--    three divided doses. The recommended maintenance dose of gabapentin in patients 5 to 11 years of age is
--    25 mg/kg/day to 35 mg/kg/day, given in three divided doses."
-- So 245 becomes 40 mg/kg/day and 246 becomes 25 to 35 mg/kg/day, and the starting range is recorded in each
-- rule's note, verbatim, so the titration is not lost. The per-kilogram ceilings already in the columns (40 and
-- 35) are the maintenance figures and stay: they sit at the top of the new ranges and cannot clip them.
--
-- 244 (12 years and above) keeps its numbers: 900 mg/day is the label's own starting dose, 300 mg three times a
-- day, and the bottom of the recommended maintenance band. Only its quote changes, because "In controlled
-- clinical trials, the effective dose range was 900 mg/day to 1800 mg/day" is not in the label. The verbatim
-- excerpt is "The starting dose is 300 mg three times a day. The recommended maintenance dose of gabapentin is
-- 300 mg to 600 mg three times a day."
--
-- All three approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set source_quote = 'The starting dose is 300 mg three times a day. The recommended maintenance dose of gabapentin is 300 mg to 600 mg three times a day.'
 where id = 244;

update public.dose_rule
   set mg_per_kg_low = 40,
       mg_per_kg_high = 40,
       note_en = note_en || ' Corrected 2026-12-08: the rule stated 10 to 40 mg/kg/day, which ran from the label''s starting range to its maintenance dose. It now states the maintenance dose only. The label''s titration, verbatim: "The starting dose range is 10 mg/kg/day to 15 mg/kg/day, given in three divided doses, and the recommended maintenance dose reached by upward titration over a period of approximately 3 days."'
 where id = 245;

update public.dose_rule
   set mg_per_kg_low = 25,
       note_en = note_en || ' Corrected 2026-12-08: the rule stated 10 to 35 mg/kg/day, which ran from the label''s starting range to its maintenance dose. It now states the maintenance range only. The label''s titration, verbatim: "The starting dose range is 10 mg/kg/day to 15 mg/kg/day, given in three divided doses, and the recommended maintenance dose reached by upward titration over a period of approximately 3 days."'
 where id = 246;

update public.dose_rule
   set review_status = 'approved',
       ingredient_approved_by = 'Moataz Younes',
       ingredient_approved_at = '2026-12-08T08:35:48+02:00'
 where id in (244, 245, 246) and review_status = 'pending';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('gabapentin', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'gabapentin'),
        $$Approved by the user's own instruction: WhatsApp from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"). Corrections on 244, 245 and 246: 245 went from 10 to 40 mg/kg/day to 40 mg/kg/day, and 246 from 10 to 35 to 25 to 35 mg/kg/day, because both had run from the label's starting range to its maintenance dose; the starting range is now recorded verbatim in each note. 244 keeps 900 to 1,800 mg/day and its quote was replaced with the label's own starting-and-maintenance sentence, which is what the label says instead of the "effective dose range" sentence the rule had carried.$$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select id, mg_per_kg_low as low, mg_per_kg_high as high, max_mg_per_kg_per_day as maxkg, max_single_mg as single,
       max_daily_mg as daily, review_status from public.dose_rule where id in (244,245,246) order by id;
select public.dose_check_approval_record();
