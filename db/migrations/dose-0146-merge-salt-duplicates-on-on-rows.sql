-- dose-0146: merge the salt duplicate on four switched-on products, base kept.
--
--   522    metronidazole benzoate 320 mg beside metronidazole 200 mg per 5 mL -> keep metronidazole
--   79376  same rows -> keep metronidazole
--   58007  Rosuvastatin October Pharma 20 mg beside Rosuvastatin calcium 20 mg -> keep the row that
--          states rosuvastatin 20 mg
--   58008  Rosuvastatin October Pharma 10 mg beside Rosuvastatin calcium 10 mg -> keep the 10 mg row
--
-- Held, not a salt duplicate: 57348 paracetamol has "Paracetamol microfine 500 mg per 5 mL" and
-- "Paracetamol 120 mg per 5 mL" - both are the base molecule at different strengths, so one of them
-- is wrong and the composition line has to say which. Reported, untouched.
--
-- After the merge 522 and 79376 still carry two rows, because they really are combinations:
-- metronidazole 200 mg plus diloxanide furoate 100 mg per 5 mL. Their flags are set to the truth
-- (count 2, is_combo true) and the effect on the count is reported to main rather than hidden.

delete from public.product_ingredients
 where product_id in (522, 79376) and ingredient_en = 'Metronidazole benzoate';
delete from public.product_ingredients
 where product_id in (58007, 58008) and ingredient_en = 'Rosuvastatin calcium';

update public.dose_product_map m
   set ingredient_count = i.n,
       is_combo = (i.n > 1),
       form_note = coalesce(nullif(m.form_note,'') || ' | ', '') ||
         'Salt duplicate merged 2026-12-08: the benzoate or calcium salt row was dropped and the base row kept.'
  from (select product_id, count(*)::int n from public.product_ingredients group by 1) i
 where i.product_id = m.product_id and m.product_id in (522, 79376, 58007, 58008);

select m.product_id, m.ingredient_count, m.is_combo, m.rule_applies,
       (select string_agg(coalesce(ingredient_en,'') || ' ' || coalesce(strength_value,'') || coalesce(strength_unit,''), ' + ' order by position)
          from public.product_ingredients p where p.product_id = m.product_id) as rows_now
  from public.dose_product_map m where m.product_id in (522, 79376, 58007, 58008, 57348) order by m.product_id;
