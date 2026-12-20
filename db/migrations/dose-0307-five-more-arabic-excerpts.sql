-- dose-0307: five more Arabic excerpts: famotidine's starting dose for both tablet rules, meloxicam injection and suppository, and
-- the diclofenac rectal run that was narrowed to 75-150 mg earlier today.
--
-- Main's standing rule of 2026-12-08 19:59 EET. No gap arose; the diclofenac run is the same four bullets the English excerpt
-- carries, from the general population starting dose through the 150 mg ceiling.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set source_quote_ar = v.q,
       note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:20:00+02:00'
  from (values
    (334, $q$بدء العلاج: الجرعة الموصى بها هي 40 مجم من فاموتيدين يوميًا عند النوم.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0307): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0307): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (335, $q$بدء العلاج: الجرعة الموصى بها هي 40 مجم من فاموتيدين يوميًا عند النوم.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0307): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0307): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (352, $q$الجرعة حقنة واحدة 15 مجم مرة واحدة يوميًا.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0307): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0307): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (353, $q$التهاب المفاصل الروماتويدي والتهاب الفقار اللاصق: 15 ملجم يوميًا (تحميلة 15 ملجم)؛ وبحسب الاستجابة قد تُخفض إلى تحميلة 7.5 ملجم يوميًا. لا تتجاوز 15 ملجم يوميًا.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0307): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0307): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (360, $q$عموم السكان: الجرعة اليومية الابتدائية الموصى بها هي 100 إلى 150 مجم.
• في الحالات الأخف، وكذلك للعلاج طويل الأمد، يكفي عادة 75 إلى 100 مجم يوميًا.
• يجب عمومًا تقسيم الجرعة اليومية الكلية إلى 2 جرعة إلى 3 جرعات.
• لكبت الألم الليلي والتيبس الصباحي، يمكن استكمال العلاج بالأقراص أثناء النهار بإعطاء تحميلة وقت النوم (حتى جرعة يومية قصوى إجمالية 150 مجم).$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0307): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0307): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$)
  ) as v(id, q, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:20:00+02:00'
 where id in (334,335,352,353,360);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the Arabic excerpts of dose-0307 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where ingredient_key in ('diclofenac','famotidine','meloxicam') group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select count(*) as with_arabic from public.dose_rule where source_quote_ar is not null;
select ingredient_key, rule_count, approved_count from public.dose_approval_public where ingredient_key in ('diclofenac','famotidine','meloxicam') order by 1;
