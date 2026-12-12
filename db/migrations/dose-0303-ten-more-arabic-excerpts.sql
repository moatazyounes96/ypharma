-- dose-0303: ten more Arabic excerpts, each the row's own words for that indication.
--
-- Main's standing rule of 2026-12-08 19:59 EET: where the Arabic row says less than the English row, quote the Arabic as it
-- stands and record the gap in the note; never translate the English quote into Arabic and never assemble an Arabic sentence
-- from fragments. An Arabic card with a true but narrower quote plus a recorded gap is acceptable; an Arabic quote we wrote is
-- not. If the Arabic text contradicts the rule rather than saying less, stop and report, because that is where the Egyptian
-- text wins and the rule has to change.
--
-- Two of these carry a note beyond the standard one. 234 atorvastatin HoFH states the starting dose only in Arabic, with the
-- ceiling left to the adult section, so the rule's 80 rests on the English text of the same row. 217 ondansetron keeps a page
-- number inside the excerpt because that is what the row's contiguous run contains and nothing was removed from it.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set source_quote_ar = v.q,
       note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:00:00+02:00'
  from (values
    (200, $q$الجرعة اليومية الكلية لجميع أنواع العدوى هي 14 مجم/كجم، بحد أقصى للجرعة قدره 600 مجم في اليوم.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0303): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0303): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (201, $q$الأطفال (6 أشهر فأكثر): الجرعة الموصى بها 8 مجم/كجم/يوم من معلق SUPRAX الفموي، جرعة واحدة يوميًا أو جرعتين مقسمتين بمقدار 4 مجم/كجم كل 12 ساعة.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0303): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0303): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (209, $q$2 مجم/كجم/يوم بحد أقصى 40 مجم/يوم لمدة 3 أيام.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0303): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0303): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (214, $q$داء المبيضات المخاطي: الجرعة الأولية 6 مجم/كجم، والجرعة التالية 3 مجم/كجم مرة واحدة يوميًا.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0303): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0303): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (217, $q$ينبغي إعطاء أوندانسيترون مباشرة قبل المعالجة الكيميائي كجرعة وريدية مفردة قدرها 0.15 مجم/كغ.
• 21
• بالإمكان إعطاء جرعتين وريديتين إضافيتين بفواصل 4 ساعات.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0303): cut from this row's own dosage_ar and checked as a substring of it. The row carries a page number between those two sentences; it is inside the excerpt because the excerpt is the row's own contiguous run and nothing was taken out of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0303): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (227, $q$الجرعات: الجرعة اليومية الموصى بها للبالغين والأطفال فوق 12 سنة هي 200 مجم كل 12 ساعة أو 400 مجم مرة واحدة يوميًا.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0303): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0303): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (234, $q$الجرعة الموصى بها لدى المرضى الأطفال بعمر 10 سنوات فأكثر المصابين بفرط كوليسترول الدم العائلي متماثل الزيجوت (HoFH) جرعة بدء أتورستات الموصى بها هي 10 مجم إلى 20 مجم مرة واحدة يوميًا.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0303): cut from this row's own dosage_ar and checked as a substring of it. This is the row's own HoFH bullet and it states the starting dose only: the Arabic text leaves the titration ceiling to the adult section, while the English text of the same row states a 10 to 80 mg range for the indication itself, so this rule's upper bound of 80 rests on the English text of the same row. The Arabic adult section is not quoted here because it belongs to another indication.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0303): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (314, $q$تتراوح جرعة البدء من 0.75 إلى 9 mg يوميًا بحسب المرض المعالج.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0303): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0303): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (315, $q$في علاج النوبات الحادة للتصلب المتعدد ثبتت فعالية جرعات يومية قدرها 30 mg من dexamethasone لمدة أسبوع، يليها 4 إلى 12 mg يومًا بعد يوم لمدة شهر$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0303): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0303): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$),
    (355, $q$الجرعة الابتدائية المعتادة هي 0.4 مجم – 16.6 مجم يوميًا وتختلف وفقًا لكيان المرض المحدد الذي يُعالج.$q$, $n$ Arabic excerpt added 2026-12-08 (dose-0303): cut from this row's own dosage_ar and checked as a substring of it.$n$, $a$ أُضيف الاقتباس العربي ٢٠٢٦-١٢-٠٨ (dose-0303): مقطع من نص dosage_ar الخاص بهذا الصف، تُحقّق منه كسلسلة حرفية داخله.$a$)
  ) as v(id, q, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:00:00+02:00'
 where id in (200,201,209,214,217,227,234,314,315,355);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the Arabic excerpts of dose-0303 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where ingredient_key in ('atorvastatin','cefdinir','cefixime','dexamethasone','fluconazole','ondansetron','prednisolone') group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
select count(*) as with_arabic from public.dose_rule where source_quote_ar is not null;
select ingredient_key, rule_count, approved_count from public.dose_approval_public where ingredient_key in ('atorvastatin','cefdinir','cefixime','dexamethasone','fluconazole','ondansetron','prednisolone') order by 1;
