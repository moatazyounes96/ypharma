-- dose-0035: 42 amoxicillin + clavulanic acid oral liquids switched on after checking their concentration.
--
-- These liquids were refused with no form note, and their rules 193 (7:1, 25 to 45 mg/kg a day) and 194 (4:1, 20 to
-- 40 mg/kg a day) are mg/kg rules, so nothing about the product strength blocks them. What blocked them was the map
-- flag. Each of the 42 was checked against its own registration rows in product_ingredients: the amoxicillin
-- strength_value divided by the volume in per_amount equals the mg/mL the map holds, to within 2 percent. No
-- concentration was invented and no row with a mismatch was switched on.
--
-- 26 liquids stay refused: 19 have no ingredient rows recorded, and 7 disagree with the catalogue (for example row
-- 617 holds 31.2 mg/mL in the map against 25 mg/mL in its registration row). Those are on the repair list instead.

update public.dose_product_map set rule_applies = true
where rule_key = 'amoxicillin_clavulanate' and form_class = 'liquid' and rule_applies = false and form_note is null
  and concentration_mg_per_ml is not null
  and product_id in (
    512, 1064, 1166, 1922, 1949, 2620, 3093, 3188, 3333, 3334, 3431, 3671,
    3749, 3999, 4531, 4659, 6693, 6694, 54694, 54714, 54878, 56085, 56211, 56335,
    57028, 59338, 78610, 78611, 78612, 79030, 79665, 79915, 79916, 80525, 80622, 80623,
    80624, 80626, 80628, 80993, 81359, 82019);

-- Verification: products calculating rises by 42, and the 7 mismatched rows are still refused.
