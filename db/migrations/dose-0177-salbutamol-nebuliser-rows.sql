-- dose-0177: main's item 2. 57415 and 57416 are not combinations: both are Asthmarelief salbutamol
-- nebuliser solution, single ingredient. The row holding the word "Nebuliser" becomes Salbutamol, the
-- duplicate salt row goes, is_combo becomes false and the count becomes 1.
-- 57415 is 5 mg per 2.5 mL (composition states 6.02 mg of salbutamol sulfate), 57416 is 2.5 mg per 2.5 mL.
update public.product_ingredients set ingredient_en='Salbutamol', strength_value=5, strength_unit='mg'
 where product_id=57415 and position=1;
delete from public.product_ingredients where product_id=57415 and position=2;
update public.product_ingredients set ingredient_en='Salbutamol', strength_value=2.5, strength_unit='mg'
 where product_id=57416 and position=1;
delete from public.product_ingredients where product_id=57416 and position=2;
update public.dose_product_map set is_combo=false, ingredient_count=1, strength_mg_per_unit=5
 where product_id=57415;
update public.dose_product_map set is_combo=false, ingredient_count=1, strength_mg_per_unit=2.5
 where product_id=57416;
select m.product_id, m.strength_mg_per_unit, m.is_combo, m.ingredient_count, m.rule_applies, i.position, i.ingredient_en, i.strength_value, i.strength_unit
 from public.dose_product_map m join public.product_ingredients i on i.product_id=m.product_id
 where m.product_id in (57415,57416) order by 1,6;
