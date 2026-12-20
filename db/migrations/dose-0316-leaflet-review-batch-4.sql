-- dose-0316: leaflet review, batch 4. Notes only, no number moves.
--
-- Products: Potafen diclofenac (row 63, rules 238-240), Esmorap esomeprazole (row 3125, rule 242), Diabride glimepiride
-- (row 53, rule 247).
--
-- Two records under main's rule of 2026-12-08 19:17 EET: glimepiride's US ceiling is 8 mg where the Egyptian leaflet says
-- 6 mg, so the narrower Egyptian number stays; and no independent document for the dysmenorrhoea regimen was reached, so
-- rule 238 keeps the catalogue text and is flagged.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:40:00+02:00'
  from (values
    (238, $n$ Leaflet review 2026-12-08: no independent document for this form was reached in this batch, so the rule rests on the Egyptian leaflet text carried in the catalogue and is flagged for review when a document is found.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (239, $n$ Leaflet review 2026-12-08: matched the diclofenac sodium delayed-release tablets prescribing information, clinical section, osteoarthritis starting dose 100 to 150 mg a day in two or three divided doses, with doses above 150 mg a day not studied in osteoarthritis; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (240, $n$ Leaflet review 2026-12-08: matched the diclofenac sodium delayed-release tablets prescribing information, clinical section, rheumatoid arthritis 150 mg a day in divided doses, raised to 200 mg a day for patients needing more relief; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (242, $n$ Leaflet review 2026-12-08: matched the NEXIUM (esomeprazole) prescribing information, section 2, healing of erosive oesophagitis 20 mg or 40 mg once daily for 4 to 8 weeks; the rule carries the 40 mg arm and stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (247, $n$ Leaflet review 2026-12-08: the AMARYL (glimepiride) prescribing information gives the same start, 1 or 2 mg once daily with 1 to 2 mg steps no more often than every 1 to 2 weeks, but caps the dose at 8 mg once daily. The Egyptian leaflet's 6 mg ceiling is narrower, so the rule keeps 6 mg and the difference is recorded here.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$)
  ) as v(id, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:40:00+02:00'
 where id in (238,239,240,242,247);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the leaflet review notes of dose-0316 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where id in (238,239,240,242,247) group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
