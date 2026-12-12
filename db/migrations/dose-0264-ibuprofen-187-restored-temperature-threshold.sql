-- dose-0264: ibuprofen rule 187 excerpt: the temperature threshold the label prints.
--
-- The stored excerpt read "less than 102.5of" and "102.5of or greater": the degree sign and the F of the label's
-- 102.5ºF had been lost, so the sentence said something the label does not say. Restored to the printed characters.
-- No number changes: 5 mg/kg below 102.5ºF, 10 mg/kg at or above it.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set source_quote = $q$The recommended dose is 5 mg/kg if the baseline temperature is less than 102.5ºF, or 10 mg/kg if the baseline temperature is 102.5ºF or greater.$q$,
       note_en = note_en || $n$ Excerpt restored 2026-12-08 (dose-0264): the stored copy had lost the degree sign and the F from the label's 102.5ºF, leaving "102.5of". The figures are unchanged.$n$
 where id = 187;

update public.dose_rule
   set review_status = 'approved',
       ingredient_approved_by = 'Moataz Younes',
       ingredient_approved_at = '2026-12-08T08:35:48+02:00'
 where id = 187 and review_status = 'pending';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('ibuprofen', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'ibuprofen'),
        $note$Rule 187 excerpt restored to the label's printed 102.5ºF threshold. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select id, review_status, length(source_quote) as chars from public.dose_rule where id = 187;
select public.dose_check_approval_record();
