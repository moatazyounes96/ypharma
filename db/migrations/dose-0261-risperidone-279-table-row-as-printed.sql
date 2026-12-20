-- dose-0261: risperidone rule 279 excerpt: the label's table row as printed.
--
-- The stored excerpt was the row's cells retyped: lowercased, the spaces inside the section references
-- collapsed from "( 2.2 )" to "( 2.2)", and the row label's own hyphenation changed. The numbers are the same
-- numbers; the characters were not the label's.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set source_quote = $q$Schizophrenia: adults ( 2.1 ) 2 mg 1 to 2 mg 4 to 8 mg 4 to 16 mg$q$,
       note_en = note_en || $n$ Excerpt replaced 2026-12-08 (dose-0261) with the table row as the label prints it; the earlier copy had lowercased it and collapsed the spacing inside its section reference. Numbers unchanged.$n$
 where id = 279;

update public.dose_rule
   set review_status = 'approved',
       ingredient_approved_by = 'Moataz Younes',
       ingredient_approved_at = '2026-12-08T08:35:48+02:00'
 where id = 279 and review_status = 'pending';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('risperidone', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'risperidone'),
        $note$Rule 279 excerpt replaced with the label's printed table row. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select id, review_status, length(source_quote) as chars from public.dose_rule where id = 279;
select public.dose_check_approval_record();
