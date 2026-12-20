-- dose-0295: etoricoxib 322 to 328 - each excerpt is its own indication paragraph from the SmPC.
--
-- All seven carried a paragraph joined to the section's cap sentence by an ellipsis the SmPC does not print
-- ("... The dose for OA should not exceed 60 mg daily."). Each rule now quotes its indication's paragraph as
-- printed, and the cap that paragraph sits under is named in the note. Verified as substrings of the cached
-- SmPC text (emc product 10652, section 4.2).
--
-- Numbers unchanged: 30 mg with a 60 mg ceiling for OA, 60 mg with a 90 mg ceiling for RA and ankylosing
-- spondylitis, 120 mg for acute gout. 323, 326 and 327 state the increased dose, and their paragraph carries
-- it ("an increased dose of 60 mg" / "of 90 mg once daily may increase efficacy"), so the number is in the
-- excerpt rather than beside it.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set source_quote = $q$Osteoarthritis The recommended dose is 30 mg once daily. In some patients with insufficient relief from symptoms, an increased dose of 60 mg once daily may increase efficacy. In the absence of an increase in therapeutic benefit, other therapeutic options should be considered.$q$,
       source_retrieved = '2026-12-08',
       note_en = coalesce(note_en, '') || $n$ Excerpt rebuilt 2026-12-08 (dose-0295): the previous excerpt joined this indication's paragraph to the section's cap sentence with an ellipsis the SmPC does not print. The excerpt is now the paragraph itself, contiguous and verified as a substring of the SmPC text. The cap the paragraph sits under is still the rule's maximum and is stated in section 4.2 as: The dose for OA should not exceed 60 mg daily.$n$,
       note_ar = coalesce(note_ar, '') || $a$ أُعيد بناء الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0295): الاقتباس السابق ضمّ فقرة هذه الإشارة إلى جملة السقف في القسم بعلامة حذف لا تطبعها النشرة. الاقتباس الآن هو الفقرة نفسها، متصلًا، وقد تُحقّق منه كنص متصل داخل نص النشرة. والسقف الذي تندرج تحته الفقرة هو الحد الأقصى للقاعدة، وهو مذكور في القسم ٤٫٢ بصيغة: The dose for OA should not exceed 60 mg daily.$a$
 where id in (322, 323);
update public.dose_rule
   set source_quote = $q$Rheumatoid arthritis The recommended dose is 60 mg once daily. In some patients with insufficient relief from symptoms, an increased dose of 90 mg once daily may increase efficacy. Once the patient is clinically stabilised, down-titration to a 60 mg once daily dose may be appropriate. In the absence of an increase in therapeutic benefit, other therapeutic options should be considered.$q$,
       source_retrieved = '2026-12-08',
       note_en = coalesce(note_en, '') || $n$ Excerpt rebuilt 2026-12-08 (dose-0295): the previous excerpt joined this indication's paragraph to the section's cap sentence with an ellipsis the SmPC does not print. The excerpt is now the paragraph itself, contiguous and verified as a substring of the SmPC text. The cap the paragraph sits under is still the rule's maximum and is stated in section 4.2 as: The dose for RA and ankylosing spondylitis should not exceed 90 mg daily.$n$,
       note_ar = coalesce(note_ar, '') || $a$ أُعيد بناء الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0295): الاقتباس السابق ضمّ فقرة هذه الإشارة إلى جملة السقف في القسم بعلامة حذف لا تطبعها النشرة. الاقتباس الآن هو الفقرة نفسها، متصلًا، وقد تُحقّق منه كنص متصل داخل نص النشرة. والسقف الذي تندرج تحته الفقرة هو الحد الأقصى للقاعدة، وهو مذكور في القسم ٤٫٢ بصيغة: The dose for RA and ankylosing spondylitis should not exceed 90 mg daily.$a$
 where id in (324, 326);
