-- dose-0302: the first Arabic excerpts, cut from each row's own dosage_ar.
--
-- dose-0300 added the column; this fills it for eleven rules, in product-coverage order, so the Arabic card stops quoting the
-- English text. Each slice is the row's own Arabic passage for that indication, taken as a contiguous run and checked as a
-- substring of that row's dosage_ar before this file was written.
--
-- The English and Arabic rows do not always say the same thing. Rule 234 (atorvastatin, HoFH) is the example found here: its
-- English row states a 10 to 80 mg range for HoFH, while the Arabic row gives only the 10 to 20 mg starting dose for that
-- indication and states the 10 to 80 mg range in the adult section. So 234 gets no Arabic excerpt in this migration; it is
-- reported to main instead, because the two languages disagree and that is not mine to settle by picking one.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set source_quote_ar = v.q,
       note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T19:55:00+02:00'
  from (values
    (196, $q$التهاب الجيوب الأنفية البكتيري الحاد (6 أشهر فأكثر): 10 مجم/كجم مرة واحدة يوميًا لمدة 3 أيام.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0302): cut from this row's own dosage_ar text and checked as a substring of it, so the Arabic card quotes the Arabic text instead of the English one.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0302): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله، لتقتبس البطاقة العربية النص العربي بدل الإنجليزي.$a$),
    (197, $q$التهاب الأذن الوسطى الحاد (عمر 6 أشهر فأكثر): 30 مجم/كجم جرعة واحدة، أو 10 مجم/كجم مرة واحدة يوميًا لمدة 3 أيام، أو 10 مجم/كجم في اليوم 1 ثم 5 مجم/كجم/يوم في الأيام 2 إلى 5.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0302): cut from this row's own dosage_ar text and checked as a substring of it, so the Arabic card quotes the Arabic text instead of the English one.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0302): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله، لتقتبس البطاقة العربية النص العربي بدل الإنجليزي.$a$),
    (198, $q$الالتهاب الرئوي المكتسب من المجتمع (6 أشهر فأكثر): 10 مجم/كجم في اليوم 1 ثم 5 مجم/كجم مرة واحدة يوميًا في الأيام 2 إلى 5؛ ولم يُثبت نظاما 3 أيام ويوم واحد للالتهاب الرئوي، ولم يُثبت نظاما 5 أيام ويوم واحد للتهاب الجيوب الأنفية.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0302): cut from this row's own dosage_ar text and checked as a substring of it, so the Arabic card quotes the Arabic text instead of the English one.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0302): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله، لتقتبس البطاقة العربية النص العربي بدل الإنجليزي.$a$),
    (199, $q$التهاب البلعوم أو التهاب اللوزتين (سنتان فأكثر): 12 مجم/كجم مرة واحدة يوميًا لمدة 5 أيام؛ والحدود القصوى اليومية موجودة في جداول الوزن.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0302): cut from this row's own dosage_ar text and checked as a substring of it, so the Arabic card quotes the Arabic text instead of the English one.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0302): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله، لتقتبس البطاقة العربية النص العربي بدل الإنجليزي.$a$),
    (204, $q$العدوى الخطيرة: 50-75 مجم/كجم يوميًا (لا تزيد عن 2 جم)، مرة واحدة أو بجرعات مقسمة كل 12 ساعة.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0302): cut from this row's own dosage_ar text and checked as a substring of it, so the Arabic card quotes the Arabic text instead of the English one.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0302): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله، لتقتبس البطاقة العربية النص العربي بدل الإنجليزي.$a$),
    (232, $q$الجرعة الموصى بها في المرضى البالغين جرعة بدء أتورستات الموصى بها هي 10 مجم إلى 20 مجم مرة واحدة يوميًا.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0302): cut from this row's own dosage_ar text and checked as a substring of it, so the Arabic card quotes the Arabic text instead of the English one.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0302): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله، لتقتبس البطاقة العربية النص العربي بدل الإنجليزي.$a$),
    (233, $q$الجرعة الموصى بها لدى المرضى الأطفال بعمر 10 سنوات فأكثر المصابين بفرط كوليسترول الدم العائلي متغاير الزيجوت (HeFH) جرعة البدء الموصى بها من أتورستات هي 10 مجم مرة واحدة يوميًا.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0302): cut from this row's own dosage_ar text and checked as a substring of it, so the Arabic card quotes the Arabic text instead of the English one.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0302): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله، لتقتبس البطاقة العربية النص العربي بدل الإنجليزي.$a$),
    (238, $q$لعلاج الألم أو عسر الطمث الأولي، الجرعة الموصى بها هي 50 مجم 3 مرات في اليوم.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0302): cut from this row's own dosage_ar text and checked as a substring of it, so the Arabic card quotes the Arabic text instead of the English one.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0302): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله، لتقتبس البطاقة العربية النص العربي بدل الإنجليزي.$a$),
    (239, $q$لتخفيف الفصال العظمي، الجرعة الموصى بها هي 100 إلى 150 مجم/يوم بجرعات مقسمة، 50 مجم 2 مرة في اليوم أو 3 مرات في اليوم.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0302): cut from this row's own dosage_ar text and checked as a substring of it, so the Arabic card quotes the Arabic text instead of the English one.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0302): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله، لتقتبس البطاقة العربية النص العربي بدل الإنجليزي.$a$),
    (240, $q$لتخفيف التهاب المفاصل الروماتويدي، الجرعة الموصى بها هي 150 إلى 200 مجم/يوم بجرعات مقسمة، 50 مجم 3 مرات في اليوم أو 4 مرات في اليوم.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0302): cut from this row's own dosage_ar text and checked as a substring of it, so the Arabic card quotes the Arabic text instead of the English one.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0302): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله، لتقتبس البطاقة العربية النص العربي بدل الإنجليزي.$a$),
    (351, $q$أمبول واحد مرة واحدة (أو في الحالات الشديدة مرتين) يوميًا عن طريق الحقن العضلي العميق داخل الألوية في الربع العلوي الخارجي.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0302): cut from this row's own dosage_ar text and checked as a substring of it, so the Arabic card quotes the Arabic text instead of the English one.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0302): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله، لتقتبس البطاقة العربية النص العربي بدل الإنجليزي.$a$)
  ) as v(id, q, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T19:55:00+02:00'
 where id in (196,197,198,199,204,232,233,238,239,240,351);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the Arabic excerpt of dose-0302 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where ingredient_key in ('atorvastatin','azithromycin','ceftriaxone','diclofenac') group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
select count(*) as rules_with_arabic_excerpt from public.dose_rule where source_quote_ar is not null;
select ingredient_key, rule_count, approved_count from public.dose_approval_public where ingredient_key in ('atorvastatin','azithromycin','ceftriaxone','diclofenac') order by 1;
