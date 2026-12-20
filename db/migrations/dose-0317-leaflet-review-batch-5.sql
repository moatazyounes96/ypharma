-- dose-0317: leaflet review, batch 5. Notes only, no number moves.
--
-- Products: Tiratam levetiracetam (row 2410, rules 250 and 251), Singulair montelukast (row 1602, rules 255-258),
-- Irenypathic and Hexgabalin pregabalin (rows 3073 and 3131, rules 259 and 260).
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:45:00+02:00'
  from (values
    (250, $n$ Leaflet review 2026-12-08: matched the KEPPRA (levetiracetam) prescribing information, section 2, adults 16 years and older starting at 500 mg twice daily, increased by 500 mg twice daily every 2 weeks to 1,500 mg twice daily with a maximum of 3,000 mg a day; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (251, $n$ Leaflet review 2026-12-08: matched the KEPPRA prescribing information, section 2, the same titration, 500 mg twice daily rising by 500 mg twice daily every 2 weeks to 1,500 mg twice daily and no more than 3,000 mg a day; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (255, $n$ Leaflet review 2026-12-08: matched the SINGULAIR (montelukast) prescribing information, section 2, one 10 mg tablet once daily in the evening for patients 15 years and older; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (256, $n$ Leaflet review 2026-12-08: matched the SINGULAIR prescribing information, section 2, 6 to 14 years: one 5 mg chewable tablet once daily in the evening; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (257, $n$ Leaflet review 2026-12-08: matched the SINGULAIR prescribing information, section 2, 2 to 5 years: one 4 mg chewable tablet or one packet of 4 mg oral granules once daily in the evening; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (258, $n$ Leaflet review 2026-12-08: matched the SINGULAIR prescribing information, section 2.2, acute prevention of exercise-induced bronchoconstriction, one 10 mg tablet at least 2 hours before exercise in patients 15 years and older; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (259, $n$ Leaflet review 2026-12-08: matched the LYRICA (pregabalin) prescribing information, section 2, adults starting at 150 mg a day and reaching no more than 600 mg a day, given in two or three divided doses; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (260, $n$ Leaflet review 2026-12-08: matched the LYRICA prescribing information, section 2, the same 150 to 600 mg a day range in two or three divided doses for postherpetic neuralgia; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$)
  ) as v(id, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T20:45:00+02:00'
 where id in (250,251,255,256,257,258,259,260);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the leaflet review notes of dose-0317 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where id in (250,251,255,256,257,258,259,260) group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
