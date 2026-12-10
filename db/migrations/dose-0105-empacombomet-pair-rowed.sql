-- dose-0105: the Empacombomet pair rowed from the pack each one actually is
--
-- Authority: main agent 2026-12-08 12:17:36 EET, which settled the packs from the catalogue's own strength
-- text: 59098 is "1000 mg" in English and "10 / 1000 مجم" in Arabic, one pack row, so the 10/1000 pack;
-- 79140 is "12.5/1000mg" in both languages, two pack rows, so the 12.5/1000 pack. He also noted the English
-- field is truncated, which is where the map's "empagliflozin, 1000" came from.
--
-- Leaflets used, both Zeta Pharma documents with a full ingredient section:
--   EDA-37461: "Empacombomet 10/1000 mg XR: Immediate-release layer: Active Ingredients: Empagliflozin
--     (micronized D90 NMT 10 µm) 10 mg ... Extended-release layer: Active Ingredients: Metformin HCl 1000 mg".
--   EDA-37462: the same document for the 12.5/1000 mg XR tablet, "Empagliflozin ... 12.5 mg" with
--     "Metformin HCl 1000 mg" in the extended-release layer.
--
-- The map was wrong in kind, not just in value: rule_key was the single-ingredient empagliflozin with
-- strength 1000. It becomes empagliflozin_metformin, the approved combination key (rule 364), with the
-- empagliflozin strength in strength_mg_per_unit, matching how the other products on that rule are set.
-- rule_applies is left false: switching a product on is a decision for main, not a side effect of rowing it.

begin;

insert into product_ingredients (product_id, position, ingredient_en, strength_value, strength_unit, per_amount, origin)
values
  (59098, 1, 'Empagliflozin', 10,   'mg', 'extended-release tablet', 'leaflet composition line — EDA-37461 Empacombomet 10/1000 mg XR'),
  (59098, 2, 'Metformin hydrochloride', 1000, 'mg', 'extended-release tablet', 'leaflet composition line — EDA-37461 Empacombomet 10/1000 mg XR'),
  (79140, 1, 'Empagliflozin', 12.5, 'mg', 'extended-release tablet', 'leaflet composition line — EDA-37462 Empacombomet 12.5/1000 mg XR'),
  (79140, 2, 'Metformin hydrochloride', 1000, 'mg', 'extended-release tablet', 'leaflet composition line — EDA-37462 Empacombomet 12.5/1000 mg XR');

update dose_product_map
   set rule_key = 'empagliflozin_metformin', ingredient_count = 2, is_combo = true,
       per_amount_text = 'extended-release tablet',
       form_note = 'Rows written 2026-12-08 from the pack the catalogue strength text names (EDA-37461 for the 10/1000, EDA-37462 for the 12.5/1000). Left switched off pending main''s word on bringing it on.'
 where product_id = 59098;
update dose_product_map set strength_mg_per_unit = 10 where product_id = 59098;
update dose_product_map set strength_mg_per_unit = 12.5 where product_id = 79140;
update dose_product_map
   set rule_key = 'empagliflozin_metformin', ingredient_count = 2, is_combo = true,
       per_amount_text = 'extended-release tablet'
 where product_id = 79140;

commit;

-- Part B (main, 12:18:38 EET): switch both on, after the rows, and show the printed calculation.
-- The card for rule 364 (fixed_mg_low 10, fixed_mg_high 25, per day, two doses) prints, for an adult at the
-- default two doses a day: "Per dose: 5 – 12.5 mg" and "Daily total: 10 – 25 mg (the label states a daily
-- amount)". The app prints no tablet count for a solid, so the 10 mg and the 12.5 mg tablet print the same
-- card, and neither prints a number that depends on a tablet being split.
begin;
update dose_product_map set rule_applies = true
 where product_id in (59098, 79140) and rule_key = 'empagliflozin_metformin' and ingredient_count = 2;
commit;
