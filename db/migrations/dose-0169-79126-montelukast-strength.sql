-- dose-0169: 79126's map strength reads 600 mg, a parse artifact; its own ingredient row states
-- montelukast 10.4 mg. Filling the strength from the row puts it back on rule 255/258 (10 mg, adult),
-- which is where it computed before the montelukast unit-strength fill darkened it.
update public.dose_product_map set strength_mg_per_unit = 10.4
 where product_id = 79126 and strength_mg_per_unit = 600;
select product_id, strength_mg_per_unit, rule_applies from public.dose_product_map where product_id = 79126;
