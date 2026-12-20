-- dose-0104: empty-set batch five, Xilone 5 mg/5 ml syrup
--
-- Authority: main agent 2026-12-08 12:16:54 EET ("Xilone 83022 against EDA-23266").
--
-- Leaflet EDA-23266 Xilone 5 mg/5 ml, section 2: "Each 5 ml syrup contains: prednisolone sodium phosphate
-- 6.7 mg (equivalent to 5 mg Prednisolone)". Base 5 mg per 5 ml, so the concentration column takes 1 mg/ml,
-- and the row carries the base figure, not the 6.7 mg salt weight.
--
-- The same brand's other documents are different packs and are not used here: EDA-23265 is the Forte
-- 15 mg/5 ml syrup, already rowed on 83023, and EDA-32447 is a 20 mg orodispersible tablet.

begin;

insert into product_ingredients (product_id, position, ingredient_en, strength_value, strength_unit, per_amount, origin)
values (83022, 1, 'Prednisolone', 5, 'mg', '5 ml', 'leaflet composition line — EDA-23266 Xilone 5 mg/5 ml');

update dose_product_map m set ingredient_count = 1, is_combo = false,
       concentration_mg_per_ml = 1, per_amount_text = '5 ml'
 where m.product_id = 83022;

commit;
