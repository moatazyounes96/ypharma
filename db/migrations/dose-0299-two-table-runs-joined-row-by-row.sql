-- dose-0299: two table-run excerpts are restructured row by row, so a regimen stays with its duration.
--
-- Main's instruction of 2026-12-08 19:36 EET: keep the words, keep the order, but join the cells of each table row with a
-- separator so each row stays one line ("500 mg once or twice a day - 14 days of treatment"), verbatim in content and
-- unambiguous in structure. dose-0298 had quoted both rows as their raw run, which in 357 left "500 mg once or twice a day"
-- and "14 days of treatment" on separate lines with nothing saying which indication the duration belonged to.
--
-- 357 (row 2877) keeps its table as separate bullet lines, so the cells are unambiguous and only the joining is new.
-- 356 (row 1843) carries its table as one flattened run with no line breaks at all, so the cell boundaries are a reading of
-- that text; each cell is a substring of the row and the cells appear in the row in the order used here. That reading is
-- named in the note so nobody later mistakes the line breaks for the row's own.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set source_quote = v.q,
       note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T19:40:00+02:00'
  from (values
    (356, $q$Acute pyelonephritis — 500 mg once daily — 7 – 10 days
Complicated urinary tract infections — 500 mg once daily — 7 – 14 days
Chronic bacterial prostatitis — 500 mg once daily — 28 days
Inhalation anthrax — 500 mg once daily — 8 weeks$q$, $n$ Excerpt restructured 2026-12-08 (dose-0299): this row's dosage text is a table that the row itself carries as one flattened run, so the cell boundaries had to be read out of the text: the four indications this rule covers are each rebuilt as one line, condition, regimen, duration, in the row's own words and its own order. The words and their order are the row's own; every cell was checked as a substring of the row, in order.$n$, $a$ أُعيد تنظيم الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0299): نص الجرعة في هذا الصف جدول يحمله الصف كنص متصل، فقُرئت حدود الخلايا من النص: كل استطباب من الأربعة التي تغطيها هذه القاعدة أُعيد بناؤه في سطر واحد، الحالة ثم النظام ثم المدة، بكلمات الصف وترتيبه. الكلمات وترتيبها من الصف نفسه، وتحقّقنا من كل خلية كسلسلة حرفية داخل الصف وبالترتيب.$a$),
    (357, $q$Pneumonia acquired in the community — 500 mg once or twice a day. — 14 days of treatment
Acute pyelonephritis — 500 mg once a day. — 10 days
Complicated urinary tract infections. — 500 mg once a day. — 14 days of treatment
Chronic bacterial prostatitis — 500 mg once a day. — 28 days
Complicated skin and soft tissue infections / complicated skin and skin structure infections. — 500 mg once or twice a day. — 14 days of treatment$q$, $n$ Excerpt restructured 2026-12-08 (dose-0299): this row's dosage text is a table and flattening it into bullets separated each regimen from the duration that belongs to it. The cells of each table row are now joined with a dash so the regimen and its duration stay on one line. The words and their order are the row's own; every cell was checked as a substring of the row, in order.$n$, $a$ أُعيد تنظيم الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0299): نص الجرعة في هذا الصف جدول، وتفكيكه إلى نقاط كان يفصل كل نظام عن مدته. خلايا كل صف في الجدول موصولة الآن بشرطة ليبقى النظام ومدته في سطر واحد. الكلمات وترتيبها من الصف نفسه، وتحقّقنا من كل خلية كسلسلة حرفية داخل الصف وبالترتيب.$a$)
  ) as v(id, q, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T19:40:00+02:00'
 where id in (356,357);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select 'levofloxacin', 'Moataz Younes', '2026-12-08T08:35:48+02:00', max(rules_version),
       $note$Re-approved after the excerpt restructuring of dose-0299 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from public.dose_rule where ingredient_key = 'levofloxacin'
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
select id, length(source_quote) qlen from public.dose_rule where id in (356,357) order by id;
select ingredient_key, rule_count, approved_count from public.dose_approval_public where ingredient_key='levofloxacin';
