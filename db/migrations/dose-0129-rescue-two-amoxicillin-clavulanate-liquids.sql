-- dose-0129: the two of the six rescuable no-row products whose own leaflet states a composition line
-- that matches the row. Ingredient rows only; nothing invented.
--
-- 4923: catalogue leaflet, "Each teaspoonful (5 mL) contains 600 mg of amoxicillin as the trihydrate
-- and 42.9 mg of clavulanic acid as the potassium salt" (AVEROBIOS 642.9 mg/5 mL). The map row already
-- carried 128.58 mg/mL, which is 642.9/5, so the row and the leaflet agree. Key corrected from
-- amoxicillin to amoxicillin_clavulanate: it is a two-ingredient pack and the map already had
-- is_combo true with ingredient_count 1.
--
-- 55395: catalogue leaflet, "Each teaspoonful (5 mL) will hold 600 mg amoxicillin as the trihydrate and
-- 42.9 mg of clavulanic acid as the potassium salt" (AUGRAM 600/42.9 mg). Concentration set to 128.58
-- mg/mL, which is the sum over 5 mL.
--
-- 82624 is written too, omeprazole 40 mg with sodium bicarbonate 1100 mg, because its leaflet states
-- that composition for the 40 mg capsule, but it stays switched off: every omeprazole rule in the set
-- carries unit_strength 20, so no rule can match a 40 mg capsule and switching it on would only add a
-- product that prints nothing.
--
-- 4961 and 80107/80108 are NOT written: see the report. 4961's leaflet states 200 mg amoxicillin with
-- 28.5 mg clavulanic acid per 5 mL while its map row carries 91.4 mg/mL, and the two cannot both be
-- right; 80107 and 80108 share a leaflet that covers both the 20 mg and the 40 mg capsule, so which row
-- is which cannot be established from it.

insert into public.product_ingredients (product_id, position, ingredient_en, ingredient_ar, strength_value, strength_unit, per_amount, origin) values
 (4923, 1, 'Amoxicillin trihydrate', null, '600', 'mg', '5 ml', 'leaflet composition line'),
 (4923, 2, 'Clavulanic acid (as potassium clavulanate)', null, '42.9', 'mg', '5 ml', 'leaflet composition line'),
 (55395, 1, 'Amoxicillin trihydrate', null, '600', 'mg', '5 ml', 'leaflet composition line'),
 (55395, 2, 'Clavulanic acid (as potassium clavulanate)', null, '42.9', 'mg', '5 ml', 'leaflet composition line'),
 (82624, 1, 'Omeprazole', null, '40', 'mg', 'capsule', 'leaflet composition line'),
 (82624, 2, 'Sodium bicarbonate', null, '1100', 'mg', 'capsule', 'leaflet composition line');

update public.dose_product_map
   set rule_key = 'amoxicillin_clavulanate', ingredient_count = 2, is_combo = true,
       per_amount_text = '5 ml', rule_applies = true,
       form_note = 'Amoxicillin 600 mg with clavulanic acid 42.9 mg per 5 mL (AVEROBIOS 642.9 mg/5 mL). Ingredient rows written 2026-12-08 from the catalogue leaflet composition line, which matches the row concentration of 128.58 mg/mL.'
 where product_id = 4923;

update public.dose_product_map
   set rule_key = 'amoxicillin_clavulanate', ingredient_count = 2, is_combo = true,
       per_amount_text = '5 ml', concentration_mg_per_ml = 128.58, rule_applies = true,
       form_note = 'Amoxicillin 600 mg with clavulanic acid 42.9 mg per 5 mL (AUGRAM 600/42.9 mg). Ingredient rows written 2026-12-08 from the catalogue leaflet composition line; concentration set from that line, 642.9 mg over 5 mL.'
 where product_id = 55395;

update public.dose_product_map
   set ingredient_count = 2, is_combo = true,
       form_note = 'Omeprazole 40 mg with sodium bicarbonate 1100 mg per capsule (STOMIGAS). Ingredient rows written 2026-12-08 from the catalogue leaflet composition line. Left switched off: every omeprazole rule carries unit_strength 20, so no rule can match a 40 mg capsule yet.'
 where product_id = 82624;

select product_id, rule_key, ingredient_count, is_combo, rule_applies, concentration_mg_per_ml, per_amount_text from public.dose_product_map where product_id in (4923,55395,82624) order by product_id;
select product_id, position, ingredient_en, strength_value, strength_unit, per_amount from public.product_ingredients where product_id in (4923,55395,82624) order by product_id, position;
