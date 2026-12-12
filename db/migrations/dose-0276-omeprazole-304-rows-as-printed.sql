-- dose-0276: rule 304's excerpt replaced with the label's own contiguous rows.
--
-- The stored excerpt joined two table rows with a literal "..." that is not in the document. It now reads as the
-- document prints it, contiguous: "Symptomatic GERD 20 mg once daily for up to 4 weeks (2.1 ) See full prescribing
-- information for weight based dosing in pediatric patients 1 year of age and older ( 2.2 ) EE due to Acid-Mediated
-- GERD 20 mg once daily for 4 to 8 weeks ( 2.1 )***"
-- No number changed: 20 mg once daily, up to 4 weeks for symptoms and 4 to 8 weeks for erosive esophagitis.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;
update public.dose_rule
   set source_quote = $q$Symptomatic GERD 20 mg once daily for up to 4 weeks (2.1 ) See full prescribing information for weight based dosing in pediatric patients 1 year of age and older ( 2.2 ) EE due to Acid-Mediated GERD 20 mg once daily for 4 to 8 weeks ( 2.1 )***$q$,
       note_en = note_en || $n$ Excerpt replaced 2026-12-08 (dose-0276): the old copy joined two table rows with a literal "...", which is not in the document. It now reads as the label prints it. No number changed.$n$,
       note_ar = coalesce(note_ar, '') || $na$ استُبدل المقتطف ٢٠٢٦-١٢-٠٨ (dose-0276): كانت النسخة القديمة تصل بين سطرين في الجدول بعلامة "..." ليست في المستند. وهو الآن كما تطبعه النشرة. ولم يتغير أي رقم.$na$
 where id = 304;
insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('omeprazole', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'omeprazole'),
        $note$Rule 304 excerpt replaced with the label's contiguous rows. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at, rules_version = excluded.rules_version, note = excluded.note;
set constraints all immediate;
commit;
select id, review_status, length(source_quote) as chars from public.dose_rule where id = 304;
