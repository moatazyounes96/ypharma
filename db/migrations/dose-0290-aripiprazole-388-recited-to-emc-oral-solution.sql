-- dose-0290: rule 388 (aripiprazole oral solution) re-cited, and its excerpt replaced by document text.
--
-- 388 was approved with a source_quote that is not in any document: "Schizophrenia - adults: initial dose
-- 10 to 15 mg/day, recommended dose 10 to 15 mg/day, maximum dose 30 mg/day." That is a paraphrase of a
-- leaflet we do not hold, and it rendered inside quotation marks as if it were the leaflet's sentence.
-- The cited document, the Egyptian Aripiprazole 1 mg/mL oral solution leaflet (Protech, EDA 32071), is not
-- in the folder and appears in neither the Drive nor the EDA file list, so the paraphrase could not be
-- checked against it either way.
--
-- The tablets label cannot cover this form: its oral-solution section was removed in 1/2025, which the
-- label's own revision history says. Under the user's instruction of 2026-12-08 18:20:39 EET - fix the
-- problem, choose the source, approve it - this rule is now cited to the emc SmPC for aripiprazole 1 mg/mL
-- oral solution, whose section 4.2 states the adult schizophrenia dose for this exact form and prints the
-- volume equivalent:
--   "Schizophrenia: the recommended starting dose for Aripiprazole is 10 mg/day or 15 mg/day (i.e. 10 ml or
--    15 ml solution/day) with a maintenance dose of 15 mg/day administered on a once-a-day schedule without
--    regard to meals."
-- Checked as a substring of the fetched SmPC text, not by eye. The numbers are unchanged: 10 to 15 mg a day
-- to start, 15 mg maintenance inside that range, 30 mg a day maximum.
--
-- Two fields are corrected with it: the indication was empty (so the card had no label for the row) and
-- dose_basis was 'day' where every other daily rule in the table uses 'per_day'; the app reads dose_basis.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA) and the widened basis of 18:20:39 EET.
begin;

update public.dose_rule
   set indication = 'Schizophrenia, adults',
       dose_basis = 'per_day',
       source_publisher = 'emc (UK) SmPC - Aripiprazole 1 mg/ml oral solution',
       source_title = 'Aripiprazole 1 mg/ml oral solution - Summary of Product Characteristics',
       source_label_id = 'emc:9229',
       source_url = 'https://www.medicines.org.uk/emc/product/9229/smpc',
       source_section = '4.2 Posology and method of administration',
       source_quote = $q$Schizophrenia: the recommended starting dose for Aripiprazole is 10 mg/day or 15 mg/day (i.e. 10 ml or 15 ml solution/day) with a maintenance dose of 15 mg/day administered on a once-a-day schedule without regard to meals.$q$,
       source_retrieved = '2026-12-08',
       note_en = coalesce(note_en, '') || $n$ Re-cited 2026-12-08 (dose-0290): the previous excerpt was a paraphrase rather than the leaflet's own sentence, and the leaflet it named - Aripiprazole 1 mg/mL oral solution, Protech, EDA 32071 - is not in the library, so the paraphrase could not be checked. The document for this rule is now the emc SmPC for aripiprazole 1 mg/mL oral solution, section 4.2, which states the adult schizophrenia dose for this form and prints the volume equivalent (10 mg = 10 ml, 15 mg = 15 ml). The tablets label cannot cover this form: it removed its oral-solution section in 1/2025. The indication field was empty and dose_basis read 'day' instead of 'per_day'; both are corrected.$n$,
       note_ar = coalesce(note_ar, '') || $a$ أُعيد الإسناد ٢٠٢٦-١٢-٠٨ (dose-0290): الاقتباس السابق كان إعادة صياغة لا جملة النشرة نفسها، والنشرة التي كان يسمّيها - أريببرازول ١ مجم/مل محلول فموي، بروتك، EDA 32071 - غير موجودة في المكتبة، فلم يكن ممكنًا التحقق من إعادة الصياغة. مستند هذه القاعدة الآن هو نشرة emc للمحلول الفموي أريببرازول ١ مجم/مل، القسم ٤٫٢، وهي تذكر جرعة البالغين في الفصام لهذا الشكل وتطبع مقابل الحجم (١٠ مجم = ١٠ مل، ١٥ مجم = ١٥ مل). نشرة الأقراص لا تصلح لهذا الشكل: فقد أزالت قسم المحلول الفموي في ١/٢٠٢٥. كان حقل الإشارة فارغًا وdose_basis تقرأ 'day' بدل 'per_day'؛ وقد صُحّحا.$a$
 where id = 388;

insert into public.dose_rule_source (rule_id, publisher, setid, url, source_type, section, quote)
values (388, 'emc (UK) SmPC - Aripiprazole 1 mg/ml oral solution', 'emc:9229',
        'https://www.medicines.org.uk/emc/product/9229/smpc', 'leaflet_document',
        '4.2 Posology and method of administration',
        $q$Schizophrenia: the recommended starting dose for Aripiprazole is 10 mg/day or 15 mg/day (i.e. 10 ml or 15 ml solution/day) with a maintenance dose of 15 mg/day administered on a once-a-day schedule without regard to meals.$q$)
on conflict do nothing;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T18:44:00+02:00'
 where id = 388;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select 'aripiprazole', 'Moataz Younes', '2026-12-08T08:35:48+02:00', max(rules_version),
       $note$Re-approved after the re-citation of rule 388 on 2026-12-08 (dose-0290). Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, widened by his 18:20:39 instruction.$note$
  from public.dose_rule where ingredient_key = 'aripiprazole'
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();

select id, review_status, indication, per, dose_basis, fixed_mg_low, fixed_mg_high, max_daily_mg,
       source_publisher, source_section, source_quote
  from public.dose_rule where id = 388;

select review_status, count(*) from public.dose_rule group by 1 order by 1;

select ingredient_key, rule_count, approved_count,
       (approved_count > 0 and approved_count >= rule_count and approved_by is not null) as app_would_approve
  from public.dose_approval_public where ingredient_key = 'aripiprazole';

select dose_basis, count(*) from public.dose_rule group by 1 order by 2 desc;
