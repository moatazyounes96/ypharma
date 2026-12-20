-- dose-0278: rule 298's excerpt restored to the label's own bulleted dosage lines.
--
-- The stored excerpt joined the three dosage bullets with literal "..." markers that are not in the document. It now
-- reads as printed, contiguous, bullets and section references included:
-- "Starting dose: 500 mg orally twice a day or 850 mg once a day, with meals ( 2.1 ) • Increase the dose in
-- increments of 500 mg weekly or 850 mg every 2 weeks, up to a maximum dose of 2,550 mg per day, given in divided
-- doses ( 2.1 ) • Doses above 2,000 mg may be better tolerated given 3 times a day with meals ( 2.1 )"
-- No number changed: 500 mg start, 2,550 mg ceiling, 2,000 mg above which three times a day is better tolerated.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;
update public.dose_rule
   set source_quote = $q$Starting dose: 500 mg orally twice a day or 850 mg once a day, with meals ( 2.1 ) • Increase the dose in increments of 500 mg weekly or 850 mg every 2 weeks, up to a maximum dose of 2,550 mg per day, given in divided doses ( 2.1 ) • Doses above 2,000 mg may be better tolerated given 3 times a day with meals ( 2.1 )$q$,
       note_en = note_en || $n$ Excerpt restored 2026-12-08 (dose-0278): the old copy joined the label's three dosage bullets with literal "..." markers that are not in the document. It now reads as printed. No number changed.$n$,
       note_ar = coalesce(note_ar, '') || $na$ أُعيد المقتطف ٢٠٢٦-١٢-٠٨ (dose-0278): كانت النسخة القديمة تصل بين نقاط الجرعة الثلاث بعلامات "..." ليست في المستند. وهو الآن كما طُبع. ولم يتغير أي رقم.$na$
 where id = 298;
insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('metformin', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'metformin'),
        $note$Rule 298 excerpt restored to the label's bulleted dosage lines. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at, rules_version = excluded.rules_version, note = excluded.note;
set constraints all immediate;
commit;
select id, review_status, length(source_quote) as chars from public.dose_rule where id = 298;
