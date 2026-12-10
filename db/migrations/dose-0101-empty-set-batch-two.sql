-- dose-0101: empty-set batch two, two products whose own leaflet names the pack unambiguously
--
-- Authority: main agent 2026-12-08 12:14:17 EET ("carry on with batch two on the products you can source now").
--
-- Leaflets used:
--   EDA-34022 V-Gone: "Each film coated tablet contains: Sildenafil citrate 140.48 mg (Equivalent to 100 mg
--     Sildenafil)" - base 100 mg, and the map carried no strength at all.
--   EDA-33964 Tamilavir: "Each Hard Gelatin Capsule contains: Oseltamivir Phosphate 98.52mg (Equivalent to
--     Oseltamivir 75mg)" - base 75 mg, which matches the map's 75.
--
-- Everything else in this batch position has no leaflet of that brand in the folder, so it waits for the
-- catalogue side rather than being filled from a neighbour.

begin;

insert into product_ingredients (product_id, position, ingredient_en, strength_value, strength_unit, per_amount, origin)
values
  (56486, 1, 'Sildenafil',  100, 'mg', 'film-coated tablet', 'leaflet composition line — EDA-34022 V-Gone'),
  (56532, 1, 'Oseltamivir', 75,  'mg', 'capsule',            'leaflet composition line — EDA-33964 Tamilavir');

update dose_product_map m set ingredient_count = 1, is_combo = false
 where m.product_id in (56486, 56532);
update dose_product_map set strength_mg_per_unit = 100, per_amount_text = 'film-coated tablet' where product_id = 56486;
update dose_product_map set strength_mg_per_unit = 75,  per_amount_text = 'capsule'             where product_id = 56532;

commit;
