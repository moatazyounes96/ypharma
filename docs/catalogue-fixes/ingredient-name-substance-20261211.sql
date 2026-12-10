-- Eight drug rows whose ingredient text was a brand name or embedded a dose, 2026-12-11 (applied).
--
-- These were the rows the spelling passes deliberately left alone. Approved by main
-- 2026-12-11 01:54: substance name only, salt spelled out, no dose, no brand name.
-- Applied with the same guard (old value checked inside the transaction): 8 rows,
-- 0 read-back mismatches, products 83,404 rows before and after.
--
--   seq                      before                                                          after
--   56047-56052 (6 rows)     Oxycodon-HCL HEXAL + Prolonged-release                           Oxycodone hydrochloride
--   67722                    Vit B1(thiamin Hcl)100mg&vit B6(pyridoxin hydrochloride) 50mg
--                            &vit B12(cyanococobalamin)1000mcg                               Thiamin hydrochloride + Pyridoxine hydrochloride + Cyanocobalamin
--   80370                    Doxylamine Succinate + Pyridoxine Hcl(vitamin B6)                Doxylamine succinate + Pyridoxine hydrochloride
--
-- "HEXAL" is the brand and "Prolonged-release" is the formulation, so neither is an
-- ingredient. The removed doses (100 mg, 50 mg, 1000 mcg) were not carried anywhere,
-- so no number is invented in the name; the pre-change text is kept here and in the
-- 2026-12-11 01:24 snapshot.
update products p set active_ingredients_en = v.after
from (values
  (56047, 'Oxycodon-HCL HEXAL + Prolonged-release', 'Oxycodone hydrochloride'),
  (56048, 'Oxycodon-HCL HEXAL + Prolonged-release', 'Oxycodone hydrochloride'),
  (56049, 'Oxycodon-HCL HEXAL + Prolonged-release', 'Oxycodone hydrochloride'),
  (56050, 'Oxycodon-HCL HEXAL + Prolonged-release', 'Oxycodone hydrochloride'),
  (56051, 'Oxycodon-HCL HEXAL + Prolonged-release', 'Oxycodone hydrochloride'),
  (56052, 'Oxycodon-HCL HEXAL + Prolonged-release', 'Oxycodone hydrochloride'),
  (67722, 'Vit B1(thiamin Hcl)100mg&vit B6(pyridoxin hydrochloride) 50mg&vit B12(cyanococobalamin)1000mcg', 'Thiamin hydrochloride + Pyridoxine hydrochloride + Cyanocobalamin'),
  (80370, 'Doxylamine Succinate + Pyridoxine Hcl(vitamin B6)', 'Doxylamine succinate + Pyridoxine hydrochloride')
) as v(seq, before, after)
where p.seq = v.seq and p.active_ingredients_en = v.before;
