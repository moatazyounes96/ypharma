-- dose-0308: the last three Arabic excerpts: the two levofloxacin infusion tables and pantoprazole's intravenous regimen.
--
-- Main's standing rule of 2026-12-08 19:59 EET. Row 2877 carries its table one cell per line, so each table row's cells are
-- joined with " - " and the rows kept on their own lines, the same shape main accepted for the English excerpt of rule 357.
-- Row 1843 arrives flattened, so the narrowest contiguous run is used and the note names what it leaves unsupported.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set source_quote_ar = v.q,
       note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:25:00+02:00'
  from (values
    (356, $q$الالتهاب الرئوي المكتسب من المجتمع 500 mg مرة أو مرتين يوميًا 7 – 14 يومًا التهاب الحويضة والكلية الحاد 500 mg مرة يوميًا 7 – 10 أيام عدوى المسالك
• البولية المعقدة 500 mg مرة يوميًا 7 – 14 يومًا التهاب البروستاتا البكتيري المزمن. 500 mg مرة يوميًا 28 يومًا عدوى الجلد والأنسجة الرخوة المعقدة 500 mg مرة أو مرتين يوميًا 7 – 14 يومًا.
• الجمرة الخبيثة الاستنشاقية 500 mg مرة يوميًا 8 أسابيع$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0308): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0308): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (357, $q$الالتهاب الرئوي المكتسب من المجتمع - 500 مجم مرة أو مرتين يوميًا. - 14 يومًا من العلاج
التهاب الحويضة والكلية الحاد - 500 مجم مرة واحدة يوميًا. - 10 أيام
عدوى المسالك البولية المعقدة. - 500 مجم مرة واحدة يوميًا. - 14 يومًا من العلاج
عدوى الجلد والأنسجة الرخوة المعقدة / عدوى الجلد وتراكيب الجلد المعقدة. - 500 مجم مرة أو مرتين يوميًا. - 14 يومًا من العلاج$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0308): this row carries its table one cell per line, so the cells of each table row are joined with ' - ' and the rows kept on their own lines; every cell is verbatim from the row.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0308): هذا الصف يحمل جدوله خليةً في كل سطر، لذا جُمعت خلايا كل صف جدول بالفاصل ' - ' وأُبقيت الصفوف في أسطرها؛ كل خلية حرفية من الصف.$a$),
    (358, $q$يوصى بالإعطاء الوريدي لـ Pantoprazole فقط إذا لم يكن الإعطاء الفموي مناسبًا.
• تتوفر بيانات عن الاستخدام الوريدي لمدة تصل إلى 7 أيام.
• لذلك، بمجرد أن يصبح العلاج عن طريق الفم ممكنًا، ينبغي إيقاف العلاج بـ Pantoprazole الوريدي وإعطاء 40 مجم pantoprazole عن طريق الفم بدلًا منه.
• الجرعة الموصى بها:
• قرحة المعدة والاثني عشر، التهاب المريء الارتجاعي:
• الجرعة الوريدية الموصى بها هي قارورة واحدة من Pantoprazole (40 مجم pantoprazole) يوميًا.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0308): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0308): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$)
  ) as v(id, q, ne, na)
 where r.id = v.id;

update public.dose_rule
   set note_en = coalesce(note_en, '') || ' The Arabic row for this product arrives flattened into running text, so the excerpt is the narrowest contiguous run covering the same indications and doses; it leaves the table''s own column boundaries unsupported, as the English excerpt of rule 356 does.',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:25:00+02:00'
 where id = 356;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:25:00+02:00'
 where id in (356,357,358);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the Arabic excerpts of dose-0308 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where ingredient_key in ('levofloxacin','pantoprazole') group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select count(*) as with_arabic, count(*) filter (where review_status='approved') as approved from public.dose_rule where source_quote_ar is not null;
select review_status, count(*) from public.dose_rule group by 1;
select ingredient_key, rule_count, approved_count from public.dose_approval_public where ingredient_key in ('levofloxacin','pantoprazole') order by 1;
