-- 0004: take pregabalin's two paediatric seizure rules out of print. Idempotent.
--
-- Why: rules 262 (seizures_peds_30) and 263 (seizures_peds_lt30) are sourced from the US DailyMed
-- label and give weight-based paediatric doses from 1 month of age. The Egyptian leaflets for the
-- same drug (catalogue rows 3073 and 3131) state that safety and efficacy under 12 years are not
-- established and that no dosing recommendation can be made. A dose the Egyptian source of record
-- refuses to give must not print.
--
-- Effect on 2026-12-08: pregabalin now reads approved_count 5 of rule_count 7, so the ingredient gate
-- blocks it and its 106 calculating products go dark until the ingredient is re-sourced from
-- Egyptian leaflets and re-approved by the owner. Dark is the honest state; the screen says so.

update public.dose_rule
   set review_status = 'pending',
       reviewed_by = null,
       reviewed_at = null
 where id in (262, 263)
   and review_status is distinct from 'pending';

-- Verification: expect 5 approved and 2 pending, and approved_count 5 of rule_count 7.
--   select id, indication_key, review_status from public.dose_rule
--    where ingredient_key = 'pregabalin' order by id;
--   select * from public.dose_approval_public where ingredient_key = 'pregabalin';
