-- dose-0242: the eight cefalexin solid rows that had no composition value, from the Egyptian leaflets.
--
-- These are the cefalexin rows in the twenty-seven solid rows with an empty ingredient strength. Their own
-- catalogue cell states the label strength (250 mg, 500 mg, 1000 mg, 1 g), and the Egyptian leaflets state
-- what that strength means: "Ceporex 250 mg Each tablet contains 262.9 mg Cephalexin monohydrate compacted
-- equivalent to 250 mg anhydrous cephalexin", the same sentence at 500 mg and 1 gm (EDA-25020), and
-- "cefalexin monohydrate 526 mg equivalent to 500mg of cefalexin base" for the 500 mg capsule (EDA-28224).
-- So the catalogue's figure is already the base strength and nothing is converted; the map simply had no
-- value at all.
--
-- The other nineteen rows of the twenty-seven are NOT in this migration. Eleven of them (cefdinir,
-- ciprofloxacin, metronidazole tablets, azithromycin capsules) have no Egyptian leaflet in the folder and
-- need a search of the Drive نشرات folder first; eight (Rani-F, KOKAST, Oxfed, Vonzasyance, the paracetamol
-- rows, rivaroxaban) carry no strength in the catalogue either, so the row's identity has to be settled
-- before any strength can be written. None of them is guessed here.
begin;

update public.dose_product_map m set strength_mg_per_unit = v.s
  from (values (69823,500),(69827,250),(69855,250),(69867,1000),(69868,500),(69870,250),(69892,1000),(69896,1000)) as v(id, s)
 where m.product_id = v.id;

commit;

select m.product_id, m.rule_key, m.form_class, m.strength_mg_per_unit, m.rule_applies
  from public.dose_product_map m
 where m.product_id in (69823,69827,69855,69867,69868,69870,69892,69896) order by m.product_id;
