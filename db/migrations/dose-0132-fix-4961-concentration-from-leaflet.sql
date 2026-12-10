-- dose-0132: 4961 is the first row the leaflet index proved WRONG rather than missing.
--
-- The row stored 91.4 mg/mL, which is 457 mg over 5 mL, so it claimed the 400/57 pack. Its own
-- catalogue leaflet states, in the constitution section, "Each teaspoonful (5 mL) contains:
-- 200 mg amoxicillin and 28.5 mg clavulanic acid as the potassium salt." That is the 200/28.5
-- suspension, 228.5 mg over 5 mL, 45.7 mg/mL. The leaflet is the source and the row was the defect.
-- The folder file that states the same composition for an equivalent 200/28.5 product is
-- EDA-32462 (Augram 200-28.5), "clavulanic potassium 67.9 mg [equivalent to 28.5 mg clavulanic acid]".
--
-- Before: concentration_mg_per_ml 91.4, rule_key amoxicillin, ingredient_count 1, is_combo true,
--         rule_applies false, no ingredient rows.
-- After:  concentration_mg_per_ml 45.7, rule_key amoxicillin_clavulanate, ingredient_count 2,
--         is_combo true, rule_applies true, two ingredient rows from the leaflet sentence.
--
-- Nothing was inferred: 45.7 is 228.5 over 5, the amount the leaflet states.

insert into public.product_ingredients (product_id, position, ingredient_en, ingredient_ar, strength_value, strength_unit, per_amount, origin)
select v.* from (values
 (4961, 1, 'Amoxicillin trihydrate', null, '200', 'mg', '5 ml', 'leaflet composition line'),
 (4961, 2, 'Clavulanic acid (as potassium clavulanate)', null, '28.5', 'mg', '5 ml', 'leaflet composition line')
) as v(product_id, position, ingredient_en, ingredient_ar, strength_value, strength_unit, per_amount, origin)
where not exists (select 1 from public.product_ingredients pi where pi.product_id = v.product_id);

update public.dose_product_map
   set rule_key = 'amoxicillin_clavulanate', ingredient_count = 2, is_combo = true,
       per_amount_text = '5 ml', concentration_mg_per_ml = 45.7, rule_applies = true,
       form_note = 'Amoxicillin 200 mg with clavulanic acid 28.5 mg per 5 mL. The row previously carried 91.4 mg/mL (457 mg over 5 mL, the 400/57 pack); its own leaflet states the 200/28.5 suspension, so the row was corrected to 45.7 mg/mL on 2026-12-08. Same composition stated in EDA-32462 (Augram 200-28.5).'
 where product_id = 4961;

select product_id, rule_key, ingredient_count, is_combo, rule_applies, concentration_mg_per_ml, form_class from public.dose_product_map where product_id = 4961;
select product_id, position, ingredient_en, strength_value, strength_unit, per_amount from public.product_ingredients where product_id = 4961 order by position;
