-- dose-0298: seven rules whose excerpt was not the row's own text now quote it, and one of them narrows its range.
--
-- Main's instruction of 2026-12-08 19:14 EET, after the provenance answer and the user's decision that the catalogue's own
-- dosage text counts as the package leaflet text: cut a fresh excerpt from each row's own dosage text, do not paraphrase,
-- do not keep the old quote, and stop and report where the row states a different regimen than the rule.
--
-- Six of the seven state exactly the regimen the rule carries, so only the excerpt and the source line change. The seventh,
-- 360 diclofenac rectal, did not: the rule carried a 50 mg floor that row 804 does not state anywhere for this indication.
-- Main's call at 19:19 EET was to narrow the rule to 75-150 mg, the range the row's general run supports (100-150 starting,
-- 75-100 for milder cases and long-term therapy, 2 to 3 divided doses, maximum 150 mg a day), and to leave the dysmenorrhea
-- paragraph out entirely because its 200 mg ceiling contradicts this rule's cap.
--
-- Every excerpt below was cut from the row by position and then checked as a substring of the row's own text, so each is
-- contiguous, exact characters, nothing added, reordered or dropped. Each row's source line now names the row it comes from.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set source_publisher = v.pub,
       source_quote = v.q,
       source_label_id = null,
       source_url = null,
       source_retrieved = '2026-12-08',
       note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T19:20:00+02:00'
  from (values
    (198, $p$Package leaflet dosage text carried in the Egyptian catalogue, row 2122$p$, $q$Community-acquired pneumonia (6 months and above): 10 mg/kg on Day 1 then 5 mg/kg once daily on Days 2 to 5; the 3-day and 1-day regimens are not established for pneumonia, and the 5-day and 1-day regimens are not established for sinusitis.$q$, $n$ Excerpt replaced 2026-12-08 (dose-0298): the previous excerpt ended with a claim about otitis media that this row does not make; the row says the 5-day and 1-day regimens are not established for sinusitis. This excerpt is the row's own contiguous passage, checked as a substring of the catalogue text. Numbers and regimen unchanged.$n$, $a$ استُبدل الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0298): الاقتباس السابق لم يكن نص الصف كما هو. هذا الاقتباس مقطع متصل من نص الصف نفسه، تحقّقنا منه كسلسلة حرفية داخل نص الكتالوج. الأرقام والنظام كما هما.$a$),
    (205, $p$Package leaflet dosage text carried in the Egyptian catalogue, row 1107$p$, $q$Bacterial meningitis in newborns (15-28 days), infants (28 days to 23 months) and children (2 to 12 years):
• Start treatment with 100 mg/kg (not more than 4 g) once a day.$q$, $n$ Excerpt replaced 2026-12-08 (dose-0298): the previous excerpt cut the meningitis bullets out of the paediatric section and dropped the bullet marker between them. This excerpt is the row's own contiguous passage, checked as a substring of the catalogue text. Numbers and regimen unchanged.$n$, $a$ استُبدل الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0298): الاقتباس السابق لم يكن نص الصف كما هو. هذا الاقتباس مقطع متصل من نص الصف نفسه، تحقّقنا منه كسلسلة حرفية داخل نص الكتالوج. الأرقام والنظام كما هما.$a$),
    (266, $p$Package leaflet dosage text carried in the Egyptian catalogue, row 22$p$, $q$Treatment of hypercholesterolaemia: the recommended start dose is 5 or 10 mg orally once daily, both in statin-naive patients and in patients switched from another HMG CoA reductase inhibitor.
• The choice of start dose should take into account the individual patient's cholesterol level and future cardiovascular risk, as well as the potential risk of adverse reactions (see below).
• A dose adjustment to the next dose level can be made after 4 weeks, if necessary (see section 5.1).
• Because adverse reactions are reported more often with the 40 mg dose than with lower doses (see section 4.8), a final titration up to the maximum 40 mg dose should only be considered in patients with severe hypercholesterolaemia at high cardiovascular risk (in particular those with familial hypercholesterolaemia), who do not reach their treatment goal on 20 mg, and who will have routine follow-up (see section 4.4).$q$, $n$ Excerpt replaced 2026-12-08 (dose-0298): the previous excerpt was the 40 mg titration sentence with its two cross-references removed. This excerpt is the row's own contiguous passage, checked as a substring of the catalogue text. Numbers and regimen unchanged.$n$, $a$ استُبدل الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0298): الاقتباس السابق لم يكن نص الصف كما هو. هذا الاقتباس مقطع متصل من نص الصف نفسه، تحقّقنا منه كسلسلة حرفية داخل نص الكتالوج. الأرقام والنظام كما هما.$a$),
    (356, $p$Package leaflet dosage text carried in the Egyptian catalogue, row 1843$p$, $q$Acute pyelonephritis 500 mg once daily 7 – 10 days Complicated urinary tract infections
• 500 mg once daily 7 – 14 days Chronic bacterial prostatitis. 500 mg once daily 28 days Complicated skin & soft tissue infections 500 mg once or twice daily 7 – 14 days.
• Inhalation anthrax 500 mg once daily 8 weeks$q$, $n$ Excerpt replaced 2026-12-08 (dose-0298): the previous excerpt re-typed the flattened dosage table; this is the table run itself, with its own line breaks. This excerpt is the row's own contiguous passage, checked as a substring of the catalogue text. Numbers and regimen unchanged.$n$, $a$ استُبدل الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0298): الاقتباس السابق لم يكن نص الصف كما هو. هذا الاقتباس مقطع متصل من نص الصف نفسه، تحقّقنا منه كسلسلة حرفية داخل نص الكتالوج. الأرقام والنظام كما هما.$a$),
    (357, $p$Package leaflet dosage text carried in the Egyptian catalogue, row 2877$p$, $q$Pneumonia acquired in the community
• 500 mg once or twice a day.
• 14 days of treatment
• Acute pyelonephritis
• 500 mg once a day.
• 10 days
• Complicated urinary tract infections.
• 500 mg once a day.
• 14 days of treatment
• Chronic bacterial prostatitis
• 500 mg once a day.
• 28 days
• Complicated skin and soft tissue infections / complicated skin and skin structure infections.
• 500 mg once or twice a day.
• 14 days of treatment$q$, $n$ Excerpt replaced 2026-12-08 (dose-0298): the previous excerpt re-typed two rows of the dosage table as one sentence; this is the table run itself. This excerpt is the row's own contiguous passage, checked as a substring of the catalogue text. Numbers and regimen unchanged.$n$, $a$ استُبدل الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0298): الاقتباس السابق لم يكن نص الصف كما هو. هذا الاقتباس مقطع متصل من نص الصف نفسه، تحقّقنا منه كسلسلة حرفية داخل نص الكتالوج. الأرقام والنظام كما هما.$a$),
    (358, $p$Package leaflet dosage text carried in the Egyptian catalogue, row 4492$p$, $q$Intravenous administration of Pantoprazole is recommended only if oral administration is not appropriate.
• Data are available on intravenous use for up to 7 days.
• Therefore, as soon as oral therapy is possible, treatment with Pantoprazole I.V should be discontinued and 40 mg pantoprazole p.o. should be administered instead.
• Recommended dose:
• Gastric and duodenal ulcer, reflux oesophagitis:
• The recommended intravenous dose is one vial of Pantoprazole (40 mg pantoprazole) per day.$q$, $n$ Excerpt replaced 2026-12-08 (dose-0298): the previous excerpt spliced the ulcer sentence and the Zollinger-Ellison sentence with an ellipsis, dropping the up-to-7-days statement. This excerpt is the row's own contiguous passage, checked as a substring of the catalogue text. Numbers and regimen unchanged.$n$, $a$ استُبدل الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0298): الاقتباس السابق لم يكن نص الصف كما هو. هذا الاقتباس مقطع متصل من نص الصف نفسه، تحقّقنا منه كسلسلة حرفية داخل نص الكتالوج. الأرقام والنظام كما هما.$a$),
    (360, $p$Package leaflet dosage text carried in the Egyptian catalogue, row 804$p$, $q$General population: the recommended starting daily dose is 100 to 150 mg.
• For milder cases, and for long-term therapy, 75 to 100 mg daily is usually enough.
• The total daily dose is generally split into 2 to 3 doses.
• To relieve nocturnal pain and morning stiffness, daytime tablet treatment can be supplemented with one suppository at bedtime (up to a maximum total daily dose of 150 mg).$q$, $n$ Excerpt replaced 2026-12-08 (dose-0298): the previous excerpt spliced four bullets, and its floor of 50 mg had nothing behind it in this row. The row's general run gives a starting dose of 100 to 150 mg, 75 to 100 mg for milder cases and long-term therapy, and a total daily dose split into 2 to 3 doses up to a maximum of 150 mg, so the range is now 75 to 150 mg a day; the 75 is the milder-cases floor the row states, not an inference. The dysmenorrhea paragraph in the same row (50 to 150 mg generally, up to 200 mg a day) is a different indication and its ceiling contradicts this rule's cap, so it is not used. The excerpt is the row's own contiguous passage.$n$, $a$ استُبدل الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0298): الاقتباس السابق كان يضمّ أربع نقاط، وحدّه الأدنى ٥٠ مجم لا سند له في هذا الصف. النص العام في الصف يذكر جرعة بدء ١٠٠ إلى ١٥٠ مجم، و٧٥ إلى ١٠٠ مجم للحالات الأخف والعلاج الطويل، والجرعة اليومية الكلية مقسمة على ٢ إلى ٣ جرعات بحد أقصى ١٥٠ مجم، فصار المدى ٧٥ إلى ١٥٠ مجم يوميًا. والـ٧٥ هي حد الحالات الأخف المذكور في الصف وليست استنتاجًا. وفقرة عسر الطمث في الصف نفسه (٥٠ إلى ١٥٠ مجم، وبحد أقصى ٢٠٠ مجم يوميًا) تخصّ استطبابًا آخر وسقفها يخالف سقف هذه القاعدة، فلا تُستخدم. والاقتباس مقطع متصل من الصف.$a$)
  ) as v(id, pub, q, ne, na)
 where r.id = v.id;

update public.dose_rule
   set fixed_mg_low = 75,
       freq_en = '75 to 150 mg a day in 2 to 3 divided doses, maximum 150 mg a day',
       freq_ar = '٧٥ إلى ١٥٠ مجم يوميًا على ٢ إلى ٣ جرعات مقسمة، بحد أقصى ١٥٠ مجم يوميًا'
 where id = 360;

update public.dose_rule_source s
   set publisher = v.newpub,
       source_type = 'catalogue_row_dosage_text',
       setid = null,
       url = null
  from (values
    (198, $o$Egyptian leaflet - Zithrokan (catalogue row 2122)$o$, $p$Package leaflet dosage text carried in the Egyptian catalogue, row 2122$p$),
    (205, $o$Egyptian leaflet - Cefaxone (catalogue row 1107)$o$, $p$Package leaflet dosage text carried in the Egyptian catalogue, row 1107$p$),
    (266, $o$Egyptian leaflet - Vastasiero (catalogue row 22)$o$, $p$Package leaflet dosage text carried in the Egyptian catalogue, row 22$p$),
    (356, $o$Egyptian leaflet - Tavanic (catalogue row 1843)$o$, $p$Package leaflet dosage text carried in the Egyptian catalogue, row 1843$p$),
    (357, $o$Egyptian leaflet - Venaxan 5 (catalogue row 2877)$o$, $p$Package leaflet dosage text carried in the Egyptian catalogue, row 2877$p$),
    (358, $o$Egyptian leaflet - Zurcal (catalogue row 4492)$o$, $p$Package leaflet dosage text carried in the Egyptian catalogue, row 4492$p$),
    (360, $o$Egyptian leaflet - Dolphin (catalogue row 804)$o$, $p$Package leaflet dosage text carried in the Egyptian catalogue, row 804$p$)
  ) as v(rule_id, oldpub, newpub)
 where s.rule_id = v.rule_id and s.publisher = v.oldpub;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T19:20:00+02:00'
 where id in (198,205,266,356,357,358,360);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the excerpt replacement of dose-0298 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where ingredient_key in ('azithromycin','ceftriaxone','diclofenac','levofloxacin','pantoprazole','rosuvastatin')
         group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();

select review_status, count(*) from public.dose_rule group by 1 order by 1;

select count(*) as approved_with_ellipsis from public.dose_rule where review_status='approved' and source_quote like '%...%';

select id, fixed_mg_low, fixed_mg_high, freq_en, length(source_quote) qlen from public.dose_rule where id in (198,205,266,356,357,358,360) order by id;

select ingredient_key, rule_count, approved_count,
       (approved_count > 0 and approved_count >= rule_count and approved_by is not null) as app_would_approve
  from public.dose_approval_public where ingredient_key in ('azithromycin','ceftriaxone','diclofenac','levofloxacin','pantoprazole','rosuvastatin') order by 1;
