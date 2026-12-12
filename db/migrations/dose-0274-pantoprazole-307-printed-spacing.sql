-- dose-0274: rule 307's excerpt restored to the label's own characters.
--
-- Same class as dose-0272 and dose-0273: the excerpt was retyped from the dosage table with the spaces inside
-- "( 2.1 )" dropped. It now matches the document character for character:
-- "Maintenance of Healing of Erosive Esophagitis ( 2.1 ) Adults 40 mg Once Daily*"
-- No number changed: 40 mg once daily, with the label's own asterisk for the 12-month limit on controlled studies.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set source_quote = $q$Maintenance of Healing of Erosive Esophagitis ( 2.1 ) Adults 40 mg Once Daily*$q$,
       note_en = note_en || $n$ Excerpt restored to the label's own characters 2026-12-08 (dose-0274): the retyped copy had lost the spaces inside "( 2.1 )". No number changed.$n$,
       note_ar = coalesce(note_ar, '') || $na$ أُعيد المقتطف إلى حروف النشرة نفسها ٢٠٢٦-١٢-٠٨ (dose-0274): كانت النسخة المنقولة قد فقدت المسافات داخل "( 2.1 )". ولم يتغير أي رقم.$na$
 where id = 307;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('pantoprazole', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'pantoprazole'),
        $note$Rule 307 excerpt restored to the label's printed spacing. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;
commit;
select id, length(source_quote) as chars, source_quote from public.dose_rule where id = 307;
