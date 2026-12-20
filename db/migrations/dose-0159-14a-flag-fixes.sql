-- dose-0159: the 17 rows where is_combo was true but the product has exactly one ingredient row
-- naming a single molecule. The flag was wrong, not the rows. Everything else 14a surfaced is held:
-- 16 rows with no ingredient row at all (nothing to judge), 24 rows whose single row packs two
-- molecules into one text (metformin + sitagliptin/glipizide, ipratropium + salbutamol - the rows
-- are wrong there), and the 20 etoricoxib rows awaiting main's read of their ingredient rows.
update public.dose_product_map set is_combo = false
 where product_id in (78556,83058,78993,78994,79532,81483,81716,83269,81935,79398,81364,55617,57459,80263,79800,80404,83084)
   and ingredient_count = 1;
select count(*) as remaining_14a from public.dose_product_map where (is_combo and ingredient_count = 1) or (not is_combo and ingredient_count > 1);
