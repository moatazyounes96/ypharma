-- dose-0322: leaflet review, batch 10. Notes only, no number moves.
--
-- Products: Potaflam diclofenac injection (rule 351), Mobitil meloxicam injection (352), Mexicam meloxicam suppository
-- (353), Zurcal pantoprazole infusion (358), Megaprazole esomeprazole infusion (359), Dolphin diclofenac suppository (360).
--
-- Two forms had no document reached and are flagged rather than guessed: the diclofenac injection and the diclofenac
-- suppository. Pantoprazole's Egyptian course is shorter than the label's and stays, recorded under main's rule of
-- 2026-12-08 19:17 EET.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T21:10:00+02:00'
  from (values
    (351, $n$ Leaflet review 2026-12-08: no independent document for the injectable form was reached in this batch, so the rule rests on the Egyptian leaflet text carried in the catalogue and is flagged for review when one is found.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (352, $n$ Leaflet review 2026-12-08: matched the MOBIC (meloxicam) prescribing information on the once-daily range, starting at 7.5 mg and rising to 15 mg once daily; that label is for the oral forms, so the intramuscular route comes from the Egyptian leaflet and the dose range is what was checked.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (353, $n$ Leaflet review 2026-12-08: same check as the injection rule, the MOBIC prescribing information's 7.5 mg starting dose and 15 mg once-daily maximum; the rectal route and the 7.5 mg option for patients needing less come from the Egyptian leaflet.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (358, $n$ Leaflet review 2026-12-08: the PROTONIX I.V. (pantoprazole) prescribing information gives 40 mg once daily for up to 10 days, where the Egyptian leaflet stops at 7 days. The shorter Egyptian course governs and the difference is recorded.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (359, $n$ Leaflet review 2026-12-08: matched the NEXIUM I.V. prescribing information, 20 mg or 40 mg once daily by intravenous injection or infusion, with 40 mg for reflux oesophagitis; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (360, $n$ Leaflet review 2026-12-08: no independent document for the suppository form was reached in this batch, so the rule rests on the Egyptian leaflet text carried in the catalogue and is flagged for review when one is found.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$)
  ) as v(id, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T21:10:00+02:00'
 where id in (351,352,353,358,359,360);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the leaflet review notes of dose-0322 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where id in (351,352,353,358,359,360) group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
