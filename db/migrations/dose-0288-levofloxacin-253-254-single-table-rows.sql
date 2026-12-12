-- dose-0288: levofloxacin 253 and 254, the excerpt rebuilt from the label's Table 1 rows they belong to.
--
-- Both rules carried a spliced excerpt: 253 joined two different table rows with a space where the label
-- has other rows between them, and 254 kept literal "..." between four rows. The label prints no ellipsis
-- anywhere. Each rule now quotes the single Table 1 row that carries its own number, exactly as printed,
-- and each rule's indication is narrowed to what that row says, because the previous indication text
-- listed infections whose rows are not in the excerpt:
--
--   253  500 mg every 24 hours. Row: "Community Acquired Pneumonia ‡ 500 mg ‡ 7 to 14 ‡".
--        Was "Community-acquired pneumonia, skin infection, sinusitis, prostatitis".
--        Now "Community-acquired pneumonia". The label also prints 500 mg for uncomplicated SSSI (7 to 10
--        days), chronic bacterial prostatitis (28 days) and acute bacterial sinusitis (10 to 14 days);
--        those are separate rows and would be separate rules, not this one's excerpt.
--   254  750 mg every 24 hours. Row: "Nosocomial Pneumonia 750 mg 7 to 14".
--        Was "Nosocomial pneumonia, severe infection, short-course therapy".
--        Now "Nosocomial pneumonia". The label's 750 mg short-course rows (community-acquired pneumonia
--        5 days, complicated SSSI 7 to 14 days, complicated UTI or acute pyelonephritis 5 days) are
--        other rows again.
--
-- 253 also stops naming an Egyptian leaflet it cannot cite: its publisher said "Egyptian leaflet - Tavanic
-- (catalogue row 1843)" while its label id and url were the DailyMed label. The Tavanic leaflet is not in
-- the folder; the Egyptian levofloxacin leaflet that is (Levoxin 500 mg, EDA 20951) does not cover these
-- indications. The citation now names the document the excerpt was read from.
--
-- The ‡ characters are the label's own footnote markers on that row, kept as printed.
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set indication = 'Community-acquired pneumonia',
       source_publisher = 'DailyMed (FDA label)',
       source_title = 'Levofloxacin Tablets',
       source_section = 'Table 1: Dosage of Levofloxacin Tablets in Adult Patients with Creatinine Clearance greater than or equal to 50 mL/minute',
       source_quote = $q$Community Acquired Pneumonia ‡ 500 mg ‡ 7 to 14 ‡$q$,
       source_retrieved = '2026-12-08',
       note_en = coalesce(note_en, '') || $n$ Excerpt rebuilt and citation corrected 2026-12-08 (dose-0288): it is the label's Table 1 row for this dose, as printed, and the ‡ are the label's own footnote markers. The earlier excerpt ran two different rows together with a space where the label has other rows between them, and the citation named an Egyptian Tavanic leaflet that is not in the folder. This rule now states the one indication its row carries; the label's 500 mg rows for uncomplicated SSSI, chronic bacterial prostatitis and acute bacterial sinusitis are separate indications and would be separate rules.$n$,
       note_ar = coalesce(note_ar, '') || $a$ أُعيد بناء الاقتباس وتصحيح الإسناد ٢٠٢٦-١٢-٠٨ (dose-0288): هو صف الجدول ١ في النشرة الخاص بهذه الجرعة كما هو مطبوع، وعلامات ‡ هي علامات الحواشي في النشرة نفسها. الاقتباس السابق كان يضم صفَّين مختلفين بمسافة مكان صفوف أخرى بينهما، وكان الإسناد يسمّي نشرة Tavanic المصرية غير الموجودة في المجلد. تعرض هذه القاعدة الآن الإشارة الوحيدة التي يحملها صفها؛ وصفوف ٥٠٠ مجم للالتهاب الجلدي غير المعقّد والتهاب البروستاتا المزمن والتهاب الجيوب إشارات منفصلة وتكون قواعد منفصلة.$a$
 where id = 253;

update public.dose_rule
   set indication = 'Nosocomial pneumonia',
       source_section = 'Table 1: Dosage of Levofloxacin Tablets in Adult Patients with Creatinine Clearance greater than or equal to 50 mL/minute',
       source_quote = $q$Nosocomial Pneumonia 750 mg 7 to 14$q$,
       source_retrieved = '2026-12-08',
       note_en = coalesce(note_en, '') || $n$ Excerpt rebuilt 2026-12-08 (dose-0288): it is the label's Table 1 row for this dose, as printed, with no ellipsis - the label prints none. This rule now states the one indication its row carries; the label's other 750 mg rows (community-acquired pneumonia 5 days, complicated SSSI 7 to 14 days, complicated UTI or acute pyelonephritis 5 days) are separate indications and would be separate rules.$n$,
       note_ar = coalesce(note_ar, '') || $a$ أُعيد بناء الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0288): هو صف الجدول ١ في النشرة الخاص بهذه الجرعة كما هو مطبوع، بلا علامة حذف، فالنشرة لا تطبع أي علامة حذف. تعرض هذه القاعدة الآن الإشارة الوحيدة التي يحملها صفها؛ وصفوف ٧٥٠ مجم الأخرى (الالتهاب الرئوي المكتسب من المجتمع ٥ أيام، والالتهاب الجلدي المعقّد ٧ إلى ١٤ يومًا، والتهاب المسالك البولي المعقّد أو التهاب حويضة الكلى ٥ أيام) إشارات منفصلة وتكون قواعد منفصلة.$a$
 where id = 254;

-- The edit-reset trigger has put both rules back to pending and dropped the ingredient's approval row.
update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T18:41:00+02:00'
 where id in (253, 254);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select 'levofloxacin', 'Moataz Younes', '2026-12-08T08:35:48+02:00', max(rules_version),
       $note$Re-approved after the excerpt rebuild of 2026-12-08 (dose-0288). Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from public.dose_rule where ingredient_key = 'levofloxacin'
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();

select id, review_status, indication, source_publisher, source_section, source_quote
  from public.dose_rule where id in (252, 253, 254) order by id;

select review_status, count(*) from public.dose_rule group by 1 order by 1;

select ingredient_key, rule_count, approved_count,
       (approved_count > 0 and approved_count >= rule_count and approved_by is not null) as app_would_approve
  from public.dose_approval_public where ingredient_key = 'levofloxacin';

select count(*) as approved_excerpts_with_ellipsis
  from public.dose_rule where review_status = 'approved' and source_quote like '%...%';
