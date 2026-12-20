-- dose-0100: first batch of the products that are mapped and switched on with no ingredient rows
--
-- Authority: main agent messages 2026-12-08 12:12:44 and 12:13:36 EET: the empty set is the next batch,
-- mapped products first, about ten at a time, each row from the product's own leaflet, nothing filled from
-- another product's entry, and no product switched off as a way of closing the gap.
--
-- This batch: four products whose leaflet is in hand and whose form matches the map. Six more were looked at
-- and left for the next pass, named at the bottom.
--
-- Leaflets used:
--   EDA-18891 Romalex: "Each 3ml ampoule contains 75 mg Diclofenac Sodium" (injection, matches the map's
--     route_class injection).
--   EDA-21621 Ibufen: "IBUFEN 200MG TABLET: Each tablet contains: Ibuprofen 200 mg".
--   EDA-23265 Xilone Forte: "Each 5 ml syrup contains: Prednisolone sodium phosphate 20.1 mg (Equivalent to
--     15 mg Prednisolone)" - the base is 15 mg per 5 ml, so the concentration column takes 3 mg/ml.
--   EDA-25646 Raspelocin: "Each film coated tablet contains moxifloxacin hydrochloride 436.8 mg (Eq. to 400 mg
--     moxifloxacin base)" - the base figure, 400 mg.
--
-- Not done in this batch, with the reason:
--   534 Suprax: the leaflet covers 100 mg/5 ml and 200 mg/5 ml suspensions and the map says liquid, so the pack
--     cannot be told apart from the map alone.
--   1797 Azrolid: the 500 mg tablet leaflet carries a 5 ml suspension composition section as well, and the map
--     says solid; the pack is ambiguous until the catalogue's strength text is readable.
--   803 Predni-Raz, 3149 Flavicef, 3894 Dolphin k 75 SR, 3985 Kokast: no leaflet of that brand in the folder.

begin;

insert into product_ingredients (product_id, position, ingredient_en, strength_value, strength_unit, per_amount, origin)
values
  (407,  1, 'Diclofenac sodium', 75,  'mg', '3 ml ampoule',      'leaflet composition line — EDA-18891 Romalex'),
  (1343, 1, 'Ibuprofen',         200, 'mg', 'tablet',            'leaflet composition line — EDA-21621 Ibufen'),
  (2711, 1, 'Prednisolone',      15,  'mg', '5 ml',              'leaflet composition line — EDA-23265 Xilone Forte'),
  (3418, 1, 'Moxifloxacin',      400, 'mg', 'film-coated tablet','leaflet composition line — EDA-25646 Raspelocin');

update dose_product_map m
   set ingredient_count = 1, is_combo = false
 where m.product_id in (407, 1343, 2711, 3418);

update dose_product_map set strength_mg_per_unit = 75,  per_amount_text = '3 ml ampoule'       where product_id = 407;
update dose_product_map set strength_mg_per_unit = 200, per_amount_text = 'tablet'             where product_id = 1343;
update dose_product_map set concentration_mg_per_ml = 3, per_amount_text = '5 ml'              where product_id = 2711;
update dose_product_map set strength_mg_per_unit = 400, per_amount_text = 'film-coated tablet' where product_id = 3418;

commit;
