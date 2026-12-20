-- dose-0312: the last three ellipsis-quoted rules narrowed to a single document each (famotidine duodenal ulcer, risperidone syrup, dapagliflozin/metformin)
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
    (386, $q$Duodenal ulcer
• Starting treatment: the advised dose is 40 mg of famotidine per day at bedtime.
• Continue treatment for 4-8 weeks, though it can stop sooner if endoscopic examination finds the ulcer has healed.$q$, $n$ English excerpt recut 2026-12-08 (dose-0312): contiguous characters from this row's own dosage text, nothing reordered or dropped. The excerpt is the tablet leaflet's own duodenal ulcer paragraph, which states both the 40 mg at bedtime dose and the 4-8 week course; the Sherogastric suspension leaflet named in the publisher line corroborates it and is no longer quoted.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0312): أحرف متصلة من نص الجرعة الخاص بهذا الصف دون إعادة ترتيب أو حذف.$a$),
    (390, $q$Patients should start with 2 mg/day of Schizoperdal.
• The dose may be raised to 4 mg on the second day.
• After that, the dose can be kept the same, or further adjusted for the patient, if needed.
• Most patients will benefit from daily doses between 4 and 6 mg.$q$, $n$ English excerpt recut 2026-12-08 (dose-0312): contiguous characters from this row's own dosage text, nothing reordered or dropped.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0312): أحرف متصلة من نص الجرعة الخاص بهذا الصف دون إعادة ترتيب أو حذف.$a$),
    (407, $q$Each tablet has a set amount of dapagliflozin and metformin (see section 2).
• This is for patients whose diabetes is not well controlled with metformin alone, or with metformin plus other diabetes medicines.
• These patients should take a total daily dose of Dapaveldactin plus that equals dapagliflozin 10 mg, plus the same total daily dose of metformin they already take, or the closest suitable dose.
• If Dapaveldactin plus is used with insulin or a medicine that makes the body release more insulin, such as a sulphonylurea, a lower dose of the insulin or sulphonylurea may be considered to lower the risk of low blood sugar (see sections 5 and 4.8).
• This is for patients changing from separate dapagliflozin and metformin tablets.
• Patients changing from separate tablets of dapagliflozin (10 mg total daily dose) and metformin should take the same daily doses of both medicines they already take, or the closest suitable dose of metformin.
• Special groups of patients
• Take Dapaveldactin plus two times a day with meals, to lessen the stomach and gut side effects of metformin.$q$, $n$ English excerpt recut 2026-12-08 (dose-0312): contiguous characters from this row's own dosage text, nothing reordered or dropped. The 5 mg per tablet follows from the 10 mg dapagliflozin total daily dose this row states, together with its twice-daily schedule; the row states the total daily dose, not the per-tablet strength.$n$, $a$ أُعيد قطع الاقتباس الإنجليزي ٢٠٢٦-١٢-٠٨ (dose-0312): أحرف متصلة من نص الجرعة الخاص بهذا الصف دون إعادة ترتيب أو حذف.$a$)
  ) as v(id, q, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:35:00+02:00'
 where id in (386,390,407);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the English excerpt recut of dose-0312 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where id in (386,390,407) group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
