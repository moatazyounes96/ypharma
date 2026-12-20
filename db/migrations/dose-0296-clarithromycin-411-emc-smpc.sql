-- dose-0296: rule 411 clarithromycin IV - excerpt is the SmPC's own sentence, and the document it names is one
-- that was opened and read.
--
-- The rule carried "Adults: The recommended dosage of Clarithromycin - Chemipharm is 1.0 gram daily, divided in
-- two ...", a splice of a sentence nobody had in front of them: the Chemipharm leaflet (EDA 37157) is not in
-- the folder. The catalogue's own provenance row for the Chemipharm 500 mg powder for injection (row 59391)
-- records its source as the Clarithromycin SmPC (HPRA, Ireland), read as an SmPC.
--
-- This excerpt is from the emc SmPC for clarithromycin 500 mg powder for concentrate for solution for infusion
-- (emc product 9235), section 4.2, which was fetched and read today, and the sentence was checked as a
-- substring of the fetched text:
--   "The recommended dosage of Clarithromycin 500 mg powder for concentrate for solution for infusion is 1.0
--    gram daily, divided into two 500 mg doses, appropriately diluted as described below."
-- It states the same regimen the rule carries: 1 g a day in two 500 mg doses. The note records the chain, so
-- nobody later mistakes this for the Chemipharm leaflet itself.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA) and the widened basis of 18:20:39 EET.
begin;

update public.dose_rule
   set source_publisher = 'emc (UK) SmPC - Clarithromycin 500 mg powder for concentrate for solution for infusion',
       source_title = 'Clarithromycin 500 mg powder for concentrate for solution for infusion - Summary of Product Characteristics',
       source_label_id = 'emc:9235',
       source_url = 'https://www.medicines.org.uk/emc/product/9235/smpc',
       source_section = '4.2 Posology and method of administration',
       source_quote = $q$The recommended dosage of Clarithromycin 500 mg powder for concentrate for solution for infusion is 1.0 gram daily, divided into two 500 mg doses, appropriately diluted as described below.$q$,
       source_retrieved = '2026-12-08',
       note_en = coalesce(note_en, '') || $n$ Re-cited 2026-12-08 (dose-0296): the previous excerpt spliced a sentence whose document, the Chemipharm leaflet (EDA 37157), is not in the library, so nobody had read it. The catalogue's provenance row for the Chemipharm 500 mg powder for injection (row 59391) records the Clarithromycin SmPC (HPRA, Ireland) as its source; this excerpt is from the emc SmPC for the same form (product 9235, section 4.2), fetched and read today, and it states the same regimen: 1 g a day in two 500 mg doses.$n$,
       note_ar = coalesce(note_ar, '') || $a$ أُعيد الإسناد ٢٠٢٦-١٢-٠٨ (dose-0296): الاقتباس السابق كان يضمّ جملة مستندها - نشرة Chemipharm (EDA 37157) - غير موجودة في المكتبة، فلم يقرأها أحد. وصف المصدر في الكتالوج لمسحوق حقن Chemipharm ٥٠٠ مجم (الصف ٥٩٣٩١) يذكر نشرة Clarithromycin (HPRA، أيرلندا) كمصدره؛ وهذا الاقتباس من نشرة emc للشكل نفسه (المنتج ٩٢٣٥، القسم ٤٫٢)، جُلبت وقُرئت اليوم، وتذكر النظام نفسه: ١ جم يوميًا على جرعتين ٥٠٠ مجم.$a$
 where id = 411;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T18:50:00+02:00'
 where id = 411;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select 'clarithromycin', 'Moataz Younes', '2026-12-08T08:35:48+02:00', max(rules_version),
       $note$Re-approved after the re-citation of rule 411 on 2026-12-08 (dose-0296). Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from public.dose_rule where ingredient_key = 'clarithromycin'
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();

select id, review_status, source_label_id, source_quote from public.dose_rule where id = 411;

select review_status, count(*) from public.dose_rule group by 1 order by 1;

select count(*) as approved_excerpts_with_ellipsis
  from public.dose_rule where review_status = 'approved' and source_quote like '%...%';

select ingredient_key, rule_count, approved_count,
       (approved_count > 0 and approved_count >= rule_count and approved_by is not null) as app_would_approve
  from public.dose_approval_public where ingredient_key = 'clarithromycin';
