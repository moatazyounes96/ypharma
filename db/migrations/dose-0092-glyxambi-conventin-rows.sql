-- dose-0092: ingredient rows for the two Glyxambi packs and Conventin 400, all from their own EDA leaflets.
--
-- 83150 Glyxambi 10/5 and 83151 Glyxambi 25/5 - one leaflet covers both packs (EDA 35168 / EDA 35169,
-- section 2): "Each film-coated tablet contains 10 mg empagliflozin and 5 mg linagliptin" and
-- "Each film-coated tablet contains 25 mg empagliflozin and 5 mg linagliptin".
-- Both had rule_key empagliflozin with is_combo true and one row; they are now empagliflozin_linagliptin,
-- two rows, is_combo true, rule 370 (adult, oral_solid, 10-25 mg empagliflozin per day) applies.
--
-- 61985 Conventin 400 - the Conventin 100 mg leaflet (EDA 22655, section 2) states
-- "Each Conventin 400 mg Hard Gelatin Capsules contains: Active ingredient: Gabapentin 400 mg", and the
-- leaflet's title line names the range (gabapentin 100 mg, 300 mg, 400 mg). That settles the pack the map
-- had refused: per_amount_text moves from "tablet" to "capsule" and the form_note is cleared.
-- Gabapentin rules 243/244 (adult, oral_any) apply.
--
-- Still without rows, on the leaflets-we-need list: 78937 Rani (the only file named Rani-F, EDA 34553, is
-- an Olgafam famotidine leaflet for a different product) and 59098 / 79140 Empacombomet (the only file
-- present, EDA 37462, is a US-style Medication Guide with no composition line).

insert into public.product_ingredients (product_id, position, ingredient_en, strength_value, strength_unit, per_amount, origin) values
 (83150, 1, 'Empagliflozin', '10', 'mg', 'tablet', 'leaflet composition line'),
 (83150, 2, 'Linagliptin',  '5',  'mg', 'tablet', 'leaflet composition line'),
 (83151, 1, 'Empagliflozin', '25', 'mg', 'tablet', 'leaflet composition line'),
 (83151, 2, 'Linagliptin',  '5',  'mg', 'tablet', 'leaflet composition line'),
 (61985, 1, 'Gabapentin',   '400','mg', 'capsule','leaflet composition line');

update public.dose_product_map set rule_key='empagliflozin_linagliptin', is_combo=true, ingredient_count=2,
       route_class='oral', form_class='solid', strength_mg_per_unit=10.0, per_amount_text='tablet',
       form_note=null, rule_applies=true where product_id=83150;
update public.dose_product_map set rule_key='empagliflozin_linagliptin', is_combo=true, ingredient_count=2,
       route_class='oral', form_class='solid', strength_mg_per_unit=25.0, per_amount_text='tablet',
       form_note=null, rule_applies=true where product_id=83151;
update public.dose_product_map set rule_key='gabapentin', is_combo=false, ingredient_count=1,
       route_class='oral', form_class='solid', strength_mg_per_unit=400.0, per_amount_text='capsule',
       form_note=null, rule_applies=true where product_id=61985;
