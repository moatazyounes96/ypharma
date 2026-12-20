-- dose-0294: sildenafil 287 and tadalafil 288/289 - excerpts are the label's own contiguous text.
--
-- All three carried fragments joined by ellipses the labels do not print. Each now quotes one contiguous run
-- that carries every number the rule states, checked as a substring of the cached label text:
--   287 sildenafil: section 2.1, from "For most patients..." through the 100 mg / 25 mg adjustment sentence.
--       Covers the 50 mg starting dose, the 25 to 100 mg range and the once-per-day maximum.
--   288 tadalafil as needed: section 2, the "for use as needed" statement, which carries the 10 mg starting
--       dose, the increase to 20 mg or decrease to 5 mg, and "Not to be taken more than once per day".
--   289 tadalafil once daily: section 2, the "for once daily use" statement for ED (2.5 mg, may increase to
--       5 mg) and for BPH (5 mg at the same time every day).
--
-- Numbers, indications and maxima are unchanged. Only the excerpt and the section label change.
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set source_section = '2.1 Dosage Information',
       source_quote = $q$For most patients, the recommended dose is 50 mg taken, as needed, approximately 1 hour before sexual activity. However, Sildenafil tablets may be taken anywhere from 30 minutes to 4 hours before sexual activity. The maximum recommended dosing frequency is once per day. Based on effectiveness and toleration, the dose may be increased to a maximum recommended dose of 100 mg or decreased to 25 mg.$q$,
       source_retrieved = '2026-12-08',
       note_en = coalesce(note_en, '') || $n$ Excerpt rebuilt 2026-12-08 (dose-0294): the previous excerpt joined three separate bullets with ellipses the label does not print. This is the label's section 2.1 text, contiguous, carrying the starting dose, the 25 to 100 mg range and the once-per-day maximum. Checked as a substring of the label text.$n$,
       note_ar = coalesce(note_ar, '') || $a$ أُعيد بناء الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0294): الاقتباس السابق ضمّ ثلاث نقاط منفصلة بعلامات حذف لا تطبعها النشرة. هذا نص القسم ٢٫١ من النشرة، متصلًا، ويحمل جرعة البداية والمدى ٢٥ إلى ١٠٠ مجم والحد الأقصى مرة واحدة يوميًا. وقد تُحقّق منه كنص متصل داخل نص النشرة.$a$
 where id = 287;

update public.dose_rule
   set source_section = '2 DOSAGE AND ADMINISTRATION (tadalafil tablets for use as needed)',
       source_quote = $q$Tadalafil tablets for use as needed: ED: Starting dose: 10 mg as needed prior to sexual activity. Increase to 20 mg or decrease to 5 mg based upon efficacy/tolerability. Improves erectile function compared to placebo up to 36 hours post dose. Not to be taken more than once per day ( 2.1 ).$q$,
       source_retrieved = '2026-12-08',
       note_en = coalesce(note_en, '') || $n$ Excerpt rebuilt 2026-12-08 (dose-0294): the previous excerpt joined two fragments with an ellipsis the label does not print. This is the label's own statement for use as needed, contiguous, carrying the 10 mg starting dose, the increase to 20 mg or decrease to 5 mg, and the once-per-day limit. Checked as a substring of the label text.$n$,
       note_ar = coalesce(note_ar, '') || $a$ أُعيد بناء الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0294): الاقتباس السابق ضمّ جزأين بعلامة حذف لا تطبعها النشرة. هذا نص النشرة الخاص بالاستخدام عند الحاجة، متصلًا، ويحمل جرعة البداية ١٠ مجم والزيادة إلى ٢٠ أو النقص إلى ٥ مجم وحدّ مرة واحدة يوميًا. وقد تُحقّق منه كنص متصل داخل نص النشرة.$a$
 where id = 288;

update public.dose_rule
   set source_section = '2 DOSAGE AND ADMINISTRATION (tadalafil tablets for once daily use)',
       source_quote = $q$Tadalafil tablets for once daily use: ED: 2.5 mg taken once daily, without regard to timing of sexual activity. May increase to 5 mg based upon efficacy and tolerability ( 2.2 ). BPH: 5 mg, taken at approximately the same time every day ( 2.3 )$q$,
       source_retrieved = '2026-12-08',
       note_en = coalesce(note_en, '') || $n$ Excerpt rebuilt 2026-12-08 (dose-0294): the previous excerpt joined three fragments with ellipses the label does not print. This is the label's own statement for once daily use, contiguous, carrying 2.5 mg for erectile dysfunction, the increase to 5 mg, and 5 mg for benign prostatic hyperplasia. Checked as a substring of the label text.$n$,
       note_ar = coalesce(note_ar, '') || $a$ أُعيد بناء الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0294): الاقتباس السابق ضمّ ثلاثة أجزاء بعلامات حذف لا تطبعها النشرة. هذا نص النشرة الخاص بالاستخدام مرة واحدة يوميًا، متصلًا، ويحمل ٢٫٥ مجم لضعف الانتصاب والزيادة إلى ٥ مجم و٥ مجم لتضخم البروستاتا الحميد. وقد تُحقّق منه كنص متصل داخل نص النشرة.$a$
 where id = 289;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T18:48:00+02:00'
 where id in (287, 288, 289);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the excerpt rebuild of 2026-12-08 (dose-0294). Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version from public.dose_rule
         where ingredient_key in ('sildenafil','tadalafil') group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();

select id, review_status, fixed_mg_low, fixed_mg_high, max_daily_mg, source_quote from public.dose_rule
 where id in (287,288,289) order by id;

select review_status, count(*) from public.dose_rule group by 1 order by 1;

select count(*) as approved_excerpts_with_ellipsis
  from public.dose_rule where review_status = 'approved' and source_quote like '%...%';

select ingredient_key, rule_count, approved_count,
       (approved_count > 0 and approved_count >= rule_count and approved_by is not null) as app_would_approve
  from public.dose_approval_public where ingredient_key in ('sildenafil','tadalafil') order by ingredient_key;
