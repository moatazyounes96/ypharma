-- dose-0272: rule 305's excerpt restored to the label's own characters.
--
-- The excerpt had been retyped from the label's dosage table with the spaces inside "( 2.1 )" dropped, so it was not
-- a contiguous copy of the document. It now is, character for character:
-- "Maintenance of Healing of EE due to Acid-Mediated GERD 20 mg once daily ( 2.1 )****"
-- No number changed: 20 mg once daily is what the rule stores.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set source_quote = $q$Maintenance of Healing of EE due to Acid-Mediated GERD 20 mg once daily ( 2.1 )****$q$,
       note_en = note_en || $n$ Excerpt restored to the label's own characters 2026-12-08 (dose-0272): the retyped copy had lost the spaces inside "( 2.1 )". No number changed.$n$,
       note_ar = coalesce(note_ar, '') || $na$ أُعيد المقتطف إلى حروف النشرة نفسها ٢٠٢٦-١٢-٠٨ (dose-0272): كانت النسخة المنقولة قد فقدت المسافات داخل "( 2.1 )". ولم يتغير أي رقم.$na$
 where id = 305;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('omeprazole', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'omeprazole'),
        $note$Rule 305 excerpt restored to the label's printed spacing. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;
commit;
select id, length(source_quote) as chars, source_quote from public.dose_rule where id = 305;
