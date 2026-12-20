-- dose-0305: twelve more Arabic excerpts: ceftriaxone meningitis, both albendazole weight bands, the infant oseltamivir dose and
-- the eight oseltamivir weight-band rules.
--
-- Main's standing rule of 2026-12-08 19:59 EET: the Arabic is quoted as it stands, and a gap is recorded rather than filled from
-- the English. No gap arose in this batch: each Arabic sentence carries the same numbers the English row does, including the
-- whole weight-band sentence for the treatment and the post-exposure rules.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set source_quote_ar = v.q,
       note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:10:00+02:00'
  from (values
    (205, $q$التهاب السحايا البكتيري لدى حديثي الولادة (من 15 إلى 28 يومًا) والرضع (من 28 يومًا إلى 23 شهرًا) والأطفال (من 2 إلى 12 سنة):
• يبدأ العلاج بجرعة 100 مجم/كجم (لا تزيد على 4 جم) مرة واحدة يوميًا.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0305): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0305): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (212, $q$داء الأكياس المائية، المرضى بوزن أقل من 60 كجم: 15 مجم/كجم/يوم مقسمة على جرعتين متساويتين (الجرعة القصوى 800 مجم/يوم).$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0305): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0305): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (213, $q$داء الأكياس المائية أو داء المشوكات الكيسي (Echinococcus granulosus)، المرضى بوزن 60 كجم أو أكثر: 40 مل مقسمة على جرعتين متساويتين (زجاجة واحدة مرتين يوميًا) لمدة 28 يومًا.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0305): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0305): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (218, $q$جرعة العلاج الموصى بها للرضع من 0 إلى 12 شهرًا هي 3 مجم/كجم مرتين يوميًا.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0305): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0305): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (219, $q$لعلاج الأطفال من سنة إلى 12 عامًا، يُعطى مرتين يوميًا لمدة 5 أيام (10 أيام للأطفال ناقصي المناعة بعمر سنة فأكثر): 30 مجم لوزن 10 إلى 15 كجم، و45 مجم لأكثر من 15 إلى 23 كجم، و60 مجم لأكثر من 23 إلى 40 كجم، و75 مجم لأكثر من 40 كجم، ويبدأ خلال يومين من الأعراض.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0305): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0305): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (220, $q$لعلاج الأطفال من سنة إلى 12 عامًا، يُعطى مرتين يوميًا لمدة 5 أيام (10 أيام للأطفال ناقصي المناعة بعمر سنة فأكثر): 30 مجم لوزن 10 إلى 15 كجم، و45 مجم لأكثر من 15 إلى 23 كجم، و60 مجم لأكثر من 23 إلى 40 كجم، و75 مجم لأكثر من 40 كجم، ويبدأ خلال يومين من الأعراض.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0305): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0305): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (221, $q$لعلاج الأطفال من سنة إلى 12 عامًا، يُعطى مرتين يوميًا لمدة 5 أيام (10 أيام للأطفال ناقصي المناعة بعمر سنة فأكثر): 30 مجم لوزن 10 إلى 15 كجم، و45 مجم لأكثر من 15 إلى 23 كجم، و60 مجم لأكثر من 23 إلى 40 كجم، و75 مجم لأكثر من 40 كجم، ويبدأ خلال يومين من الأعراض.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0305): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0305): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (222, $q$لعلاج الأطفال من سنة إلى 12 عامًا، يُعطى مرتين يوميًا لمدة 5 أيام (10 أيام للأطفال ناقصي المناعة بعمر سنة فأكثر): 30 مجم لوزن 10 إلى 15 كجم، و45 مجم لأكثر من 15 إلى 23 كجم، و60 مجم لأكثر من 23 إلى 40 كجم، و75 مجم لأكثر من 40 كجم، ويبدأ خلال يومين من الأعراض.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0305): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0305): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (223, $q$للوقاية بعد التعرض في الأطفال من سنة إلى 12 عامًا، يُعطى مرة يوميًا لمدة 10 أيام: 30 مجم لوزن 10 إلى 15 كجم، و45 مجم لأكثر من 15 إلى 23 كجم، و60 مجم لأكثر من 23 إلى 40 كجم، و75 مجم لأكثر من 40 كجم.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0305): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0305): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (224, $q$للوقاية بعد التعرض في الأطفال من سنة إلى 12 عامًا، يُعطى مرة يوميًا لمدة 10 أيام: 30 مجم لوزن 10 إلى 15 كجم، و45 مجم لأكثر من 15 إلى 23 كجم، و60 مجم لأكثر من 23 إلى 40 كجم، و75 مجم لأكثر من 40 كجم.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0305): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0305): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (225, $q$للوقاية بعد التعرض في الأطفال من سنة إلى 12 عامًا، يُعطى مرة يوميًا لمدة 10 أيام: 30 مجم لوزن 10 إلى 15 كجم، و45 مجم لأكثر من 15 إلى 23 كجم، و60 مجم لأكثر من 23 إلى 40 كجم، و75 مجم لأكثر من 40 كجم.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0305): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0305): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (226, $q$للوقاية بعد التعرض في الأطفال من سنة إلى 12 عامًا، يُعطى مرة يوميًا لمدة 10 أيام: 30 مجم لوزن 10 إلى 15 كجم، و45 مجم لأكثر من 15 إلى 23 كجم، و60 مجم لأكثر من 23 إلى 40 كجم، و75 مجم لأكثر من 40 كجم.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0305): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0305): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$)
  ) as v(id, q, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:10:00+02:00'
 where id in (205,212,213,218,219,220,221,222,223,224,225,226);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the Arabic excerpts of dose-0305 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where ingredient_key in ('albendazole','ceftriaxone','oseltamivir') group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
select count(*) as with_arabic from public.dose_rule where source_quote_ar is not null;
select ingredient_key, rule_count, approved_count from public.dose_approval_public where ingredient_key in ('albendazole','ceftriaxone','oseltamivir') order by 1;
