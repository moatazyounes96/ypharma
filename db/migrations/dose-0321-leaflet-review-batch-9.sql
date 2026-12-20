-- dose-0321: leaflet review, batch 9. Notes only, no number moves.
--
-- Products: Tavanic and Venaxan levofloxacin infusion (rules 356 and 357), Metroflag metronidazole infusion (rule 361),
-- ciprofloxacin infusion (rule 362), Xithrone azithromycin infusion (rule 363).
--
-- Two differences recorded under main's rule of 2026-12-08 19:17 EET, both where the Egyptian leaflet's own schedule differs
-- from the non-Egyptian label: Venaxan's twice-daily 500 mg and Metroflag's eight-hour interval. Both stay as the Egyptian
-- leaflet states them.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T21:05:00+02:00'
  from (values
    (356, $n$ Leaflet review 2026-12-08: matched the levofloxacin injection prescribing information, community-acquired pneumonia 500 mg once daily for 7 to 14 days; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (357, $n$ Leaflet review 2026-12-08: the levofloxacin injection prescribing information doses 500 mg or 750 mg once daily, not 500 mg every 12 hours. The Egyptian leaflet states the twice-daily schedule, so it governs and the difference is recorded here.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (361, $n$ Leaflet review 2026-12-08: the metronidazole injection prescribing information gives 7.5 mg/kg every 6 hours, about 500 mg for a 70 kg adult, where the Egyptian leaflet gives 500 mg every 8 hours. The Egyptian interval is the longer one, so it governs and the difference is recorded.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (362, $n$ Leaflet review 2026-12-08: matched the ciprofloxacin injection prescribing information, 400 mg every 8 to 12 hours depending on the infection; the rule's twice-daily to three-times-daily range stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (363, $n$ Leaflet review 2026-12-08: matched the ZITHROMAX for injection prescribing information, 500 mg once daily by the intravenous route for at least two days, then 500 mg by mouth to complete a 7 to 10 day course; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$)
  ) as v(id, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T21:05:00+02:00'
 where id in (356,357,361,362,363);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the leaflet review notes of dose-0321 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where id in (356,357,361,362,363) group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
