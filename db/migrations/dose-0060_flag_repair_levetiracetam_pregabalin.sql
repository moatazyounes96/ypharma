-- dose-0060: three more flag repairs on leaflet evidence, all single-ingredient products flagged as combinations.
--
-- 79635 and 79636 Kepradil 500 mg film-coated tablets: leaflet section 2 (Drive "نشرات TXT", EDA-...-Kepradil 500 mg-VERIFIED.txt)
-- states "Each film-coated tablet contains 500 mg levetiracetam". One active ingredient. Rule 251 (oral solid, 1000-3000 mg a
-- day) already covers this tablet size, and other 500 mg levetiracetam tablets are already calculating under it, so the
-- product is switched on with the flag repair.
--
-- 82002 Nervatin 75 mg hard capsule: leaflet states "Pregabalin 75mg". One active ingredient. Pregabalin 75 mg capsules are
-- already calculating under the 150-600 mg a day rules.
--
-- Their ingredient rows still carry junk names ("Single-use", "Nervatin"). That is a product_ingredients write and stays
-- untouched until the catalogue authority arrives; it does not change the dose this product gets.
--
-- Every write is guarded on its before-value.

update public.dose_product_map set is_combo = false, ingredient_count = 1, rule_applies = true
 where product_id = 79635 and is_combo = true and ingredient_count = 2;

update public.dose_product_map set is_combo = false, ingredient_count = 1, rule_applies = true
 where product_id = 79636 and is_combo = true and ingredient_count = 2;

update public.dose_product_map set is_combo = false, ingredient_count = 1, rule_applies = true
 where product_id = 82002 and is_combo = true and ingredient_count = 2;
