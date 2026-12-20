-- dose-0318: leaflet review, batch 6. Notes only, no number moves.
--
-- Products: Vastasiero rosuvastatin (row 22, rule 266), Deltasone dexamethasone (row 2078, rules 314 and 315).
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:50:00+02:00'
  from (values
    (266, $n$ Leaflet review 2026-12-08: matched the CRESTOR (rosuvastatin) prescribing information, section 2.2, adults 5 to 40 mg once daily; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (314, $n$ Leaflet review 2026-12-08: matched the dexamethasone tablets prescribing information, initial dosage varies from 0.75 mg to 9 mg a day depending on the disease being treated; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (315, $n$ Leaflet review 2026-12-08: matched the dexamethasone tablets prescribing information, acute exacerbations of multiple sclerosis, 30 mg a day for a week followed by 4 mg to 12 mg every other day for one month; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$)
  ) as v(id, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:50:00+02:00'
 where id in (266,314,315);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the leaflet review notes of dose-0318 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where id in (266,314,315) group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
