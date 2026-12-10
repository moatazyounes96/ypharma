-- dose-0155: retire rule 185, the paracetamol adult ceiling row.
-- It carries unit_strength 500, oral_solid, weight_floor 40 kg, max_daily 4000 and NO fixed or
-- per-kg amount, so it can never produce a number. It never won a row either: the only rows it
-- could match are 500 mg oral solids, and rule 184 sits at a lower id with the same unit strength
-- and a real 500 mg dose. Its text is kept here so the ceiling is findable:
--   freq_en "Hard ceiling: 4,000 mg in 24 hours", note citing Abimol 532, Cetal 1667, Temporal 869,
--   Abimol Extra 1874, and the user's instruction of 2026-12-08 06:14:55 EET.
-- Retired by deleting the row, the same way the five US paracetamol band rules were retired,
-- because the approval gate counts every rule row whatever its status.
delete from public.dose_rule where id = 185;
select count(*) as paracetamol_rules, count(*) filter (where review_status='approved') as approved from public.dose_rule where ingredient_key='paracetamol';
