-- dose-0040: 54 oral liquids switched on after checking their concentration against their registration rows.
--
-- Every one of these belongs to an ingredient that already has an approved rule written for oral liquids or for any
-- oral form, so no clinical content changes. What was missing was the map flag. Each product was checked the same way
-- as the amoxicillin + clavulanic acid batch: a strength from its own registration row divided by the volume in
-- per_amount had to agree with the mg/mL the map holds, within 2 percent. Five disagreed and five had no ingredient
-- rows; all ten stay refused and belong on the repair list.
--
-- The biggest groups here are paracetamol 29, amoxicillin 15, metronidazole 4, ibuprofen 4 and clarithromycin 3.

update public.dose_product_map set rule_applies = true
where form_class = 'liquid' and rule_applies = false and form_note is null
  and concentration_mg_per_ml is not null
  and product_id in (
    256, 522, 617, 621, 666, 715, 1306, 1588, 2338, 2499, 2619, 2979,
    3207, 3616, 3617, 3692, 3884, 3920, 4013, 4043, 4227, 4533, 5116, 5226,
    5276, 5487, 5488, 5594, 5697, 5897, 6031, 55075, 56491, 56627, 56734, 57010,
    59320, 59991, 60058, 60170, 60909, 60960, 79116, 79376, 79822, 80258, 80621, 80833,
    80898, 81074, 81819, 82046, 82899, 83161);

-- Verification: products calculating rises by 54, and refused rows fall to 1,988.
