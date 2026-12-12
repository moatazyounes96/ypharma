-- dose-0244: five approved rules whose caps printed a wrong number, on main's order of 16:35.
--
-- These change what a prescriber reads, so they do not use the approval-preserving path. Each affected
-- ingredient's approval resets, and is then re-granted under the user's rule-writing grant of
-- 2026-12-08 08:35:48 EET (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, "اكتب واعتمد مباشرة"),
-- with the before figure, the after figure and the deciding source sentence in the approval note.
--
-- 424 omeprazole duodenal_ulcer_poorly_responsive: max_single_mg 20 -> 40, max_daily_mg 20 -> 40.
--   Source sentence (already stored on the rule): "In patients with poorly responsive duodenal ulcer Risek
--   40 mg once daily is recommended and healing is usually achieved within four weeks." The 20 mg caps were
--   inherited from the 20 mg parent rule when dose-0231 built this rule, and 0232 corrected the inherited
--   derived columns while these two went through. The card read "40 to 20 mg".
--
-- 235, 236, 237 ciprofloxacin: max_single_mg 125/250/375 -> NULL.
--   Each cap was exactly half the labelled per-dose figure (250/500/750 mg every 12 hours). The label states
--   no per-dose maximum for these regimens; its sentences are "Acute Uncomplicated Cystitis 250mg every 12
--   hours 3 days", "500mg every 12 hours 7 to 14 days", "500-750mg every 12 hours". A missing cap leaves the
--   app printing the calculated dose; a wrong cap prints a number nobody wrote, so the columns are cleared
--   rather than doubled. max_daily_mg (500/1000/1500) is kept: it equals the two-dose daily total and never
--   binds. The cards read "250 to 125 mg", "500 to 250 mg", "750 to 375 mg".
--
-- 205 ceftriaxone meningitis: max_doses_per_day 2 -> 1, doses_per_day_max 2 -> 1, max_single_mg 4000 -> NULL.
--   Source sentence: "Start treatment with 100 mg/kg (not more than 4 g) once a day." The regimen is once
--   daily, so the dose count was wrong, and the per-dose column held the daily ceiling. dose_basis is already
--   per_day and is untouched. At 70 kg the card read "per dose 3500 to 3500, per day 7000 to 4000".
--
-- Not touched, deliberately: 207 metronidazole and 217 ondansetron print an inverted pair because the shipped
-- app clamps only the high end of the range. Their data is correct; the build side is fixing both ends.
begin;

update public.dose_rule
   set max_single_mg = 40,
       max_daily_mg = 40,
       note_en = note_en || ' Caps corrected 2026-12-08: per-dose and per-day maximum 20 mg -> 40 mg. The 20 mg caps were inherited from the 20 mg parent rule when this rule was built and never belonged to a 40 mg dose; the leaflet sentence is the Risek 40 mg once daily recommendation already quoted on this rule.'
 where id = 424;

update public.dose_rule
   set max_single_mg = null,
       note_en = note_en || ' Per-dose ceiling cleared 2026-12-08: it read 125 mg, exactly half the labelled 250 mg dose. The label states no per-dose maximum for this regimen ("Acute Uncomplicated Cystitis 250mg every 12 hours 3 days"); the daily ceiling of 500 mg is kept.'
 where id = 235;

update public.dose_rule
   set max_single_mg = null,
       note_en = note_en || ' Per-dose ceiling cleared 2026-12-08: it read 250 mg, exactly half the labelled 500 mg dose. The label states no per-dose maximum for this regimen ("500mg every 12 hours 7 to 14 days"); the daily ceiling of 1,000 mg is kept.'
 where id = 236;

update public.dose_rule
   set max_single_mg = null,
       note_en = note_en || ' Per-dose ceiling cleared 2026-12-08: it read 375 mg, exactly half the labelled 750 mg dose. The label states no per-dose maximum for this regimen ("500-750mg every 12 hours"); the daily ceiling of 1,500 mg is kept.'
 where id = 237;

update public.dose_rule
   set max_doses_per_day = 1,
       doses_per_day_max = 1,
       max_single_mg = null,
       note_en = note_en || ' Dose count corrected 2026-12-08 from two to one and the per-dose ceiling cleared: the label says "Start treatment with 100 mg/kg (not more than 4 g) once a day", so there is one dose a day and only a daily ceiling of 4 g, which stays.'
 where id = 205;

-- Re-approve the five under the user's standing rule-writing grant.
update public.dose_rule
   set review_status = 'approved',
       ingredient_approved_by = 'Moataz Younes',
       ingredient_approved_at = '2026-12-08T08:35:48+02:00'
 where id in (424, 235, 236, 237, 205)
   and review_status = 'pending';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.k, 'Moataz Younes', '2026-12-08T08:35:48+02:00', (select max(rules_version) from public.dose_rule d where d.ingredient_key = v.k), v.n
  from (values
    ('omeprazole', $$Approved by the user's own instruction: WhatsApp from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"). Re-granted after a cap correction on rule 424: per-dose and per-day maximum were 20 mg, now 40 mg. The deciding sentence is the rule's own stored quote, "In patients with poorly responsive duodenal ulcer Risek 40 mg once daily is recommended and healing is usually achieved within four weeks." Before: the card read 40 to 20 mg. After: 40 mg.$$),
    ('ciprofloxacin', $$Approved by the user's own instruction: WhatsApp from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"). Re-granted after a cap correction on rules 235, 236 and 237: each per-dose maximum was exactly half the labelled dose (125 against 250, 250 against 500, 375 against 750 mg every 12 hours) and has been cleared, because the label states no per-dose maximum for those regimens. Before: the cards read 250 to 125, 500 to 250 and 750 to 375 mg. After: 250, 500 and 750 mg every 12 hours, with the daily ceilings of 500, 1,000 and 1,500 mg kept.$$),
    ('ceftriaxone', $$Approved by the user's own instruction: WhatsApp from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"). Re-granted after a dose-count correction on rule 205: it said two doses a day and carried the 4 g daily ceiling in the per-dose column. The deciding sentence is the rule's own stored quote, "Start treatment with 100 mg/kg (not more than 4 g) once a day." Before: per dose 3500 to 3500 and per day 7000 to 4000 mg at 70 kg. After: one dose a day, per-dose column empty, daily ceiling 4 g.$$)
  ) as v(k, n)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by,
       approved_at = excluded.approved_at,
       rules_version = excluded.rules_version,
       note = excluded.note;

set constraints all immediate;

commit;

select id, ingredient_key, max_single_mg as single, max_daily_mg as daily, max_doses_per_day as n, review_status
  from public.dose_rule where id in (424,235,236,237,205) order by id;

select public.dose_check_approval_record();
