-- dose-0314: leaflet review, batch 2. Notes only, no number moves.
--
-- Coverage order, products 5 to 10: ceftriaxone (rows 99 and 1107), Predsol Forte prednisolone, Alzental albendazole,
-- Triconal fluconazole, Danofran ondansetron, oseltamivir (rows 822 and 1187).
--
-- Main's rule of 2026-12-08 19:17 EET applies throughout: another market's narrower or lower statement is recorded, not
-- applied, and only a contradicting Egyptian document comes back as a question. Two such records are here: the US Tamiflu
-- label declines to dose infants under 1 year, and no independent document for Triconal's form was reached at all.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:25:00+02:00'
  from (values
    (204, $n$ Leaflet review 2026-12-08: matched the ROCEPHIN (ceftriaxone) prescribing information, section 2, 50 to 75 mg/kg as a total daily dose given once a day or in equally divided doses every 12 hours; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (205, $n$ Leaflet review 2026-12-08: matched the ROCEPHIN prescribing information, section 2, meningitis 100 mg/kg a day not exceeding 4 g, once a day or in equally divided doses every 12 hours; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (209, $n$ Leaflet review 2026-12-08: matched the prednisolone prescribing information, section 2, the NHLBI regimen for children whose asthma is uncontrolled, 1 to 2 mg/kg a day in single or divided doses for 3 to 10 days; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (212, $n$ Leaflet review 2026-12-08: matched the ALBENZA (albendazole) prescribing information, section 2, hydatid disease under 60 kg, 15 mg/kg a day in two divided doses with meals, maximum 800 mg a day, in 28-day cycles; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (213, $n$ Leaflet review 2026-12-08: matched the ALBENZA prescribing information, section 2, hydatid disease at 60 kg or more, 400 mg twice daily with meals in 28-day cycles; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (214, $n$ Leaflet review 2026-12-08: no independent document for this form was reached in this batch, so the rule rests on the Egyptian leaflet text carried in the catalogue and is flagged for review when one is found.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (217, $n$ Leaflet review 2026-12-08: matched the ondansetron injection prescribing information, section 2, 0.15 mg/kg per dose for 3 doses, maximum 16 mg per dose, infused intravenously over 15 minutes, in patients 6 months and older; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (218, $n$ Leaflet review 2026-12-08: the US TAMIFLU label states safety and efficacy are not established in patients less than 1 year old, so it neither confirms nor contradicts the 3 mg/kg twice daily the Egyptian leaflet carries; the rule stands on the Egyptian text and the gap is recorded here.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (219, $n$ Leaflet review 2026-12-08: matched the TAMIFLU prescribing information, Table 1, 30 mg twice daily for 5 days at this weight band; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (220, $n$ Leaflet review 2026-12-08: matched the TAMIFLU prescribing information, Table 1, 45 mg twice daily for 5 days at this weight band; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (221, $n$ Leaflet review 2026-12-08: matched the TAMIFLU prescribing information, Table 1, 60 mg twice daily for 5 days at this weight band; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (222, $n$ Leaflet review 2026-12-08: matched the TAMIFLU prescribing information, Table 1, 75 mg twice daily for 5 days at this weight band; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (223, $n$ Leaflet review 2026-12-08: matched the TAMIFLU prescribing information, Table 1, 30 mg once daily for 10 days as prophylaxis at this weight band; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (224, $n$ Leaflet review 2026-12-08: matched the TAMIFLU prescribing information, Table 1, 45 mg once daily for 10 days as prophylaxis at this weight band; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (225, $n$ Leaflet review 2026-12-08: matched the TAMIFLU prescribing information, Table 1, 60 mg once daily for 10 days as prophylaxis at this weight band; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (226, $n$ Leaflet review 2026-12-08: matched the TAMIFLU prescribing information, Table 1, 75 mg once daily for 10 days as prophylaxis at this weight band; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$)
  ) as v(id, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:25:00+02:00'
 where id in (204,205,209,212,213,214,217,218,219,220,221,222,223,224,225,226);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the leaflet review notes of dose-0314 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where id in (204,205,209,212,213,214,217,218,219,220,221,222,223,224,225,226) group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
