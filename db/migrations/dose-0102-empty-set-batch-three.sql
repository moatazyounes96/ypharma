-- dose-0102: empty-set batch three, the packs whose own leaflet states the strength the map already carries
--
-- Authority: main agent 2026-12-08 12:14:17 EET ("carry on with batch two on the products you can source now").
--
-- Leaflets used:
--   EDA-36956 Zatorva 20 mg: "Zatorva 20 mg film coated tablet: Each film-coated tablet contains 20 mg
--     atorvastatin base (as atorvastatin calcium trihydrate 21.650 mg)".
--   EDA-36958 Zatorva 40 mg: same document, "40 mg atorvastatin base (as atorvastatin calcium trihydrate
--     43.300 mg)".
--   EDA-18891 Romalex: "Each 3ml ampoule contains 75 mg Diclofenac Sodium". It is the only Romalex injection
--     leaflet in the set - the other three are a 50 mg tablet, a 25 mg form and suppositories - and all three
--     of these products are mapped as injection with no strength, so the pack is the 75 mg/3 ml ampoule. That
--     inference is recorded on the row, not hidden.
--
-- Looked at and left, with the reason:
--   EDA-20470, named "Azrolid 500 mg", carries the 200 mg/5 ml suspension composition section inside it, so the
--     500 mg tablet figure is not in hand and the file name is not evidence.
--   Kokast 4 mg (EDA-24613) and Suprax 200 mg (EDA-18264) are patient leaflets with no composition section.

begin;

insert into product_ingredients (product_id, position, ingredient_en, strength_value, strength_unit, per_amount, origin)
values
  (62110, 1, 'Atorvastatin',     20, 'mg', 'film-coated tablet', 'leaflet composition line — EDA-36956 Zatorva 20 mg'),
  (62111, 1, 'Atorvastatin',     40, 'mg', 'film-coated tablet', 'leaflet composition line — EDA-36958 Zatorva 40 mg'),
  (82446, 1, 'Diclofenac sodium', 75, 'mg', '3 ml ampoule', 'leaflet composition line — EDA-18891 Romalex; only Romalex injection in the set is the 75 mg/3 ml ampoule'),
  (82447, 1, 'Diclofenac sodium', 75, 'mg', '3 ml ampoule', 'leaflet composition line — EDA-18891 Romalex; only Romalex injection in the set is the 75 mg/3 ml ampoule'),
  (82448, 1, 'Diclofenac sodium', 75, 'mg', '3 ml ampoule', 'leaflet composition line — EDA-18891 Romalex; only Romalex injection in the set is the 75 mg/3 ml ampoule');

update dose_product_map m set ingredient_count = 1, is_combo = false
 where m.product_id in (62110, 62111, 82446, 82447, 82448);
update dose_product_map set strength_mg_per_unit = 20, per_amount_text = 'film-coated tablet' where product_id = 62110;
update dose_product_map set strength_mg_per_unit = 40, per_amount_text = 'film-coated tablet' where product_id = 62111;
update dose_product_map set strength_mg_per_unit = 75, per_amount_text = '3 ml ampoule'       where product_id in (82446, 82447, 82448);

commit;
