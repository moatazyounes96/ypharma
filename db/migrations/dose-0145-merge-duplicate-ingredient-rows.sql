-- dose-0145: merge the duplicate same-molecule ingredient rows on eleven products, keeping the base
-- row and dropping the salt or brand duplicate. Main's word, 2026-12-08 14:16 EET, with these keep
-- rows confirmed row by row.
--
--   product  drop                                        keep
--   1072     Ciprofloxacin hydrochloride 582.2 mg        Ciprofloxacin base 500 mg
--   78881    Ciprofloxacin hydrochloride 582.2 mg        Ciprofloxacin base 500 mg
--   81455    Ciprofloxacin lactate 2.54 mg/ml            Ciprofloxacin 2 mg/ml
--   5684     Ciprofloxacin lactate 2.54 mg/ml            Ciprofloxacin 2 mg/ml
--   5835     Ciprofloxacin lactate 2.54 mg/ml            Ciprofloxacin 200 mg/ml
--   4332     Esomeprazole magnesium trihydrate 22.3 mg   Esomeprazole 20 mg
--   4333     Esomeprazole magnesium trihydrate 44.6 mg   Esomeprazole 40 mg
--   55324    Esomeprazole trihydrat magnesium 44.56 mg   Esomeprazole magnesium trihydrate 44.56 mg
--   56098    Levofloxacin hemihydrate 512,4 mg/100 ml    Levofloxacin 500 mg/100 ml
--            and the duplicate Levofloxacin 500 row
--   2710     Ketoprofen sustained-release 285.5 mg       Ketoprofen 200 mg
--   81061    Prednisolone metasulphobenzoate 4 mg        Prednisolone base 20 mg
--
-- No rule, approval or map strength changes here: only duplicate ingredient rows, then the two
-- derived flags on those eleven products. The five ceftriaxone rows keep their lidocaine diluent row
-- by main's decision, and the five held products (83344, 83345, 5221, 3889, 57928) are untouched.

create temp table before_merge as
select m.product_id, m.ingredient_count, m.is_combo, i.n as real_rows
from public.dose_product_map m
join (select product_id, count(*)::int n from public.product_ingredients group by 1) i using (product_id)
where m.product_id in (1072, 78881, 81455, 5684, 5835, 4332, 4333, 55324, 56098, 2710, 81061);

delete from public.product_ingredients
 where (product_id in (1072, 78881) and ingredient_en = 'Ciprofloxacin hydrochloride')
    or (product_id in (81455, 5684, 5835) and ingredient_en = 'Ciprofloxacin lactate')
    or (product_id in (4332, 4333) and ingredient_en = 'Esomeprazole magnesium trihydrate')
    or (product_id = 55324 and ingredient_en = 'Esomeprazole trihydrat magnesium')
    or (product_id = 56098 and (ingredient_en = 'Levofloxacin hemihydrate'
                                or ingredient_en = 'Levofloxacin Arabcomed Levofloxacin'))
    or (product_id = 2710 and ingredient_en = 'Ketoprofen sustained-release ready-made')
    or (product_id = 81061 and ingredient_en = 'Prednisolone metasulphobenzoate sodium');

update public.dose_product_map m
   set ingredient_count = i.n,
       is_combo = (i.n > 1),
       form_note = coalesce(nullif(m.form_note,'') || ' | ', '') ||
         'Duplicate same-molecule ingredient rows merged 2026-12-08: the salt or brand duplicate was dropped and the base row kept, so the count now matches the molecule.'
  from (select product_id, count(*)::int n from public.product_ingredients group by 1) i
 where i.product_id = m.product_id
   and m.product_id in (1072, 78881, 81455, 5684, 5835, 4332, 4333, 55324, 56098, 2710, 81061);

select b.product_id, b.ingredient_count as count_before, m.ingredient_count as count_after,
       b.is_combo as combo_before, m.is_combo as combo_after, b.real_rows as rows_before,
       (select count(*) from public.product_ingredients p where p.product_id = m.product_id) as rows_after
from before_merge b join public.dose_product_map m using (product_id) order by b.product_id;
