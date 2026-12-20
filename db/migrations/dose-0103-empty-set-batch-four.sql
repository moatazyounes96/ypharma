-- dose-0103: empty-set batch four, three from their leaflets and one from the catalogue's own pack record
--
-- Authority: main agent 2026-12-08 12:14:17 and 12:15:58 EET (catalogue values for the six, read only).
--
-- Leaflets used:
--   EDA-18265 Suprax: "SUPRAX 100 mg / 5 ml Granules for oral suspension: Each 5 ml after reconstitution
--     contains cefixime trihydrate Micronized 111.9 mg, equivalent to 100 mg cefixime". The catalogue's own
--     strength text for 534 is "100 mg/5 ml" and every priced pack is 100 mg/5 ml, so the 200 mg/5 ml section
--     in the same leaflet is a different pack. Concentration column takes 20 mg/ml.
--   EDA-23265 Xilone Forte: "Each 5 ml syrup contains Prednisolone sodium phosphate 20.1 mg (Equivalent to
--     15 mg Prednisolone)". Base 15 mg per 5 ml, so 3 mg/ml.
--   EDA-24613 Kokast 4 mg: "Each tablet contains 4.15 mg montelukast sodium which corresponds to 4 mg of
--     montelukast" - base 4 mg per chewable tablet, matching the map's 4.
--   No leaflet for 3894 Dolphin k 75 SR, so this row rests on the catalogue's own pack record, which main
--     authorised at 12:15:58: "DOLPHIN K 75MG S.R. 20 CAPS." with each capsule containing 75 mg diclofenac
--     potassium. The origin says so plainly rather than implying a leaflet.
--
-- Left, with the reason:
--   80117 Suprax 200 mg: the Suprax 200 mg file carries the 200 mg/5 ml suspension composition, not a 200 mg
--     capsule, so the solid pack has no composition line in hand.
--   60274 Vonzasyance: the only document is a US patient information leaflet for vonoprazan 10 and 20 mg, not
--     a composition line for the Egyptian pack.
--   83022 Xilone (as opposed to Xilone Forte): the only Xilone leaflet is the Forte 15 mg/5 ml syrup, a
--     different pack.
--   78624 Azi Once: the files that matched the brand search are Azithrotreat and Azithrochidia, other brands.

begin;

insert into product_ingredients (product_id, position, ingredient_en, strength_value, strength_unit, per_amount, origin)
values
  (534,   1, 'Cefixime',            100, 'mg', '5 ml', 'leaflet composition line — EDA-18265 Suprax 100 mg/5 ml'),
  (83023, 1, 'Prednisolone',         15, 'mg', '5 ml', 'leaflet composition line — EDA-23265 Xilone Forte'),
  (79668, 1, 'Montelukast',           4, 'mg', 'chewable tablet', 'leaflet composition line — EDA-24613 Kokast 4 mg'),
  (3894,  1, 'Diclofenac potassium', 75, 'mg', 'extended-release capsule', 'catalogue pack record (main, 2026-12-08 12:15 EET): DOLPHIN K 75MG S.R. 20 CAPS, each capsule 75 mg diclofenac potassium; no leaflet in the folder');

update dose_product_map m set ingredient_count = 1, is_combo = false
 where m.product_id in (534, 83023, 79668, 3894);
update dose_product_map set concentration_mg_per_ml = 20, per_amount_text = '5 ml' where product_id = 534;
update dose_product_map set concentration_mg_per_ml = 3,  per_amount_text = '5 ml' where product_id = 83023;
update dose_product_map set strength_mg_per_unit = 4,     per_amount_text = 'chewable tablet' where product_id = 79668;
update dose_product_map set strength_mg_per_unit = 75,    per_amount_text = 'extended-release capsule' where product_id = 3894;

commit;
