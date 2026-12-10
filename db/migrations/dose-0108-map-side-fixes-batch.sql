-- dose-0108: map-side fixes from the products' own composition rows (the 216-product strength bucket).
--
-- Owner instruction relayed 2026-12-08 12:28:51 EET: "Do the 63 map-side fixes in one batch with a
-- migration and a before/after count ... the 43 strength and form defects corrected from the
-- products' own composition rows, and the 20 salt-weight defects."
--
-- On inspection the 63 do not all carry the same confidence, so this migration carries only the
-- part where the composition row states the value plainly. Held back, with reasons in the report:
--   * 40 rows where the map carries a salt mass and the row carries something else - the row
--     sometimes states the salt mass and sometimes the base, so a blanket salt factor would be
--     wrong in one direction or the other. Needs the leaflet per product.
--   * 8 rows marked solid whose composition is "10 mg / 1 ml". The form is wrong (they are
--     liquids) but 10 mg/ml is not a paracetamol concentration that can be assumed, so neither
--     the form nor the concentration is changed until the leaflet is read.
--
-- Part A: 21 rows with no strength in the map where the composition states a plain mg value.
-- Part B: 6 rows marked solid whose composition is a liquid at a standard concentration;
--         form_class becomes liquid and concentration_mg_per_ml is the base strength per ml.

begin;

-- Part A
update public.dose_product_map m set strength_mg_per_unit = v.mg
from (values
  (2051::bigint, 500.0::numeric), (56417, 2.5), (56595, 10.0), (56695, 20.0), (56733, 25.0),
  (57374, 10.0), (57375, 25.0), (57568, 10.0), (57586, 20.0), (57617, 1000.0), (57690, 15.0),
  (57691, 2.5), (57727, 20.0), (59073, 200.0), (60568, 125.0), (61391, 400.0), (61392, 600.0),
  (78421, 500.0), (80425, 500.0), (80426, 500.0), (81499, 400.0)
) as v(pid, mg)
where m.product_id = v.pid
  and m.rule_applies
  and m.strength_mg_per_unit is null;

-- Part B
update public.dose_product_map m set form_class = 'liquid', concentration_mg_per_ml = v.conc
from (values
  (78392::bigint, 30.0::numeric),   -- paracetamol 150 mg / 5 ml
  (80004, 24.0),                    -- paracetamol 24 mg / 1 ml
  (81266, 25.0),                    -- paracetamol 125 mg / 5 ml
  (79499, 40.0), (79548, 40.0), (79552, 40.0)  -- ibuprofen 200 mg / 5 ml
) as v(pid, conc)
where m.product_id = v.pid
  and m.rule_applies
  and m.form_class = 'solid';

commit;
