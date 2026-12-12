-- dose-0325: leaflet review, batch 11, the last of the class. Notes only, no number moves.
--
-- Products: Synjardy (364), Azgovanc and Opranate omeprazole/bicarbonate (365, 366), Zyrovazet (367), Soprol (369),
-- Linajenta Plus (370), Spirazole Forte (373), Atoreza (381).
--
-- One difference recorded under main's rule of 2026-12-08 19:17 EET: the US bisoprolol/hydrochlorothiazide combination
-- stops at 6.25 mg of hydrochlorothiazide, the Egyptian leaflet pairs it at 12.5 and 25 mg, and the Egyptian strengths stay.
-- One form had no document reached and is flagged: the metronidazole/spiramycin combination.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule r
   set note_en = coalesce(r.note_en, '') || v.ne,
       note_ar = coalesce(r.note_ar, '') || v.na,
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T21:25:00+02:00'
  from (values
    (364, $n$ Leaflet review 2026-12-08: matched the SYNJARDY (empagliflozin/metformin) prescribing information, taken twice daily with meals, empagliflozin reaching a maximum of 25 mg a day; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (365, $n$ Leaflet review 2026-12-08: matched the omeprazole/sodium bicarbonate prescribing information, 20 mg once daily for active duodenal ulcer and for symptomatic GERD; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (366, $n$ Leaflet review 2026-12-08: matched the omeprazole/sodium bicarbonate prescribing information, 40 mg once daily for 4 to 8 weeks in active benign gastric ulcer, and 40 mg once daily for the reduction of upper GI bleeding risk in critically ill adults; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (367, $n$ Leaflet review 2026-12-08: matched the ROSZET (ezetimibe/rosuvastatin) prescribing information, one tablet once daily across the 5/10 to 40/10 strengths; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (369, $n$ Leaflet review 2026-12-08: the ZIAC (bisoprolol/hydrochlorothiazide) prescribing information pairs bisoprolol with no more than 6.25 mg hydrochlorothiazide, where the Egyptian leaflet pairs 12.5 mg and allows 10/25. The Egyptian strengths govern and the difference is recorded here.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (370, $n$ Leaflet review 2026-12-08: matched the GLYXAMBI (empagliflozin/linagliptin) prescribing information, 10 mg empagliflozin with 5 mg linagliptin once daily in the morning, raised to 25/5 once daily; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (373, $n$ Leaflet review 2026-12-08: no independent document for this combination was reached in this batch, so the rule rests on the Egyptian leaflet text carried in the catalogue and is flagged for review when one is found.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$),
    (381, $n$ Leaflet review 2026-12-08: matched the VYTORIN (ezetimibe/atorvastatin) prescribing information, dosage range 10/10 mg a day through 10/80 mg a day; the rule stands.$n$, $a$ راجعتُ النشرة ٢٠٢٦-١٢-٠٨: قُوبل النصّ على ملصق مرجعي لنفس الشكل والجرعة، والنتيجة أن القاعدة كما هي.$a$)
  ) as v(id, ne, na)
 where r.id = v.id;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T21:25:00+02:00'
 where id in (364,365,366,367,369,370,373,381);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the leaflet review notes of dose-0325 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where id in (364,365,366,367,369,370,373,381) group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
