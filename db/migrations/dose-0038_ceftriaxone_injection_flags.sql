-- dose-0038: 36 ceftriaxone injections switched on. No rule changed.
--
-- Ceftriaxone already has two approved injection rules, 204 (50 to 75 mg/kg a day, bacterial infection) and 205
-- (100 mg/kg a day, meningitis), both written for the injection form. The 36 products below were refused only because
-- the map flag was off. They are vials of powder for reconstitution, so no mg/mL exists for them; the app shows the
-- dose in mg and adds a volume only when a concentration is present, which is the correct behaviour for a vial whose
-- diluent volume is chosen at the time of use. No concentration was invented.

update public.dose_product_map set rule_applies = true
where rule_key = 'ceftriaxone' and form_class = 'injection' and rule_applies = false and form_note is null
  and concentration_mg_per_ml is null
  and product_id in (
    131, 1008, 1107, 1108, 1110, 1111, 1615, 1616, 1988, 2725,
    2750, 3872, 4087, 5019, 5309, 5855, 5856, 6238, 6261, 6396,
    6397, 55041, 55141, 55903, 56054, 56956, 57914, 59180, 61397, 61961,
    80798, 82784, 82785, 82786, 82985, 82986);

-- Verification: products calculating rises by 36.
