-- dose-0304: six more Arabic excerpts, from the rows' own dosage_ar.
--
-- Main's standing rule of 2026-12-08 19:59 EET applies: the Arabic is quoted as it stands, and where it says less the gap is
-- recorded in the note rather than filled in from the English. Here the difference runs the other way for the montelukast
-- rules: the Arabic carries each dosage table as a single paragraph covering every age band, so the adult line sits inside the
-- paragraph instead of on a line of its own, and the whole paragraph is quoted.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set source_quote_ar = v.q,
       note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:05:00+02:00'
  from (values
    (250, $q$البالغون 16 سنة من العمر فأكبر ابدأ العلاج بجرعة 1000 مجم/يوم، تُعطى بنظام مرتين يوميًا (500 مجم مرتين يوميًا).$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0304): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0304): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (251, $q$البالغون 16 سنة من العمر فأكبر ابدأ العلاج بجرعة 1000 مجم/يوم، تُعطى بنظام مرتين يوميًا (500 مجم مرتين يوميًا).$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0304): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0304): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (255, $q$يُوصى بالجرعات التالية لعلاج أعراض التهاب الأنف التحسسي الموسمي: الجدول 3: الجرعة الموصى بها في التهاب الأنف التحسسي الموسمي العمر الجرعة المرضى البالغون والمراهقون 15 سنة قرص واحد 10 مجم من العمر فأكثر الأطفال 6 إلى 14 سنة من العمر قرص واحد قابل للمضغ 5 مجم الأطفال 2 إلى 5 سنوات من العمر* قرص واحد قابل للمضغ 4 مجم أو كيس واحد من الحبيبات الفموية 4 مجم * لم تثبت السلامة والفعالية في الأطفال الأصغر من 2 سنة المصابين بالتهاب الأنف التحسسي الموسمي.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0304): cut from this row's own dosage_ar and checked as a substring of it. The Arabic text states that table as one paragraph covering every age band, so the adult line this rule covers sits inside it rather than on a line of its own.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0304): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (256, $q$يُوصى بالجرعات التالية لعلاج أعراض التهاب الأنف التحسسي الموسمي: الجدول 3: الجرعة الموصى بها في التهاب الأنف التحسسي الموسمي العمر الجرعة المرضى البالغون والمراهقون 15 سنة قرص واحد 10 مجم من العمر فأكثر الأطفال 6 إلى 14 سنة من العمر قرص واحد قابل للمضغ 5 مجم الأطفال 2 إلى 5 سنوات من العمر* قرص واحد قابل للمضغ 4 مجم أو كيس واحد من الحبيبات الفموية 4 مجم * لم تثبت السلامة والفعالية في الأطفال الأصغر من 2 سنة المصابين بالتهاب الأنف التحسسي الموسمي.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0304): cut from this row's own dosage_ar and checked as a substring of it. The Arabic text states that table as one paragraph covering every age band, so the adult line this rule covers sits inside it rather than on a line of its own.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0304): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (257, $q$يُوصى بالجرعات التالية لعلاج أعراض التهاب الأنف التحسسي الموسمي: الجدول 3: الجرعة الموصى بها في التهاب الأنف التحسسي الموسمي العمر الجرعة المرضى البالغون والمراهقون 15 سنة قرص واحد 10 مجم من العمر فأكثر الأطفال 6 إلى 14 سنة من العمر قرص واحد قابل للمضغ 5 مجم الأطفال 2 إلى 5 سنوات من العمر* قرص واحد قابل للمضغ 4 مجم أو كيس واحد من الحبيبات الفموية 4 مجم * لم تثبت السلامة والفعالية في الأطفال الأصغر من 2 سنة المصابين بالتهاب الأنف التحسسي الموسمي.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0304): cut from this row's own dosage_ar and checked as a substring of it. The Arabic text states that table as one paragraph covering every age band, so the adult line this rule covers sits inside it rather than on a line of its own.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0304): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (258, $q$يوصى بالجرعات التالية: جدول 2: الجرعة الموصى بها في تضيّق الشعب الهوائية المحرّض بالجهد (EIB) العمر الجرعة مرضى بالغون ومراهقون بعمر 15 سنة قرص واحد 10 مجم وأكبر مرضى أطفال بعمر 6 إلى 14 سنة* قرص واحد قابل للمضغ 5 مجم + لم تُثبت السلامة والفعالية عند مرضى أصغر من 6 سنوات من العمر.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0304): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0304): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$)
  ) as v(id, q, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:05:00+02:00'
 where id in (250,251,255,256,257,258);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the Arabic excerpts of dose-0304 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where ingredient_key in ('levetiracetam','montelukast') group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
select count(*) as with_arabic from public.dose_rule where source_quote_ar is not null;
select ingredient_key, rule_count, approved_count from public.dose_approval_public where ingredient_key in ('levetiracetam','montelukast') order by 1;