update public.dose_rule
   set source_quote = $q$Ankylosing spondylitis The recommended dose is 60 mg once daily. In some patients with insufficient relief from symptoms, an increased dose of 90 mg once daily may increase efficacy. Once the patient is clinically stabilised, down-titration to a 60 mg once daily dose may be appropriate. In the absence of an increase in therapeutic benefit, other therapeutic options should be considered.$q$,
       source_retrieved = '2026-12-08',
       note_en = coalesce(note_en, '') || $n$ Excerpt rebuilt 2026-12-08 (dose-0295): the previous excerpt joined this indication's paragraph to the section's cap sentence with an ellipsis the SmPC does not print. The excerpt is now the paragraph itself, contiguous and verified as a substring of the SmPC text. The cap the paragraph sits under is still the rule's maximum and is stated in section 4.2 as: The dose for RA and ankylosing spondylitis should not exceed 90 mg daily.$n$,
       note_ar = coalesce(note_ar, '') || $a$ أُعيد بناء الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0295): الاقتباس السابق ضمّ فقرة هذه الإشارة إلى جملة السقف في القسم بعلامة حذف لا تطبعها النشرة. الاقتباس الآن هو الفقرة نفسها، متصلًا، وقد تُحقّق منه كنص متصل داخل نص النشرة. والسقف الذي تندرج تحته الفقرة هو الحد الأقصى للقاعدة، وهو مذكور في القسم ٤٫٢ بصيغة: The dose for RA and ankylosing spondylitis should not exceed 90 mg daily.$a$
 where id in (325, 327);
update public.dose_rule
   set source_quote = $q$Acute gouty arthritis The recommended dose is 120 mg once daily. In clinical trials for acute gouty arthritis, Etoricoxib Tablets was given for 8 days.$q$,
       source_retrieved = '2026-12-08',
       note_en = coalesce(note_en, '') || $n$ Excerpt rebuilt 2026-12-08 (dose-0295): the previous excerpt joined this indication's paragraph to the section's cap sentence with an ellipsis the SmPC does not print. The excerpt is now the paragraph itself, contiguous and verified as a substring of the SmPC text. The cap the paragraph sits under is still the rule's maximum and is stated in section 4.2 as: The dose for acute gout should not exceed 120 mg daily, limited to a maximum of 8 days treatment.$n$,
       note_ar = coalesce(note_ar, '') || $a$ أُعيد بناء الاقتباس ٢٠٢٦-١٢-٠٨ (dose-0295): الاقتباس السابق ضمّ فقرة هذه الإشارة إلى جملة السقف في القسم بعلامة حذف لا تطبعها النشرة. الاقتباس الآن هو الفقرة نفسها، متصلًا، وقد تُحقّق منه كنص متصل داخل نص النشرة. والسقف الذي تندرج تحته الفقرة هو الحد الأقصى للقاعدة، وهو مذكور في القسم ٤٫٢ بصيغة: The dose for acute gout should not exceed 120 mg daily, limited to a maximum of 8 days treatment.$a$
 where id in (328);

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T18:49:00+02:00'
 where id between 322 and 328;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select 'etoricoxib', 'Moataz Younes', '2026-12-08T08:35:48+02:00', max(rules_version),
       $note$Re-approved after the excerpt rebuild of 2026-12-08 (dose-0295). Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from public.dose_rule where ingredient_key = 'etoricoxib'
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();

select id, indication, fixed_mg_low, max_daily_mg, review_status, left(source_quote, 70) as q
  from public.dose_rule where id between 322 and 328 order by id;

select review_status, count(*) from public.dose_rule group by 1 order by 1;

select count(*) as approved_excerpts_with_ellipsis
  from public.dose_rule where review_status = 'approved' and source_quote like '%...%';

select ingredient_key, rule_count, approved_count,
       (approved_count > 0 and approved_count >= rule_count and approved_by is not null) as app_would_approve
  from public.dose_approval_public where ingredient_key = 'etoricoxib';
