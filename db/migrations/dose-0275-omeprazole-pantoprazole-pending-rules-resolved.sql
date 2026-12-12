-- dose-0275: the three rules left pending, and the two ingredients they were darkening.
--
-- Rules 305 (omeprazole), 306 and 307 (pantoprazole) were still review_status 'pending', which the app treats as
-- fatal: an ingredient with one unapproved rule is blocked whole. So omeprazole read 4 of 5 and pantoprazole 1 of 3
-- and both ingredients' products showed the not-covered card. That was the real defect; the excerpt spacing fixed in
-- dose-0272 to dose-0274 was the smaller half of it.
--
-- Two of the three also carried numbers from one document and an excerpt from another:
--   305 stored 10 mg once daily rising to 20-40 mg (the Egyptian Risek schedule) against a US label row of 20 mg.
--   307 stored 20 mg once daily rising to 40 mg against a US label row of 40 mg.
-- The Egyptian leaflet wins where it states the dose, and both exist, so both rules are re-cited to them:
--   305 -> Risek 20 mg (EDA 18894): "For the long-term management of patients with healed reflux oesophagitis the
--           recommended dose is 10 mg of omeprazole once daily. If needed, the dose can be increased to Risek 20-40 mg
--           once daily."
--   307 -> Pantoloc 20 mg (EDA 21292): "For long-term management, a maintenance dose of one enteric coated tablet
--           Pantoloc 20 mg per day is recommended, increasing to 40 mg pantoprazole per day if a relapse occurs."
-- 306's numbers (40 mg once daily for up to 8 weeks) match its own label row, which dose-0273 restored to the
-- document's characters, so it is approved as it stands.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T08:35:48+02:00',
       source_publisher = 'Egyptian leaflet - Risek 20 mg (EDA 18894)',
       source_title = 'Risek 20 mg (omeprazole)',
       source_label_id = 'EDA 18894',
       source_url = null,
       source_section = 'Posology and method of administration',
       source_quote = $q$For the long-term management of patients with healed reflux oesophagitis the recommended dose is 10 mg of omeprazole once daily. If needed, the dose can be increased to Risek 20-40 mg once daily.$q$,
       source_retrieved = '2026-12-08',
       note_en = note_en || $n$ Approved and re-cited 2026-12-08 (dose-0275). The rule was left pending, which blocks the whole ingredient, and its 10 mg maintenance figure came from the Egyptian Risek leaflet while its excerpt was a US label row stating 20 mg. The Egyptian leaflet states the dose, so it wins: 10 mg once daily, increased to 20-40 mg once daily if needed.$n$,
       note_ar = coalesce(note_ar, '') || $na$ اعتُمدت وأُعيد ربط الاستشهاد ٢٠٢٦-١٢-٠٨ (dose-0275). كانت القاعدة معلقة، والتعليق يوقف المادة كلها، وكان رقم ١٠ مجم للاستمرار مأخوذًا من نشرة Risek المصرية بينما مقتطفها سطر من نشرة أمريكية يذكر ٢٠ مجم. والنشرة المصرية تذكر الجرعة فتُقدَّم: ١٠ مجم مرة يوميًا، وتُزاد إلى ٢٠-٤٠ مجم مرة يوميًا عند الحاجة.$na$
 where id = 305;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T08:35:48+02:00',
       note_en = note_en || $n$ Approved 2026-12-08 (dose-0275). The rule had been left pending, which blocks the whole ingredient; its numbers (40 mg once daily for up to 8 weeks) match its own label row, which dose-0273 restored to the document's characters.$n$,
       note_ar = coalesce(note_ar, '') || $na$ اعتُمدت ٢٠٢٦-١٢-٠٨ (dose-0275). كانت القاعدة معلقة، والتعليق يوقف المادة كلها؛ وأرقامها (٤٠ مجم مرة يوميًا حتى ٨ أسابيع) تطابق سطر نشرتها الذي أُعيد إلى حروف المستند في dose-0273.$na$
 where id = 306;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T08:35:48+02:00',
       source_publisher = 'Egyptian leaflet - Pantoloc 20 mg (EDA 21292)',
       source_title = 'Pantoloc 20 mg (pantoprazole)',
       source_label_id = 'EDA 21292',
       source_url = null,
       source_section = 'Posology and method of administration',
       source_quote = $q$For long-term management, a maintenance dose of one enteric coated tablet Pantoloc 20 mg per day is recommended, increasing to 40 mg pantoprazole per day if a relapse occurs.$q$,
       source_retrieved = '2026-12-08',
       note_en = note_en || $n$ Approved and re-cited 2026-12-08 (dose-0275). The rule was left pending, which blocks the whole ingredient, and its 20 mg maintenance figure came from an Egyptian schedule while its excerpt was a US label row stating 40 mg. The Egyptian leaflet states the dose, so it wins: Pantoloc 20 mg once daily, increased to 40 mg if a relapse occurs.$n$,
       note_ar = coalesce(note_ar, '') || $na$ اعتُمدت وأُعيد ربط الاستشهاد ٢٠٢٦-١٢-٠٨ (dose-0275). كانت القاعدة معلقة، والتعليق يوقف المادة كلها، وكان رقم ٢٠ مجم للاستمرار من نظام مصري بينما مقتطفها سطر من نشرة أمريكية يذكر ٤٠ مجم. والنشرة المصرية تذكر الجرعة فتُقدَّم: Pantoloc ٢٠ مجم مرة يوميًا، وتُزاد إلى ٤٠ مجم عند الانتكاس.$na$
 where id = 307;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('omeprazole', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'omeprazole'),
        $note$Rules 305 (re-cited to EDA 18894) and 306-space approved; the ingredient is no longer blocked by a pending rule. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('pantoprazole', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'pantoprazole'),
        $note$Rules 306 and 307 (re-cited to EDA 21292) approved; the ingredient is no longer blocked by a pending rule. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;
commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
select ingredient_key, rule_count, approved_count from public.dose_approval_public where ingredient_key in ('omeprazole','pantoprazole') order by 1;
