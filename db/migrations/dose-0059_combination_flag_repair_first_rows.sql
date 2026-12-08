-- dose-0059: first two rows of the combination-flag repair. Two products flagged as combinations whose own leaflet
-- names a single active ingredient.
--
-- 79022 Declophen Plus, 75 mg/3 ml ampoule: the leaflet (Drive "نشرات TXT", EDA-...-Declophen 75.000 mg-3ml-VERIFIED.txt,
-- section 2) states "The active ingredient is diclofenac sodium. Each 3 ml ampoule contains 75 mg diclofenac sodium."
-- One active ingredient, so is_combo is false and the ingredient count is 1.
--
-- 82664 Sycocetam 1000 mg film-coated tablet: the leaflet (EDA-...-Sycocetam 1000 mg) states "Each film-coated tablet
-- contains 1000 mg levetiracetam." One active ingredient.
--
-- Both writes are guarded on their before-value in the same session and logged; product_ingredients was not touched.
-- rule_applies stays false until the rule and strength match is checked for each product.

update public.dose_product_map set is_combo = false, ingredient_count = 1
 where product_id = 79022 and is_combo = true and ingredient_count = 2;

update public.dose_product_map set is_combo = false, ingredient_count = 1
 where product_id = 82664 and is_combo = true and ingredient_count = 2;
