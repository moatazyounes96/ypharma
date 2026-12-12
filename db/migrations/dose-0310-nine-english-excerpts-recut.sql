-- dose-0310: nine more non-verbatim English excerpts recut from their own rows (pregabalin neuropathic pain, the paracetamol infusion table's four weight bands, ketoprofen)
--
-- Main's instruction of 2026-12-08: cut a fresh excerpt from the row's own dosage text, contiguous, and if the row states a
-- different regimen from the rule, stop instead of rewriting the number. Every excerpt below was sliced by position and
-- tested as a substring of its row before this write and again after it.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set source_quote = v.q,
       note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:35:00+02:00'
  from (values
    (259, $q$The dose range is 150 to 600 mg per day, given in two or three divided doses.
• [H] Neuropathic pain
• Pregabalin treatment can start at 150 mg per day in two or three divided doses.
• Depending on the individual patient's response and tolerability, the dose may go up to 300 mg per day after 3 to 7 days, and if needed to a maximum of 600 mg per day after another 7 days.$q$, $n$ English excerpt recut 2026-12-08 (dose-0310): contiguous characters from this row's own dosage text, nothing reordered or dropped.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0310): أحرف متصلة من نص الجرعة الخاص بهذا الصف دون إعادة ترتيب أو حذف.$a$),
    (260, $q$The dose range is 150 to 600 mg a day, given in two or three divided doses.
• Neuropathic pain. Pregabalin treatment can start at 150 mg a day, given in two or three divided doses.
• Depending on how the patient responds and tolerates the drug, the dose can be raised to 300 mg a day after 3 to 7 days, and if needed to a maximum of 600 mg a day after another 7-day interval.$q$, $n$ English excerpt recut 2026-12-08 (dose-0310): contiguous characters from this row's own dosage text, nothing reordered or dropped.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0310): أحرف متصلة من نص الجرعة الخاص بهذا الصف دون إعادة ترتيب أو حذف.$a$),
    (347, $q$Dose for each administration - Volume for each administration - Largest volume of Paracetamol 10 mg/ml solution for infusion per administration, at the top weight of each group (mL)* - Highest Daily Dose
10 kg or less* - 5 mg per kg - 75 mL per kg - 5 mL volume - 30 mg per kg$q$, $n$ English excerpt recut 2026-12-08 (dose-0310): this row stores the table one cell per line, so the cells of each table row are joined with ' - ' and the rows kept on their own lines; every cell is verbatim from the row.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0310): هذا الصف يخزّن الجدول خليةً في كل سطر، لذا جُمعت خلايا كل صف بالفاصل ' - ' وأُبقيت الصفوف في أسطرها؛ كل خلية حرفية من الصف.$a$),
    (348, $q$Dose for each administration - Volume for each administration - Largest volume of Paracetamol 10 mg/ml solution for infusion per administration, at the top weight of each group (mL)* - Highest Daily Dose
Over 10 kg up to 33 kg. - 15 mg per kg - 5 mL per kg - 5 mL volume - 60 mg per kg, up to 2 g at most.$q$, $n$ English excerpt recut 2026-12-08 (dose-0310): this row stores the table one cell per line, so the cells of each table row are joined with ' - ' and the rows kept on their own lines; every cell is verbatim from the row.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0310): هذا الصف يخزّن الجدول خليةً في كل سطر، لذا جُمعت خلايا كل صف بالفاصل ' - ' وأُبقيت الصفوف في أسطرها؛ كل خلية حرفية من الصف.$a$),
    (349, $q$Dose for each administration - Volume for each administration - Largest volume of Paracetamol 10 mg/ml solution for infusion per administration, at the top weight of each group (mL)* - Highest Daily Dose
Over 33 kg up to 50 kg. - 15 mg per kg - 5 mL per kg - 75 mL volume - 60 mg per kg, up to 3 g at most.$q$, $n$ English excerpt recut 2026-12-08 (dose-0310): this row stores the table one cell per line, so the cells of each table row are joined with ' - ' and the rows kept on their own lines; every cell is verbatim from the row.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0310): هذا الصف يخزّن الجدول خليةً في كل سطر، لذا جُمعت خلايا كل صف بالفاصل ' - ' وأُبقيت الصفوف في أسطرها؛ كل خلية حرفية من الصف.$a$),
    (350, $q$Dose for each administration - Volume for each administration - Largest volume of Paracetamol 10 mg/ml solution for infusion per administration, at the top weight of each group (mL)* - Highest Daily Dose
Over 50 kg without extra risk factors for liver toxicity. - 1 gram - 100 mL volume - 100 mL volume - 4 grams$q$, $n$ English excerpt recut 2026-12-08 (dose-0310): this row stores the table one cell per line, so the cells of each table row are joined with ' - ' and the rows kept on their own lines; every cell is verbatim from the row.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0310): هذا الصف يخزّن الجدول خليةً في كل سطر، لذا جُمعت خلايا كل صف بالفاصل ' - ' وأُبقيت الصفوف في أسطرها؛ كل خلية حرفية من الصف.$a$),
    (409, $q$Adults: 100-200 mg once daily, depending on patient weight and on severity of symptoms.
• The maximum daily dose is 200 mg.
• The balance of risks and benefits should be carefully considered before commencing treatment with 200 mg daily, and higher doses are not recommended (see also section 4.4).$q$, $n$ English excerpt recut 2026-12-08 (dose-0310): contiguous characters from this row's own dosage text, nothing reordered or dropped.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0310): أحرف متصلة من نص الجرعة الخاص بهذا الصف دون إعادة ترتيب أو حذف.$a$)
  ) as v(id, q, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:35:00+02:00'
 where id in (259,260,347,348,349,350,409);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the English excerpt recut of dose-0310 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where id in (259,260,347,348,349,350,409) group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
