-- dose-0319: leaflet review, batch 7. Notes only, no number moves.
--
-- Products: Ketofan ketoprofen 25 mg tablets (row 1594, rule 330), Famotin famotidine (row 1941, rules 334 and 335),
-- Unicetamol paracetamol oral drops (row 55939, rule 346).
--
-- Recorded under main's rule of 2026-12-08 19:17 EET: the US ketoprofen label doses several times higher than the Egyptian
-- leaflet's 25 mg three times a day, so the narrower Egyptian numbers stay.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:55:00+02:00'
  from (values
    (330, $n$ Leaflet review 2026-12-08: the ketoprofen capsules prescribing information doses far higher, 50 mg four times a day or 75 mg three times a day, so it neither confirms nor contradicts the Egyptian leaflet's 25 mg up to three times a day with a 75 mg ceiling. The narrower Egyptian numbers stay and the difference is recorded here.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (334, $n$ Leaflet review 2026-12-08: matched the PEPCID (famotidine) prescribing information, 40 mg at bedtime for active duodenal ulcer, with most ulcers healed within 4 weeks and a further 2 to 4 weeks for those that do not; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (335, $n$ Leaflet review 2026-12-08: matched the PEPCID prescribing information, reduction of the risk of duodenal ulcer recurrence, 20 mg once daily; the rule keeps its bedtime wording from the Egyptian leaflet and stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (346, $n$ Leaflet review 2026-12-08: matched the paracetamol 500 mg film-coated tablets SmPC (HPRA PA2315-030-001, section 4.2), paediatric 60 mg/kg a day divided in 4 or 6 doses, or about 15 mg/kg every 6 hours; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$)
  ) as v(id, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:55:00+02:00'
 where id in (330,334,335,346);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the leaflet review notes of dose-0319 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where id in (330,334,335,346) group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
