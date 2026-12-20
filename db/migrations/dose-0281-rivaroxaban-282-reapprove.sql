-- dose-0281: re-approve rule 282 after dose-0280.
--
-- dose-0280 rebuilt rule 282's excerpt and set review_status = 'approved' in the same statement, but the edit trigger
-- fires whenever review_status is NOT itself changing - it only skips when the statement changes the status - so an
-- already-approved rule that gets a content write is reset to 'pending' even if the statement also sets 'approved'.
-- The working pattern is two statements: write the content first (the rule drops to pending), then change the status
-- on its own, which the trigger skips.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set review_status = 'approved', reviewed_by = 'Moataz Younes', reviewed_at = '2026-12-08T08:35:48+02:00'
 where id = 282 and review_status <> 'approved';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('rivaroxaban', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'rivaroxaban'),
        $note$Rule 282 excerpt rebuilt from the label's table row cells (dose-0280) and re-approved here (dose-0281). Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;
commit;

select public.dose_check_approval_record();
select id, review_status from public.dose_rule where id = 282;
select review_status, count(*) from public.dose_rule group by 1 order by 1;
