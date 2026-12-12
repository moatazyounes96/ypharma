-- dose-0249: rule 389 ketoprofen 5 mg/5 mL oral suspension (EDA 31354).
--
-- The citation and the numbers were already right; the excerpt was not contiguous. It spliced the leaflet's
-- "Dosage" sentence to its "Frequency of administration" sentence, dropping the sub-heading in between:
--
--   "Dosage The usual dosage is 0.5 mg / kg / dose, 3 to 4 times daily, without exceeding 2 mg / kg / day.
--    Frequency of administration The catches or dose must be spaced by a minimum interval of 4 hours.
--    Duration of treatment is usually 2 to 3 days."
--
-- The excerpt becomes the leaflet's own dosage sentence, exactly as printed, and the spacing and duration
-- stay in the note in the leaflet's words. No clinical number changes: 0.5 mg/kg/dose, 3 to 4 times a day,
-- ceiling 2 mg/kg/day, all as the leaflet states.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set source_quote = 'The usual dosage is 0.5 mg / kg / dose, 3 to 4 times daily, without exceeding 2 mg / kg / day.',
       note_en = coalesce(note_en, '') || ' The leaflet adds, under its own heading: "The catches or dose must be spaced by a minimum interval of 4 hours. Duration of treatment is usually 2 to 3 days."'
 where id = 389;

update public.dose_rule
   set review_status = 'approved',
       ingredient_approved_by = 'Moataz Younes',
       ingredient_approved_at = '2026-12-08T08:35:48+02:00'
 where id = 389 and review_status = 'pending';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('ketoprofen', 'Moataz Younes', '2026-12-08T08:35:48+02:00',
        (select max(rules_version) from public.dose_rule where ingredient_key = 'ketoprofen'),
        $$Approved by the user's own instruction: WhatsApp from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"). Rule 389's excerpt replaced with the EDA 31354 leaflet's own dosage sentence; numbers unchanged.$$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select id, mg_per_kg_low, mg_per_kg_high, max_mg_per_kg_per_day, review_status, source_quote from public.dose_rule where id = 389;
select public.dose_check_approval_record();
