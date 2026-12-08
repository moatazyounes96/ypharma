-- dose-0131: three more of the no-row products, written from their own leaflet's composition line.
--
-- All three rows carry the same catalogue leaflet text (3121 chars), which names the product as
-- E-MOXCLAV, and the Drive folder holds the strength-specific E-MOXCLAV leaflets for each of them.
-- The composition line agrees exactly with the concentration already stored on the map row in every
-- case, so nothing is inferred and nothing is substituted from another brand.
--
-- 79184, concentration 45.7 mg/mL = 228.5/5 mL. EDA-25783 E-MOXCLAV 228.5 mg/5 mL, "Each 5 ml
--   contains: Amoxycillin trihydrate 229.55 mg Equivalent to Amoxycillin 200 mg; Potassium
--   clavulanate with syloid (1:1) 67.9 mg Equivalent to Clavulanic acid 28.5 mg".
-- 79186, concentration 91.4 mg/mL = 457/5 mL. EDA-25784 E-moxclav 457 mg/5 mL, "Each 5ml contains:
--   Amoxycillin trihydrate 459.2 mg Equivalent to Amoxycillin 400 mg; Potassium clavulanate with
--   syloid (1:1) 135.8 mg Equivalent to clavulanic acid 57 mg".
-- 81143, concentration 128.58 mg/mL = 642.9/5 mL. EDA-33809 E-moxclav 642.9 mg/5 mL, "Each 5 ml
--   contains: Amoxycillin trihydrate 688.7 mg Equivalent to amoxycillin 600 mg; Potassium clavulanate
--   with syloid (1:1) 102.3 mg Equivalent to clavulanic acid 42.9 mg".
--
-- 79183 is NOT written: it is the tablet row with no strength stored, and the E-MOXCLAV tablet
-- leaflets in the folder are 375, 625 and 1000 mg, so which pack it is cannot be established.
--
-- Stored amounts are the stated active figures (amoxicillin base, clavulanic acid), matching the
-- convention used in dose-0129.

insert into public.product_ingredients (product_id, position, ingredient_en, ingredient_ar, strength_value, strength_unit, per_amount, origin)
select v.* from (values
 (79184, 1, 'Amoxicillin trihydrate', null, '200', 'mg', '5 ml', 'leaflet composition line'),
 (79184, 2, 'Clavulanic acid (as potassium clavulanate)', null, '28.5', 'mg', '5 ml', 'leaflet composition line'),
 (79186, 1, 'Amoxicillin trihydrate', null, '400', 'mg', '5 ml', 'leaflet composition line'),
 (79186, 2, 'Clavulanic acid (as potassium clavulanate)', null, '57', 'mg', '5 ml', 'leaflet composition line'),
 (81143, 1, 'Amoxicillin trihydrate', null, '600', 'mg', '5 ml', 'leaflet composition line'),
 (81143, 2, 'Clavulanic acid (as potassium clavulanate)', null, '42.9', 'mg', '5 ml', 'leaflet composition line')
) as v(product_id, position, ingredient_en, ingredient_ar, strength_value, strength_unit, per_amount, origin)
where not exists (select 1 from public.product_ingredients pi where pi.product_id = v.product_id);

update public.dose_product_map
   set rule_key = 'amoxicillin_clavulanate', ingredient_count = 2, is_combo = true,
       per_amount_text = '5 ml', rule_applies = true,
       form_note = 'Amoxicillin 200 mg with clavulanic acid 28.5 mg per 5 mL (E-MOXCLAV 228.5 mg/5 mL, EDA-25783). Ingredient rows written 2026-12-08 from that composition line, which matches the row concentration of 45.7 mg/mL.'
 where product_id = 79184;

update public.dose_product_map
   set rule_key = 'amoxicillin_clavulanate', ingredient_count = 2, is_combo = true,
       per_amount_text = '5 ml', rule_applies = true,
       form_note = 'Amoxicillin 400 mg with clavulanic acid 57 mg per 5 mL (E-MOXCLAV 457 mg/5 mL, EDA-25784). Ingredient rows written 2026-12-08 from that composition line, which matches the row concentration of 91.4 mg/mL.'
 where product_id = 79186;

update public.dose_product_map
   set rule_key = 'amoxicillin_clavulanate', ingredient_count = 2, is_combo = true,
       per_amount_text = '5 ml', rule_applies = true,
       form_note = 'Amoxicillin 600 mg with clavulanic acid 42.9 mg per 5 mL (E-MOXCLAV 642.9 mg/5 mL, EDA-33809). Ingredient rows written 2026-12-08 from that composition line, which matches the row concentration of 128.58 mg/mL.'
 where product_id = 81143;

select product_id, rule_key, ingredient_count, is_combo, rule_applies, concentration_mg_per_ml, form_class from public.dose_product_map where product_id in (79184, 79186, 81143) order by product_id;
select product_id, position, ingredient_en, strength_value, strength_unit, per_amount from public.product_ingredients where product_id in (79184, 79186, 81143) order by product_id, position;
