-- dose-0306: four more Arabic excerpts: esomeprazole symptomatic GERD and erosive oesophagitis healing, the glimepiride ceiling and
-- the rosuvastatin titration run.
--
-- Main's standing rule of 2026-12-08 19:59 EET. No gap arose: the Arabic carries the same numbers, and for rosuvastatin it carries
-- the same four-bullet run the English excerpt quotes, from the starting dose through the 40 mg ceiling.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set source_quote_ar = v.q,
       note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:15:00+02:00'
  from (values
    (241, $q$علاج أعراض GERD دون التهاب المريء: 20 مجم مرة يوميًا.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0306): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0306): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (242, $q$التئام التهاب المريء التآكلي: 20 مجم أو 40 مجم1 مرة واحدة يوميًا، من 4 إلى 8 أسابيع2.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0306): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0306): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (247, $q$أقصى جرعة موصى بها هي 6 مجم جليمبيريد يوميًا.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0306): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0306): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (266, $q$علاج فرط كوليسترول الدم: الجرعة الابتدائية الموصى بها هي 5 أو 10 مجم عن طريق الفم مرة واحدة يوميًا لدى كل من المرضى الذين لم يسبق لهم تناول الستاتينات أو المرضى المحوّلين من مثبط آخر لإنزيم HMG CoA ريداكتاز.
• ينبغي أن يأخذ اختيار جرعة البدء في الاعتبار مستوى الكوليسترول لدى المريض الفردي وخطر القلب والأوعية الدموية المستقبلي وكذلك خطر التفاعلات الضارة المحتمل (انظر أدناه).
• يمكن تعديل الجرعة إلى مستوى الجرعة التالي بعد 4 أسابيع، عند الضرورة (انظر القسم 5.1).
• في ضوء زيادة معدل الإبلاغ عن التفاعلات الضارة مع جرعة 40 مجم مقارنة بالجرعات الأقل (انظر القسم 4.8)، يجب النظر في معايرة نهائية حتى الجرعة القصوى 40 مجم فقط لدى مرضى فرط كوليسترول الدم الشديد ذوي الخطر القلبي الوعائي العالي (خاصة أولئك المصابين بفرط كوليسترول الدم العائلي)، الذين لا يحققون هدف علاجهم على 20 مجم، والذين ستجرى لهم متابعة روتينية (انظر القسم 4.4).$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0306): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0306): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$)
  ) as v(id, q, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:15:00+02:00'
 where id in (241,242,247,266);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the Arabic excerpts of dose-0306 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where ingredient_key in ('esomeprazole','glimepiride','rosuvastatin') group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select count(*) as with_arabic from public.dose_rule where source_quote_ar is not null;
select ingredient_key, rule_count, approved_count from public.dose_approval_public where ingredient_key in ('esomeprazole','glimepiride','rosuvastatin') order by 1;
