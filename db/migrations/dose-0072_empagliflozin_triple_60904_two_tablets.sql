-- dose-0072: 60904 Lingalabs plus 5/2.5/1000 switched on under rule 374 as the leaflet directs, two tablets once daily.
-- 3,420 -> 3,421.
--
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله"), and main's ruling of 10:27 that
-- where the leaflet's own arithmetic lands inside the existing rule, the product is switched on and the rule is left alone.
--
-- The Lingalabs plus leaflet (row 60904) doses the 5 mg/2.5 mg/1000 mg pack as two tablets once daily: empagliflozin
-- 10 mg, linagliptin 5 mg and metformin 2000 mg a day, which is the top of rule 374 as written. The product's map row
-- carried the metformin 1000 mg figure as its strength and the single-ingredient 'metformin' key, so the only thing
-- wrong was the key and the strength per unit. Strength set to the 5 mg empagliflozin per tablet so the rule's daily
-- 10 to 25 mg resolves to two tablets for this pack. No rule column touched, no approval row rewritten.

update public.dose_product_map
   set rule_key = 'empagliflozin_linagliptin_metformin', is_combo = true, ingredient_count = 3, rule_applies = true,
       strength_mg_per_unit = 5, per_amount_text = 'tablet', route_class = 'oral',
       form_note = 'leaflet doses the 5 mg/2.5 mg/1000 mg pack as two tablets once daily, which is empagliflozin 10 mg, linagliptin 5 mg and metformin 2000 mg a day, the top of rule 374; no 5 mg band needed'
 where product_id = 60904 and rule_applies = false;
