-- dose-0289: aripiprazole 270, 271, 272 - excerpts rebuilt as the label prints them.
--
-- All three carried an excerpt that is not in the document. 270 and 271 joined two different parts of the
-- dose table with a literal "..." and 272 had no ellipsis but was not contiguous either: every one of the
-- three wrote the label's en dash as a hyphen and 272 wrote "( 2.3)" where the label prints "( 2.3 )".
-- A quote that differs from the document by a dash is not the document.
--
-- Each now quotes the row or rows it belongs to, exactly as printed, and each was checked as a substring
-- of the cached label text rather than by eye:
--   270  "Schizophrenia – adults ( 2.1 ) 10 to 15 mg/day 10 to 15 mg/day 30 mg/day"
--   271  "Bipolar mania – adults: monotherapy ( 2.2 ) 15 mg/day 15 mg/day 30 mg/day Bipolar mania – adults:
--        adjunct to lithium or valproate ( 2.2 ) 10 to 15 mg/day 15 mg/day 30 mg/day" - the two rows are
--        adjacent in the table, so one contiguous quote carries both halves of the rule.
--   272  "Major Depressive Disorder – Adults: adjunct to antidepressants ( 2.3 ) 2 to 5 mg/day
--        5 to 10 mg/day 15 mg/day"
--
-- Numbers, indications and maxima are unchanged: 270 10 to 15 mg a day with a 30 mg ceiling, 271 15 mg
-- with the same ceiling, 272 2 to 5 mg to start, 5 to 10 mg recommended, 15 mg ceiling. Only the excerpt
-- and the section label change. The label's own note that known CYP2D6 poor metabolizers take half the
-- usual dose (2.6) is in the same table and is already carried in 270's note; it is not part of this row.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set source_section = '2 DOSAGE AND ADMINISTRATION (table: Initial Dose / Recommended Dose / Maximum Dose)',
       source_quote = $q$Schizophrenia – adults ( 2.1 ) 10 to 15 mg/day 10 to 15 mg/day 30 mg/day$q$,
       source_retrieved = '2026-12-08',
       note_en = coalesce(note_en, '') || $n$ Excerpt rebuilt 2026-12-08 (dose-0289): the previous excerpt joined two parts of the label's dose table with an ellipsis the label does not print, and wrote the label's en dash as a hyphen. This is the row as printed, checked as a substring of the label text. The label's own line for known CYP2D6 poor metabolizers (half the usual dose, section 2.6) sits in the same table and is not part of this row.$n$,
       note_ar = coalesce(note_ar, '') || $a$ أُعيد بناء الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0289): الاقتباس السابق ضمّ جزأين من جدول الجرعة بعلامة حذف لا تطبعها النشرة، وكتب الشرطة الطويلة في النشرة كشرطة قصيرة. هذا هو الصف كما هو مطبوع، وقد تُحقّق منه كنص متصل داخل نص النشرة. وسطر النشرة الخاص بضعفاء استقلاب CYP2D6 (نصف الجرعة المعتادة، القسم ٢.٦) في الجدول نفسه وليس جزءًا من هذا الصف.$a$
 where id = 270;

update public.dose_rule
   set source_section = '2 DOSAGE AND ADMINISTRATION (table: Initial Dose / Recommended Dose / Maximum Dose)',
       source_quote = $q$Bipolar mania – adults: monotherapy ( 2.2 ) 15 mg/day 15 mg/day 30 mg/day Bipolar mania – adults: adjunct to lithium or valproate ( 2.2 ) 10 to 15 mg/day 15 mg/day 30 mg/day$q$,
       source_retrieved = '2026-12-08',
       note_en = coalesce(note_en, '') || $n$ Excerpt rebuilt 2026-12-08 (dose-0289): the previous excerpt joined the monotherapy row to the adjunct row with an ellipsis the label does not print. The two rows are adjacent in the label's table, so one contiguous quote carries both halves of this rule as printed.$n$,
       note_ar = coalesce(note_ar, '') || $a$ أُعيد بناء الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0289): الاقتباس السابق ضمّ صف العلاج المنفرد إلى صف العلاج المضاف بعلامة حذف لا تطبعها النشرة. الصفّان متجاوران في جدول النشرة، فاقتباس واحد متصل يحمل شقَّي هذه القاعدة كما هي مطبوعة.$a$
 where id = 271;

update public.dose_rule
   set source_section = '2 DOSAGE AND ADMINISTRATION (table: Initial Dose / Recommended Dose / Maximum Dose)',
       source_quote = $q$Major Depressive Disorder – Adults: adjunct to antidepressants ( 2.3 ) 2 to 5 mg/day 5 to 10 mg/day 15 mg/day$q$,
       source_retrieved = '2026-12-08',
       note_en = coalesce(note_en, '') || $n$ Excerpt rebuilt 2026-12-08 (dose-0289): the previous excerpt wrote the label's en dash as a hyphen and printed "( 2.3)" where the label prints "( 2.3 )", so it was not the document's text. This is the row as printed, checked as a substring of the label text.$n$,
       note_ar = coalesce(note_ar, '') || $a$ أُعيد بناء الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0289): الاقتباس السابق كتب الشرطة الطويلة في النشرة كشرطة قصيرة، وطبع "( 2.3)" حيث تطبع النشرة "( 2.3 )"، فلم يكن نص النشرة. هذا هو الصف كما هو مطبوع، وقد تُحقّق منه كنص متصل داخل نص النشرة.$a$
 where id = 272;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T18:43:00+02:00'
 where id in (270, 271, 272);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select 'aripiprazole', 'Moataz Younes', '2026-12-08T08:35:48+02:00', max(rules_version),
       $note$Re-approved after the excerpt rebuild of 2026-12-08 (dose-0289). Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from public.dose_rule where ingredient_key = 'aripiprazole'
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();

select id, review_status, fixed_mg_low, fixed_mg_high, max_daily_mg, source_quote
  from public.dose_rule where id in (270, 271, 272) order by id;

select review_status, count(*) from public.dose_rule group by 1 order by 1;

select ingredient_key, rule_count, approved_count,
       (approved_count > 0 and approved_count >= rule_count and approved_by is not null) as app_would_approve
  from public.dose_approval_public where ingredient_key = 'aripiprazole';

select count(*) as approved_excerpts_with_ellipsis
  from public.dose_rule where review_status = 'approved' and source_quote like '%...%';

select count(*) as approved_excerpts_with_hyphen_where_label_has_dash
  from public.dose_rule where review_status = 'approved' and ingredient_key = 'aripiprazole' and source_quote like '%-%' and source_quote not like '%–%';
