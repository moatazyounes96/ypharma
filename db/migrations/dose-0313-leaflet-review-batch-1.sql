-- dose-0313: leaflet review, batch 1. Notes only, no number moves.
--
-- Main's instruction of 2026-12-08 18:52 EET ("راجع النشره برضوا"): every rule in this class is checked against a real
-- document for that product's form and regimen, and the note records the check. Batch 1 covers the first four products in
-- coverage order: Temporal 500 mg paracetamol tablets, Zithrokan azithromycin, Omnicef cefdinir, Suprax cefixime.
--
-- One difference found and left alone: an Irish paracetamol SmPC caps the daily dose at 3 g where the Egyptian leaflet
-- states 8 tablets in 24 hours, i.e. 4 g. The Egyptian leaflet governs an Egyptian product; reported to main.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:20:00+02:00'
  from (values
    (184, $n$ Leaflet review 2026-12-08: the Egyptian leaflet text for Temporal 500 mg tablets (catalogue row 869) states the same 500 mg to 1,000 mg every 4 to 6 hours, and its own ceiling of 8 tablets in 24 hours is the 4,000 mg this rule carries; the rule stands. A same-form Irish SmPC (Paracetamol 500 mg film-coated tablets, HPRA PA2315-030-001, section 4.2) caps the daily dose at 3 g, which is another regulator's ceiling for another market and does not override the Egyptian leaflet here.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على نشرة المنتج/الملصق المرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (196, $n$ Leaflet review 2026-12-08: matched the ZITHROMAX (azithromycin) prescribing information, section 2, acute bacterial sinusitis 10 mg/kg once daily for 3 days in patients 6 months and older; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على نشرة المنتج/الملصق المرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (197, $n$ Leaflet review 2026-12-08: the ZITHROMAX prescribing information, section 2, lists three acceptable acute otitis media regimens, 30 mg/kg as a single dose, 10 mg/kg once daily for 3 days, or 10 mg/kg then 5 mg/kg; this rule carries the 3-day one and the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على نشرة المنتج/الملصق المرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (198, $n$ Leaflet review 2026-12-08: matched the ZITHROMAX prescribing information, section 2, community-acquired pneumonia 10 mg/kg on day 1 then 5 mg/kg once daily on days 2 to 5; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على نشرة المنتج/الملصق المرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (199, $n$ Leaflet review 2026-12-08: matched the ZITHROMAX prescribing information, section 2, pharyngitis/tonsillitis 12 mg/kg once daily for 5 days in patients 2 years and older; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على نشرة المنتج/الملصق المرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (200, $n$ Leaflet review 2026-12-08: matched the OMNICEF (cefdinir) prescribing information, section 2, total daily dose 14 mg/kg up to a maximum of 600 mg a day, given once daily or twice daily, in patients 6 months and older; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على نشرة المنتج/الملصق المرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (201, $n$ Leaflet review 2026-12-08: matched the SUPRAX (cefixime) prescribing information, section 2, 8 mg/kg a day as a single dose or as 4 mg/kg every 12 hours in patients 6 months and older; the rule stays as written.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على نشرة المنتج/الملصق المرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$)
  ) as v(id, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:20:00+02:00'
 where id in (184,196,197,198,199,200,201);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the leaflet review notes of dose-0313 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where id in (184,196,197,198,199,200,201) group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
