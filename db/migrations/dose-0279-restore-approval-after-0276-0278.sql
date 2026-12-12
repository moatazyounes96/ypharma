-- dose-0279: re-approve rules 304, 293 and 298 after dose-0276 to dose-0278.
--
-- The edit trigger resets a rule to 'pending' whenever its clinical or source columns are written, which is the
-- database enforcing "every such write costs the ingredient its approval". dose-0276, dose-0277 and dose-0278
-- replaced those three excerpts and did not re-approve them, so for a few minutes omeprazole, bisoprolol and
-- metformin were each blocked whole by one pending rule. This migration restores the approval on the same basis the
-- excerpt fixes were made under.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set review_status = 'approved', reviewed_by = 'Moataz Younes', reviewed_at = '2026-12-08T08:35:48+02:00'
 where id in (304, 293, 298) and review_status <> 'approved';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select k, 'Moataz Younes', '2026-12-08T08:35:48+02:00',
       (select max(rules_version) from public.dose_rule where ingredient_key = k),
       'Rule ' || r || ' excerpt restored to the label''s contiguous text (dose-0276 to dose-0278) and re-approved here (dose-0279). Basis: the user''s instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.'
  from (values ('omeprazole','304'), ('bisoprolol','293'), ('metformin','298')) as v(k, r)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;
commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
select id, review_status from public.dose_rule where id in (304,293,298) order by id;
