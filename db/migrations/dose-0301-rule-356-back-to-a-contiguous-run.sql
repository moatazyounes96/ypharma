-- dose-0301: rule 356 goes back to a contiguous run, because its row has no table breaks of its own.
--
-- Main's instruction of 2026-12-08 19:43 EET. dose-0299 joined that row's table cells with a dash, but row 1843 carries the
-- table as one flattened run with no line breaks, so those line breaks were ours: a quote whose breaks we invented reads as
-- the leaflet's own layout when it is not. 357 stays as dose-0299 left it, because that row does keep its own line breaks and
-- the joining only preserved structure that was already there.
--
-- This is the narrowest contiguous run in row 1843 that carries the rule's regimens. What it leaves unsupported, stated here
-- and in the rule's note: the run also carries complicated skin and soft tissue infection, which this rule does not cover, and
-- it does not pair each duration with its indication beyond the row's own order. Re-extracting the row is the fix.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set source_quote = $q$Acute pyelonephritis 500 mg once daily 7 – 10 days Complicated urinary tract infections
• 500 mg once daily 7 – 14 days Chronic bacterial prostatitis. 500 mg once daily 28 days Complicated skin & soft tissue infections 500 mg once or twice daily 7 – 14 days.
• Inhalation anthrax 500 mg once daily 8 weeks$q$,
       note_en = coalesce(note_en, '') || $n$ Excerpt put back to a contiguous run 2026-12-08 (dose-0301), on main's instruction: this row carries its table as a flattened run with no row breaks of its own, so the row-by-row line breaks of dose-0299 were ours and read as the leaflet's own layout. This is the closest contiguous run that carries the rule's regimens: acute pyelonephritis, complicated urinary tract infection, chronic bacterial prostatitis and inhalation anthrax. It also carries one indication this rule does not cover, complicated skin and soft tissue infection, and it says nothing about which duration belongs to which indication beyond the row's own order. The fix for that is re-extracting the row, not reformatting the quote.$n$,
       note_ar = coalesce(note_ar, '') || $a$ أُعيد الاقتباس إلى مقطع متصل ٢٠٢٦-١٢-٠٨ (dose-0301) بقرار من م. مؤتاز: هذا الصف يحمل جدوله كنص متصل بلا فواصل صفوف خاصة به، فكانت فواصل الأسطر في dose-0299 من عندنا وتُقرأ كأنها تنسيق النشرة. هذا أقرب مقطع متصل يحمل أنظمة هذه القاعدة: التهاب الحويضة والكلية الحاد، والتهاب المسالك البولية المعقّد، والتهاب البروستاتا الجرثومي المزمن، والجمرة الاستنشاقية. ويحمل أيضًا استطبابًا لا تغطيه هذه القاعدة، وهو التهاب الجلد والأنسجة الرخوة المعقّد، ولا يقول أي مدة تخص أي استطباب إلا بترتيب الصف نفسه. وعلاج ذلك إعادة استخراج الصف، لا إعادة تنسيق الاقتباس.$a$,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T19:45:00+02:00'
 where id = 356;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T19:45:00+02:00'
 where id = 356;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select 'levofloxacin', 'Moataz Younes', '2026-12-08T08:35:48+02:00', max(rules_version),
       $note$Re-approved after the excerpt of rule 356 was put back to a contiguous run on 2026-12-08 (dose-0301). Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from public.dose_rule where ingredient_key = 'levofloxacin'
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
select id, length(source_quote) qlen, (source_quote like '% — %') as has_dash_join from public.dose_rule where id in (356,357) order by id;
