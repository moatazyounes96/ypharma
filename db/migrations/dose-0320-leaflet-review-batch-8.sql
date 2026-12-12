-- dose-0320: leaflet review, batch 8. Notes only, no number moves.
--
-- Products: Injectmol paracetamol infusion (row 4713, rules 347-350) and dexamethasone sodium phosphate injection
-- (rule 355). Four of the five carry a difference against the non-Egyptian label; each stays on the Egyptian numbers under
-- main's rule of 2026-12-08 19:17 EET, and each note names the difference.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T21:00:00+02:00'
  from (values
    (347, $n$ Leaflet review 2026-12-08: the acetaminophen injection (OFIRMEV) prescribing information has no 5 mg/kg band; its nearest is 12.5 mg/kg every 6 hours for neonates born at 32 weeks or more. The Egyptian leaflet's 5 mg/kg for 10 kg or less is narrower, so it stays and the difference is recorded.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (348, $n$ Leaflet review 2026-12-08: matched the OFIRMEV prescribing information, children 15 mg/kg every 6 hours, but its ceiling is 75 mg/kg a day where the Egyptian leaflet caps at 60 mg/kg. The narrower Egyptian cap stays and the difference is recorded.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (349, $n$ Leaflet review 2026-12-08: matched the OFIRMEV prescribing information, patients under 50 kg at 15 mg/kg every 6 hours, with the same difference in the daily cap: 75 mg/kg in the label, 60 mg/kg in the Egyptian leaflet. The Egyptian cap stays.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (350, $n$ Leaflet review 2026-12-08: matched the OFIRMEV prescribing information, adults and adolescents 50 kg and over, 1,000 mg every 6 hours to a maximum of 4,000 mg a day; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (355, $n$ Leaflet review 2026-12-08: the dexamethasone sodium phosphate injection prescribing information gives an initial parenteral range of 0.5 mg to 9 mg a day, where the Egyptian leaflet prints 0.4 mg to 16.6 mg a day. The Egyptian range governs and the difference is recorded here.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$)
  ) as v(id, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T21:00:00+02:00'
 where id in (347,348,349,350,355);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the leaflet review notes of dose-0320 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where id in (347,348,349,350,355) group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
