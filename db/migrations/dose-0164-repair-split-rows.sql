-- dose-0164: repair of dose-0163. The four metformin combination products ended up with the same
-- molecule in both ingredient rows; the second row must hold the other molecule, which is what the
-- stored composition line says. Positions and strengths come from that line.
update public.product_ingredients set ingredient_en='Sitagliptin', strength_value='50', strength_unit='mg'
 where product_id in (78908,79422,81381) and position=1;
update public.product_ingredients set ingredient_en='Metformin hydrochloride', strength_value='500', strength_unit='mg'
 where product_id in (78908,79422,81381) and position=2;
update public.product_ingredients set ingredient_en='Glibenclamide', strength_value='5', strength_unit='mg'
 where product_id=80523 and position=1;
update public.product_ingredients set ingredient_en='Metformin hydrochloride', strength_value='500', strength_unit='mg'
 where product_id=80523 and position=2;
update public.dose_product_map m set ingredient_count=i.n, is_combo=(i.n>1)
  from (select product_id, count(*)::int n from public.product_ingredients group by 1) i
 where i.product_id=m.product_id
   and m.product_id in (78908,79422,81381,80523,1871,54636,55970,56170,56612,57414,57415,57416,58420,83103);
select m.product_id, m.rule_key, m.rule_applies, m.ingredient_count, m.is_combo,
       (select string_agg(coalesce(p.ingredient_en,'')||' '||coalesce(p.strength_value,'')||coalesce(p.strength_unit,''),' + ' order by p.position) from public.product_ingredients p where p.product_id=m.product_id) rows_now
  from public.dose_product_map m where m.product_id in (78908,79422,81381,80523,1871,54636,55970,56170,56612,57414,57415,57416,58420,83103) order by m.product_id;
