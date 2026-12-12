-- dose-0328: rule 305's unit strength corrected from 20 mg to 10 mg.
--
-- Rule 305 is the maintenance rule for healed reflux oesophagitis: 10 mg once daily, increased to 20 to 40 mg if
-- symptoms return. Its unit_strength_mg was 20 because the rule was written off the Risek 20 mg capsule leaflet
-- (catalogue row 151), but the regimen it states is a 10 mg one, and a 20 mg gastro-resistant capsule cannot deliver
-- 10 mg. With the app's 1.0.185 gate the rule now binds a 10 mg pack through its dose window, so the pack strength
-- and the dose disagreed: the same mismatch main flagged, in the other direction.
--
-- Setting the unit strength to 10 binds the rule to 10 mg capsules, which the catalogue holds (8 products), and
-- leaves 20 mg packs to rules 302, 303 and 304, which state 20 mg once daily. No dose number, quote or source changes.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set unit_strength_mg = 10,
       note_en = note_en || ' Unit strength corrected 2026-12-08 (dose-0328) from 20 mg to 10 mg: the rule states a 10 mg once daily regimen and a 20 mg gastro-resistant capsule cannot deliver 10 mg. The 20 mg figure came from the leaflet the rule was written off, not from the dose. 20 mg packs are covered by rules 302, 303 and 304.'
 where id = 305;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-09T01:15:00+02:00'
 where id = 305;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('omeprazole', 'Moataz Younes', '2026-12-08T08:35:48+02:00', 4,
        $note$Re-approved after rule 305's unit strength was corrected from 20 mg to 10 mg on 2026-12-09. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select id, unit_strength_mg, fixed_mg_low, max_single_mg, review_status from public.dose_rule where id = 305;
select ingredient_key, rule_count, approved_count from public.dose_approval_public where ingredient_key = 'omeprazole';
select count(*) filter (where review_status='approved') approved, count(*) filter (where review_status='pending') pending, count(*) filter (where review_status='suspended') suspended from public.dose_rule;
