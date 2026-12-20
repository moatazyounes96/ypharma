-- dose-0280: rule 282's excerpt rebuilt from the label's table row, per the user's decision of 2026-12-08 18:31.
--
-- The stored excerpt read "CrCl ≤50 mL/min ... 15 mg once daily Take with evening meal", with a literal "..." standing
-- in for the table's footnote. In the printed table the row is one row of cells - condition, dose, timing - and the
-- footnote sits outside it. So the excerpt is the row's cells in reading order, as printed:
-- "CrCl ≤50 mL/min‡ 15 mg once daily Take with evening meal"
-- The condition the rule stores, creatinine clearance 50 mL/min or less, is exactly what the row prints; it is not
-- being narrowed to the 30-to-50 band the narrative sentence elsewhere in the label uses.
--
-- The table's own footnote to the ‡ is recorded in this rule's note rather than in the excerpt, because it is not
-- inside the row: patients with CrCl <30 mL/min were not studied, but administration of XARELTO is expected to give
-- serum concentrations of rivaroxaban similar to those in patients with moderate renal impairment (CrCl 30 to
-- <50 mL/min).
--
-- No number changed: 15 mg once daily with the evening meal.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;
update public.dose_rule
   set source_quote = $q$CrCl ≤50 mL/min‡ 15 mg once daily Take with evening meal$q$,
       source_section = '2.1 Recommended Dosage in Adults (Table 1: Recommended Dosage in Adults)',
       review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T08:35:48+02:00',
       note_en = note_en || $n$ Excerpt rebuilt 2026-12-08 (dose-0280) from the label's table row: the condition cell, the dose cell and the timing cell in reading order, as printed. The old copy put a literal "..." in place of the table footnote. The footnote itself belongs to the table, not to the row, so it is recorded here: patients with CrCl <30 mL/min were not studied, but administration of XARELTO is expected to give serum concentrations of rivaroxaban similar to those in patients with moderate renal impairment (CrCl 30 to <50 mL/min). The row prints "CrCl ≤50 mL/min", so the rule's own condition stands unchanged.$n$,
       note_ar = coalesce(note_ar, '') || $na$ أُعيد بناء المقتطف ٢٠٢٦-١٢-٠٨ (dose-0280) من سطر الجدول في النشرة: خانة الشرط وخانة الجرعة وخانة التوقيت بترتيب القراءة كما طُبعت. وكانت النسخة القديمة تضع "..." مكان حاشية الجدول. والحاشية تخص الجدول لا السطر، فمكانها هنا: المرضى ذوو تصفية كرياتينين أقل من ٣٠ مل/دقيقة لم يُدرَسوا، ويُتوقع أن يعطي XARELTO تركيزات مصل مشابهة لتلك في القصور الكلوي المتوسط (٣٠ إلى أقل من ٥٠ مل/دقيقة). والسطر يطبع "CrCl ≤50 mL/min"، فشرط القاعدة قائم كما هو.$na$
 where id = 282;
insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('rivaroxaban', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'rivaroxaban'),
        $note$Rule 282 excerpt rebuilt from the label's table row cells (dose-0280). Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at, rules_version = excluded.rules_version, note = excluded.note;
set constraints all immediate;
commit;
select public.dose_check_approval_record();
select id, review_status, source_quote from public.dose_rule where id = 282;
select review_status, count(*) from public.dose_rule group by 1 order by 1;
