-- dose-0039: 59 more injections switched on, where the ingredient already had an approved injection rule.
--
-- These are diclofenac 22, cefotaxime 19, paracetamol 13 and ondansetron 5. Each ingredient has an approved rule
-- written for the injection form, so nothing clinical changes here; the map flag was the only thing keeping them off.
-- All 59 have no mg/mL recorded, which for a vial of powder or an ampoule dosed as a fixed amount is correct: the app
-- shows the dose in mg and adds a volume only when a concentration exists. That also covers the diclofenac ampoules
-- and paracetamol infusions whose registration rows disagree about concentration, which stay on the repair list for
-- the concentration itself but no longer need a person to see a dose in mg.

update public.dose_product_map set rule_applies = true
where form_class = 'injection' and rule_applies = false and form_note is null and concentration_mg_per_ml is null
  and rule_key in ('diclofenac', 'cefotaxime', 'paracetamol', 'ondansetron')
  and product_id in (
    407, 507, 1421, 2071, 2072, 3210, 3211, 4420, 4496, 5895, 6607, 55800,
    55801, 55874, 56099, 56100, 56705, 56833, 56836, 57051, 57382, 58636, 58770, 58771,
    59032, 59298, 59630, 61328, 70224, 70236, 70287, 70331, 70332, 70333, 70334, 70335,
    70348, 70349, 70350, 70773, 70777, 70778, 70779, 70780, 70781, 70783, 70784, 78802,
    79505, 79506, 79553, 80797, 80808, 80809, 82446, 82447, 82448, 82896, 82897);

-- Verification: products calculating rises by 59.
