-- dose-0292: moxifloxacin 275 - the excerpt is the label's own sentence, the renal bullet moves to the note;
-- and the temporary on-screen state of 386 and 390 is recorded on the rules themselves.
--
-- 386 and 390 were moved to dose_basis 'per_day' by dose-0291 because the leaflet states a daily amount.
-- Until the app stops passing dosesPerDay = 2 for a once-daily rule (DoseScreen.kt starts it at 2 and draws
-- no chooser when every rule's maximum is 1), those two cards show a halved per-dose line beside a correct
-- daily total. Main asked for that state to be on the record and for those two to be re-rendered first when
-- the app change lands.
--
-- The rule carried "The dose of moxifloxacin is 400 mg (orally) once every 24 hours ... No dosage adjustment
-- in patients with renal or hepatic impairment." Those are two separate places in the label: the first is
-- the opening sentence of section 2.1, the second is a bullet in the dosage table above it ("• No dosage
-- adjustment in patients with renal or hepatic impairment. ( 8.6 , 8.7 )"). An ellipsis joined them.
--
-- The excerpt is now the sentence, exactly as printed and verified as a substring of the label text. The
-- renal and hepatic point is not lost: it is in the note, where it belongs, because it is a statement about
-- adjustment rather than part of the dose sentence.
--
-- Numbers unchanged: 400 mg once every 24 hours, maximum 400 mg a day.
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set source_section = '2.1 Dosage in Adult Patients',
       source_quote = $q$The dose of moxifloxacin is 400 mg (orally) once every 24 hours.$q$,
       source_retrieved = '2026-12-08',
       note_en = coalesce(note_en, '') || $n$ Excerpt rebuilt 2026-12-08 (dose-0292): the previous excerpt joined the opening sentence of section 2.1 to a separate bullet in the dosage table with an ellipsis the label does not print. The excerpt is now the sentence alone, verified as a substring of the label text. The bullet it dropped said there is no dosage adjustment in patients with renal or hepatic impairment, and that is still true of this rule: the label states it in the table above section 2.1.$n$,
       note_ar = coalesce(note_ar, '') || $a$ أُعيد بناء الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0292): الاقتباس السابق ضمّ الجملة الأولى من القسم ٢٫١ إلى نقطة منفصلة في جدول الجرعة بعلامة حذف لا تطبعها النشرة. الاقتباس الآن هو الجملة وحدها، وقد تُحقّق منها كنص متصل داخل نص النشرة. النقطة المحذوفة كانت تقول إنه لا تعديل للجرعة في حالات القصور الكلوي أو الكبدي، وهذا ما تزال النشرة تذكره في الجدول السابق للقسم ٢٫١.$a$
 where id = 275;

update public.dose_rule
   set note_en = coalesce(note_en, '') || $n$ Temporary state on screen, recorded 2026-12-08 (dose-0291, dose-0292): this rule states a daily amount, and the app currently passes two doses a day for a once-daily rule (its own default, with no doses-per-day chooser drawn when the maximum is 1). The card therefore shows the daily total correctly and the per-dose line at half. When the app's default is fixed, re-render this rule first.$n$,
       note_ar = coalesce(note_ar, '') || $a$ حالة مؤقتة على الشاشة، مسجَّلة ٢٠٢٦-١٢-٠٨ (dose-0291، dose-0292): هذه القاعدة تذكر مبلغًا يوميًا، والتطبيق يمرّر حاليًا جرعتين في اليوم لقاعدة مرة واحدة يوميًا (وهو الافتراضي لديه، ولا يُعرض اختيار عدد الجرعات عندما يكون الحد الأقصى ١). فتعرض البطاقة المجموع اليومي صحيحًا وسطر الجرعة الواحدة بالنصف. وعند تصحيح الافتراضي في التطبيق، تُعاد هذه القاعدة أولًا.$a$
 where id in (386, 390);

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T18:46:00+02:00'
 where id in (275, 386, 390);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the excerpt rebuild of 2026-12-08 (dose-0292). Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version from public.dose_rule
         where ingredient_key in ('moxifloxacin','famotidine','risperidone') group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();

select id, review_status, source_section, source_quote from public.dose_rule where id = 275;

select id, review_status, dose_basis, right(note_en, 150) as tail from public.dose_rule where id in (386, 390) order by id;

select review_status, count(*) from public.dose_rule group by 1 order by 1;

select count(*) as approved_excerpts_with_ellipsis
  from public.dose_rule where review_status = 'approved' and source_quote like '%...%';

select ingredient_key, rule_count, approved_count,
       (approved_count > 0 and approved_count >= rule_count and approved_by is not null) as app_would_approve
  from public.dose_approval_public where ingredient_key in ('moxifloxacin','famotidine','risperidone') order by ingredient_key;
