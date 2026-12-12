-- dose-0315: leaflet review, batch 3. Notes only, no number moves.
--
-- Products: Hebixime cefixime (row 2067), Atorstat atorvastatin (row 1542), Nexium esomeprazole (row 2208).
-- Potafen diclofenac (row 63, rules 238-240) is held for the next batch: the diclofenac label reached here carries the
-- indications but not the dosage section, so there is nothing to compare yet and no note is written for it.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:30:00+02:00'
  from (values
    (227, $n$ Leaflet review 2026-12-08: matched the SUPRAX (cefixime) prescribing information, section 2, 400 mg daily as one tablet or half a tablet every 12 hours; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (232, $n$ Leaflet review 2026-12-08: matched the LIPITOR (atorvastatin) prescribing information, section 2, starting dose 10 or 20 mg once daily with a range of 10 mg to 80 mg once daily; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (233, $n$ Leaflet review 2026-12-08: matched the LIPITOR prescribing information, section 2.3, heterozygous familial hypercholesterolaemia from 10 years, starting 10 mg once daily with a range of 10 to 20 mg; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (234, $n$ Leaflet review 2026-12-08: matched the LIPITOR prescribing information, section 2.4, homozygous familial hypercholesterolaemia from 10 years, starting 10 to 20 mg once daily with a range of 10 to 80 mg; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (241, $n$ Leaflet review 2026-12-08: matched the NEXIUM (esomeprazole) prescribing information, section 2, symptomatic GERD 20 mg once daily for 4 weeks, with some patients needing a further 4 weeks; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$)
  ) as v(id, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:30:00+02:00'
 where id in (227,232,233,234,241);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the leaflet review notes of dose-0315 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where id in (227,232,233,234,241) group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
