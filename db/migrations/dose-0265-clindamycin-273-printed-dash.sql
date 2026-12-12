-- dose-0265: clindamycin rule 273 excerpt: the label's own dash before the dose.
--
-- The stored excerpt replaced the label's punctuation with a plain hyphen and closed the gap, so
-- "Serious infections —150 to 300 mg" became "serious infections-150 to 300 mg". The figures are the same;
-- the characters were not the label's, and this is the reverse shape of the ibuprofen defect: ASCII written where
-- the document prints a symbol.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set source_quote = $q$Adults: Serious infections —150 to 300 mg every 6 hours.$q$,
       note_en = note_en || $n$ Excerpt restored 2026-12-08 (dose-0265) to the label's printed characters: the earlier copy had replaced the dash before the dose with a hyphen and closed the gap. Figures unchanged.$n$
 where id = 273;

update public.dose_rule
   set review_status = 'approved',
       ingredient_approved_by = 'Moataz Younes',
       ingredient_approved_at = '2026-12-08T08:35:48+02:00'
 where id = 273 and review_status = 'pending';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('clindamycin', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'clindamycin'),
        $note$Rule 273 excerpt restored to the label's printed dash and spacing. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select id, review_status, length(source_quote) as chars from public.dose_rule where id = 273;
select public.dose_check_approval_record();
