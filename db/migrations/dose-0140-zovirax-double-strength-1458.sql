-- dose-0140: 1458, Zovirax Double Strength oral suspension, 400 mg/5 mL (80 mg/mL).
--
-- Pack identity settled from the catalogue's own row text, not inferred: trade name "Zovirax Double
-- Strength", name strength "400 mg/5 ml", form Suspension, oral, composition "Contains: aciclovir
-- 400 mg/5 ml". The leaflet that states the same composition is EDA-21296, Zovirax Double Strength
-- 400 mg oral Suspension, section 2: "Aciclovir 400mg/5ml", section 3 "Oral Suspension".
--
-- The row had no ingredient record and therefore no concentration, so nothing could divide by it.
-- Rule 394 (oral liquid, 200 mg five times a day) was already approved in dose-0136 from the Zovirax
-- tablets leaflet EDA-23536, which gives the suspension regimen in the same words.
-- The app will print 200 / 80 = 2.5 mL per dose.

insert into public.product_ingredients (product_id, position, ingredient_en, ingredient_ar,
  strength_value, strength_unit, per_amount, origin)
select v.* from (values
 (1458, 1, 'Aciclovir', null, '400', 'mg', '5 ml', 'leaflet composition line (EDA-21296)')
) as v(product_id, position, ingredient_en, ingredient_ar, strength_value, strength_unit, per_amount, origin)
where not exists (select 1 from public.product_ingredients p where p.product_id = 1458);

update public.dose_product_map
   set concentration_mg_per_ml = 80,
       rule_applies = true,
       form_note = 'Concentration 80 mg/mL from the pack''s own record (Zovirax Double Strength, 400 mg/5 ml) and its leaflet EDA-21296, composition line "Aciclovir 400mg/5ml". Rule 394 divides the 200 mg dose by it.'
 where product_id = 1458;

select product_id, rule_key, rule_applies, form_class, concentration_mg_per_ml
  from public.dose_product_map where product_id = 1458;
