-- dose-0254: gabapentin rule 243 excerpt: the printed sentence, character for character
--
-- The stored excerpt dropped the label's thousands separators and lowercased its opening word, so it was not the printed characters. The numbers are the same numbers.
-- No clinical number changes: 1,800 to 3,600 mg/day.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set source_quote = $q$In clinical studies, efficacy was demonstrated over a range of doses from 1,800 mg/day to 3,600 mg/day with comparable effects across the dose range; however, in these clinical studies, the additional benefit of using doses greater than 1,800 mg/day was not demonstrated.$q$,
       note_en = note_en || $n$ Excerpt replaced 2026-12-08 (dose-0254) with the printed sentence character for character; the earlier copy had dropped the thousands separators and lowercased the first word.$n$
 where id = 243;

update public.dose_rule
   set review_status = 'approved',
       ingredient_approved_by = 'Moataz Younes',
       ingredient_approved_at = '2026-12-08T08:35:48+02:00'
 where id = 243 and review_status = 'pending';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('gabapentin', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'gabapentin'),
        $note$Rule 243's excerpt replaced with the cited document's own characters; numbers unchanged. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select id, review_status, length(source_quote) as chars from public.dose_rule where id = 243;
select public.dose_check_approval_record();
