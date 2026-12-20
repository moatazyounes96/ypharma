-- dose-0246: rule 243's per-dose ceiling, after dose-0245 moved the range.
--
-- dose-0245 changed the range to 1,800 to 3,600 mg/day but left max_single_mg at 600, which was the per-dose
-- figure for the old 600 mg three times a day maintenance. With the studied range in three divided doses the
-- per-dose range is 600 to 1,200 mg, so the 600 ceiling capped the top of the card at the bottom of the range:
-- the render showed "600 to 600 mg" per dose and "1,800 to 1,800" a day, losing the 3,600 mg/day the label
-- states. The label gives a daily ceiling, not a per-dose one ("efficacy was demonstrated over a range of doses
-- from 1,800 mg/day to 3,600 mg/day"), so the per-dose column is cleared and the 3,600 mg/day daily ceiling
-- stays, which is the same choice dose-0244 made for the ciprofloxacin rows.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set max_single_mg = null,
       note_en = note_en || ' Per-dose ceiling cleared 2026-12-08: it read 600 mg, the per-dose figure of the old maintenance band, which capped the top of the corrected range at its bottom. The label states a daily ceiling of 3,600 mg/day, which is kept.'
 where id = 243;

update public.dose_rule
   set review_status = 'approved',
       ingredient_approved_by = 'Moataz Younes',
       ingredient_approved_at = '2026-12-08T08:35:48+02:00'
 where id = 243 and review_status = 'pending';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('gabapentin', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'gabapentin'),
        $$Approved by the user's own instruction: WhatsApp from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"). Second correction on rule 243 the same day: the per-dose ceiling of 600 mg was cleared after the range moved to 1,800-3,600 mg/day, because it capped the top of the range at its bottom. The daily ceiling of 3,600 mg/day stays.$$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select id, fixed_mg_low as low, fixed_mg_high as high, max_single_mg as single, max_daily_mg as daily, review_status
  from public.dose_rule where id = 243;
select public.dose_check_approval_record();
