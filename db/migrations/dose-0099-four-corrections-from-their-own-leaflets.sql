-- dose-0099: the four corrections main asked for after the removed-row audit, each from its own leaflet
--
-- Authority: main agent messages 2026-12-08 12:10:23 and 12:12:05 EET.
--   1. 507 Danofran: settle the ondansetron figure from the leaflet.
--   2. 3250 Disprelone-D: settle the prednisolone figure from the leaflet.
--   3. 55413 Atozet 10 mg: restore both actives from the leaflet.
--   4. Nexirozova 79061/79676/83192: switch off, write the rosuvastatin row, switch back on only if the
--      strength matches; 4772 and 6668 get their row too.
--
-- Leaflets used, all in the Drive VERIFIED set:
--   EDA-18447 Danofran 2 mg/ml: "2 ml glass ampoules each containing 5 mg ondansetron as hydrochloride
--     dihydrate in aqueous solution equivalent to 4 mg ondansetron base". So the base figure is 4 mg per 2 ml,
--     and the surviving row carried the salt figure, 5 mg, on the base ingredient. That is the wrong figure.
--   EDA-25913 Disprelone-D: "Prednisolone sodium metasulphobenzoate 31.4 mg Eq. to prednisolone base 20 mg"
--     per dispersible tablet. The surviving row, Prednisolone base 20 mg, is right; the removed 4 mg ester row
--     was the error, and the map's strength_mg_per_unit still carried that 4. Nothing is written to the row.
--   EDA-32418 Atozet: "Each film-coated tablet contains 10 mg ezetimibe and 10 mg, 20 mg, 40 mg, or 80 mg
--     atorvastatin (as atorvastatin calcium trihydrate)". The 10/10 pack is atorvastatin 10 with ezetimibe 10.
--   EDA-26589 Nexirozova: "5.2 mg rosuvastatin calcium ... equivalent to 5 mg rosuvastatin", 10.4 mg equivalent
--     to 10 mg, 20.8 mg equivalent to 20 mg, per tablet. Base figures 5, 10 and 20 mg.
--
-- Nothing here touches dose_rule, rules_version or any approval row.

begin;
-- Part A: the three Nexirozova products go dark before anything is written, so nothing can print in between.
update dose_product_map set rule_applies = false
 where product_id in (79061, 79676, 83192) and rule_applies = true;
commit;

begin;

-- 1. 507 Danofran: the base figure, per 2 ml ampoule.
update product_ingredients set strength_value = 4, strength_unit = 'mg', per_amount = '2 ml'
 where product_id = 507 and position = 1 and ingredient_en = 'Ondansetron' and strength_value = '5';
update dose_product_map set strength_mg_per_unit = 4, per_amount_text = '2 ml'
 where product_id = 507 and rule_key = 'ondansetron';

-- 2. 3250 Disprelone-D: the map still carried the removed 4 mg; the leaflet says 20 mg base.
update dose_product_map set strength_mg_per_unit = 20, per_amount_text = 'dispersible tablet'
 where product_id = 3250 and rule_key = 'prednisolone';

-- 3. 55413 Atozet 10 mg: both actives back, from the leaflet. Stays dark; the 10/10 pack is also held by
--    3651 Atoreza, so switching this one on is main's call, not a silent one here.
insert into product_ingredients (product_id, position, ingredient_en, strength_value, strength_unit, per_amount, origin)
values
  (55413, 1, 'Ezetimibe', 10, 'mg', 'film-coated tablet', 'leaflet composition line — EDA-32418 Atozet'),
  (55413, 2, 'Atorvastatin', 10, 'mg', 'film-coated tablet', 'leaflet composition line — EDA-32418 Atozet');
update dose_product_map
   set ingredient_count = 2, is_combo = true,
       form_note = 'Rows restored 2026-12-08 from EDA-32418 Atozet: 10 mg ezetimibe with 10 mg atorvastatin per film-coated tablet. Left dark because the 10/10 pack is also held by 3651 Atoreza; switching it on is a decision, not a repair.'
 where product_id = 55413;

-- 4. Nexirozova: rosuvastatin at the stated strength, then back on where the strength matches the map.
insert into product_ingredients (product_id, position, ingredient_en, strength_value, strength_unit, per_amount, origin)
values
  (83192, 1, 'Rosuvastatin', 5,  'mg', 'tablet', 'leaflet composition line — EDA-26589 Nexirozova'),
  (79061, 1, 'Rosuvastatin', 10, 'mg', 'tablet', 'leaflet composition line — EDA-26589 Nexirozova'),
  (79676, 1, 'Rosuvastatin', 20, 'mg', 'tablet', 'leaflet composition line — EDA-26589 Nexirozova'),
  (4772,  1, 'Rosuvastatin', 5,  'mg', 'tablet', 'leaflet composition line — EDA-26589 Nexirozova; strength from the catalogue record for this pack'),
  (6668,  1, 'Rosuvastatin', 10, 'mg', 'tablet', 'leaflet composition line — EDA-26589 Nexirozova; strength from the catalogue record for this pack');

update dose_product_map m set ingredient_count = 1, is_combo = false, rule_applies = true
 where m.product_id in (79061, 79676, 83192)
   and exists (select 1 from product_ingredients p
               where p.product_id = m.product_id and p.ingredient_en = 'Rosuvastatin'
                 and p.strength_value = m.strength_mg_per_unit::text);

commit;

-- Part C: the switch-back-on above matched nothing because strength_value is text ('10') and the map's
-- strength_mg_per_unit is numeric ('10.0'), so the text comparison failed. Re-run it on a numeric compare.
begin;
update dose_product_map m set rule_applies = true
 where m.product_id in (79061, 79676, 83192)
   and m.rule_applies = false
   and exists (select 1 from product_ingredients p
               where p.product_id = m.product_id and p.ingredient_en = 'Rosuvastatin'
                 and p.strength_value::numeric = m.strength_mg_per_unit);
commit;

-- Part D: the same text/numeric mismatch left ingredient_count at 0 on the three Nexirozova rows; each holds
-- exactly one row now, so the count is 1 and it is not a combination.
begin;
update dose_product_map m set ingredient_count = (select count(*) from product_ingredients p where p.product_id = m.product_id),
       is_combo = ((select count(*) from product_ingredients p where p.product_id = m.product_id) > 1)
 where m.product_id in (79061, 79676, 83192);
commit;

-- Part E (main, 12:13 EET): 55413 Atozet 10 mg goes on. A second brand at the same composition is normal in
-- this catalogue; the duplicate note stays in the record, not in the visibility.
begin;
update dose_product_map
   set rule_applies = true, strength_mg_per_unit = 10, per_amount_text = 'film-coated tablet',
       form_note = 'Shares its composition with 3651 Atoreza 10/10 (ezetimibe 10 mg with atorvastatin 10 mg per film-coated tablet); rows restored 2026-12-08 from EDA-32418 Atozet.'
 where product_id = 55413 and rule_key = 'ezetimibe_atorvastatin';
commit;
