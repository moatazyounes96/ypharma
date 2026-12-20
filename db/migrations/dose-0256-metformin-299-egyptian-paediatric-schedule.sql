-- dose-0256: metformin rule 299 (child, 10 years and older) re-pointed at the Egyptian leaflet and set to the
-- schedule that leaflet states for children.
--
-- What was wrong was the pairing, not the figures: the numbers had been taken from the Egyptian leaflet while the
-- excerpt, the publisher, the title, the label id and the URL all pointed at the US DailyMed label. Each half passed
-- its own check; together they were a rule quoting one document for a dose taken from another.
--
-- EDA 34842, section 4.2 Paediatric population, states: "The usual starting dose is 500 mg metformin once daily,
-- given during or after meals." and then "The maximum recommended dose of metformin is 2 g daily, taken as 2 or 3
-- divided doses." The 850 the rule carried is in neither document, so it is gone: the rule now states the starting
-- dose the leaflet states, and the 2 g ceiling with the 2-or-3 divided doses sits in the note, where a titration
-- belongs. A child of 12 years and 40 kg now reads 500 mg a day instead of 250 to 425 mg per dose and 500 to 850 a day.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set fixed_mg_low = 500,
       fixed_mg_high = 500,
       freq_en = $f$500 mg once daily, with or after meals; after 10 to 15 days the dose is adjusted to blood glucose; maximum 2,000 mg a day in two or three divided doses, from 10 years of age$f$,
       freq_ar = $fa$٥٠٠ مجم مرة واحدة يوميًا مع الطعام أو بعده؛ تُعدَّل الجرعة بعد ١٠ إلى ١٥ يومًا حسب سكر الدم؛ بحد أقصى ٢٠٠٠ مجم يوميًا على جرعتين أو ثلاث، من عمر ١٠ سنوات$fa$,
       source_publisher = 'EDA (Central Administration for Pharmaceutical Care)',
       source_title = 'Metformin 1000 mg film-coated tablets (Metformin Tablet, BP 2021)',
       source_label_id = 'EDA 34842',
       source_url = null,
       source_section = '4.2 Posology and method of administration - Paediatric population',
       source_quote = $q$The usual starting dose is 500 mg metformin once daily, given during or after meals.$q$,
       source_retrieved = '2026-12-08',
       note_en = note_en || $n$ Re-sourced 2026-12-08 (dose-0256): the numbers had come from the Egyptian leaflet while the excerpt, publisher, title, label id and URL all pointed at the US DailyMed label. It now cites EDA 34842, section 4.2 Paediatric population, whose next sentence sets the ceiling: the maximum recommended dose of metformin is 2 g daily, taken as 2 or 3 divided doses. The 850 is dropped because neither document states it; the 10-to-15-day review before any increase is the leaflet's.$n$,
       note_ar = coalesce(note_ar, '') || $na$ أُعيد ربط المصدر ٢٠٢٦-١٢-٠٨ (dose-0256): كانت الأرقام من النشرة المصرية بينما الاقتباس والناشر والعنوان ومعرّف النشرة والرابط كلها إلى نشرة أمريكية. القاعدة الآن تستند إلى نشرة EDA 34842، القسم ٤٫٢ (Paediatric population)، وجملتها التالية تحدد السقف: أقصى جرعة موصى بها ٢ جم يوميًا على جرعتين أو ثلاث. وأُسقط رقم ٨٥٠ لأنه غير مذكور في أي من النشرتين؛ والمراجعة بعد ١٠ إلى ١٥ يومًا قبل أي زيادة هي نص النشرة.$na$
 where id = 299;

update public.dose_rule
   set review_status = 'approved',
       ingredient_approved_by = 'Moataz Younes',
       ingredient_approved_at = '2026-12-08T08:35:48+02:00'
 where id = 299 and review_status = 'pending';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('metformin', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'metformin'),
        $note$Rule 299 re-sourced to EDA 34842 and set to that leaflet's paediatric schedule. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select id, fixed_mg_low, fixed_mg_high, max_daily_mg, per, review_status, source_label_id, length(source_quote) as chars from public.dose_rule where id = 299;
select ingredient_key, rule_count, approved_count from public.dose_approval_public where ingredient_key = 'metformin';
