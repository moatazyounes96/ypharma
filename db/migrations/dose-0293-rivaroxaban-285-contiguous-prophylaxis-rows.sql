-- dose-0293: rivaroxaban 285 - one contiguous excerpt for the two prophylaxis indications it states.
--
-- The rule carried two fragments joined by an ellipsis: the hip/knee replacement row and the acutely ill
-- medical patient row. In the label's Highlights those two dose statements are adjacent, in that order, so
-- one contiguous excerpt carries both and no ellipsis is needed. The indication text is unchanged because
-- the excerpt now supports all of it: prevention of venous thromboembolism after hip or knee replacement or
-- medical illness, 10 mg once daily.
--
-- Checked as a substring of the cached label text. Numbers unchanged: 10 mg once daily, maximum 10 mg a day.
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set source_section = 'Highlights, Dosage and Administration (section 2)',
       source_quote = $q$Prophylaxis of DVT Following Hip or Knee Replacement Surgery : 10 mg orally once daily with or without food ( 2.1 ) Prophylaxis of VTE in Acutely Ill Medical Patients at Risk for Thromboembolic Complications Not at High Risk of Bleeding : 10 mg once daily, with or without food, in hospital and after hospital discharge for a total recommended duration of 31 to 39 days$q$,
       source_retrieved = '2026-12-08',
       note_en = coalesce(note_en, '') || $n$ Excerpt rebuilt 2026-12-08 (dose-0293): the two prophylaxis dose statements are adjacent in the label's Highlights, so the excerpt is now one contiguous run of the label's own text instead of two fragments joined by an ellipsis the label does not print. Checked as a substring of the label text.$n$,
       note_ar = coalesce(note_ar, '') || $a$ أُعيد بناء الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0293): عبارتا الجرعة للوقاية متجاورتان في ملخص النشرة، فالاقتباس الآن نص متصل من النشرة نفسها بدل جزءين تصل بينهما علامة حذف لا تطبعها النشرة. وقد تُحقّق منه كنص متصل داخل نص النشرة.$a$
 where id = 285;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T18:47:00+02:00'
 where id = 285;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select 'rivaroxaban', 'Moataz Younes', '2026-12-08T08:35:48+02:00', max(rules_version),
       $note$Re-approved after the excerpt rebuild of 2026-12-08 (dose-0293). Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from public.dose_rule where ingredient_key = 'rivaroxaban'
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();

select id, review_status, source_quote from public.dose_rule where id = 285;

select review_status, count(*) from public.dose_rule group by 1 order by 1;

select count(*) as approved_excerpts_with_ellipsis
  from public.dose_rule where review_status = 'approved' and source_quote like '%...%';

select ingredient_key, rule_count, approved_count,
       (approved_count > 0 and approved_count >= rule_count and approved_by is not null) as app_would_approve
  from public.dose_approval_public where ingredient_key = 'rivaroxaban';
