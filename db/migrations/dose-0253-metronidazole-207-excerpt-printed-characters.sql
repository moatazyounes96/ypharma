-- dose-0253: metronidazole rule 207 excerpt: the paediatric row whole, with the label's own thousands separator
--
-- The stored excerpt began mid-cell and stopped before the printed sentence ended, and it wrote 2250 where the label prints 2,250. The rule numbers are untouched; the excerpt now runs from the row label to the end of the row.
-- No clinical number changes: 35 to 50 mg/kg/24 hours in three doses, ceiling 2,250 mg/24 hours and 750 mg/dose.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set source_quote = $q$Pediatric Patients : 35 mg/kg/24 hours to 50 mg/kg/24 hours, divided into three doses, to a maximum dose of 2,250 mg/24 hours (maximum dose 750 mg/dose or 7.5 mL/dose),orally for 10 days.$q$,
       note_en = note_en || $n$ Excerpt replaced 2026-12-08 (dose-0253) with the printed row whole, including the dose in mL and the duration it had cut off.$n$
 where id = 207;

update public.dose_rule
   set review_status = 'approved',
       ingredient_approved_by = 'Moataz Younes',
       ingredient_approved_at = '2026-12-08T08:35:48+02:00'
 where id = 207 and review_status = 'pending';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('metronidazole', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'metronidazole'),
        $note$Rule 207's excerpt replaced with the cited document's own characters; numbers unchanged. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select id, review_status, length(source_quote) as chars from public.dose_rule where id = 207;
select public.dose_check_approval_record();
