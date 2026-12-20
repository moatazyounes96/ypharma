-- dose-0148: merge the salt/base duplicates on fourteen products, decided from the stored composition
-- lines main forwarded at 14:17 EET. Base kept, salt or formulation figure dropped.
--
--   1153  drop Azithromycin compacted dihydrate 524.1 mg      keep Azithromycin 500 mg
--   669   drop Amoxicillin compacted trihydrate 287 mg        keep Amoxicillin 250 mg
--   1441  drop Amoxicillin compacted trihydrate 574 mg        keep Amoxicillin 500 mg
--         and the "likely OCR-cropped" 574 mg row
--   1580  drop Amoxicillin compacted trihydrate 287 mg        keep Amoxicillin 250 mg
--   1581  drop Amoxicillin compacted trihydrate 574 mg        keep Amoxicillin 500 mg
--   60747 drop Azithromycin compacted dihydrate 524 mg        keep Azithromycin 500 mg
--   3566  drop Cephalexin compacted monohydrate 1.0518 g      keep Cephalexin base 1 g
--   57928 drop esomeprazole MUPs 8.5% (a formulation figure)  keep Esomeprazole magnesium trihydrate 44.42 mg
--   681   drop Diclofenac diethylamine 1.16 g                 keep Diclofenac sodium 1 g
--   3889  drop Diclofenac epolamine 65 mg                     keep Diclofenac sodium 50 mg
--   3943  drop Diclofenac epolamine 12.92 mg                  keep Diclofenac sodium 10 mg
--   5221  drop Levofloxacin hemihydrate 46 mg (OCR artifact)  keep Levotavin 500 mg, relabelled Levofloxacin
--   527   drop Azithromycin 40 mg/100 g and the "Composition 100 g" row, keep Azithromycin base 4.778 g/100 g
--   4997  drop Atorvastatin calcium trihydrate 21.7 mg        keep Atorvastatin base 20 mg + Ezetimibe 10 mg (a real two-active product)
--   56549 drop Dapagliflozin propanediol monohydrate 6.15 mg  keep Dapagliflozin 5 mg + Metformin hydrochloride 1000 mg (two actives)
--   1889  drop Salbutamol 100 mcg                             keep Salbutamol base 0.02 g + Beclomethasone dipropionate 50 mcg (two actives)
--
-- Held, no write: 55018, because its stored composition line is truncated at source and the build
-- agent completed it from the pack name - that completion is an inference, so the row waits for its
-- leaflet. 83344 and 83345, because no composition row exists at all.
--
-- Ingredient rows name molecules: 5221's kept row is relabelled from the brand "Levotavin" to
-- "Levofloxacin", the same correction main ordered for rosuvastatin.

delete from public.product_ingredients where
   (product_id = 1153  and ingredient_en = 'Azithromycin compacted dihydrate')
or (product_id in (669, 1580) and ingredient_en = 'Amoxicillin compacted trihydrate')
or (product_id in (1441, 1581) and ingredient_en = 'Amoxicillin compacted trihydrate')
or (product_id = 1441  and ingredient_en = 'likely OCR-cropped')
or (product_id = 60747 and ingredient_en = 'Azithromycin compacted dihydrate')
or (product_id = 3566  and ingredient_en = 'Cephalexin compacted monohydrate')
or (product_id = 57928 and ingredient_en = 'esomeprazole MUPs')
or (product_id = 681   and ingredient_en = 'Diclofenac diethylamine')
or (product_id in (3889, 3943) and ingredient_en = 'Diclofenac epolamine')
or (product_id = 5221  and ingredient_en = 'Levofloxacin hemihydrate')
or (product_id = 527   and ingredient_en in ('Azithromycin','Composition'))
or (product_id = 4997  and ingredient_en = 'Atorvastatin calcium trihydrate')
or (product_id = 56549 and ingredient_en = 'Dapagliflozin propanediol monohydrate')
or (product_id = 1889  and ingredient_en = 'Salbutamol');

update public.product_ingredients set ingredient_en = 'Levofloxacin'
 where product_id = 5221 and ingredient_en = 'Levotavin';

update public.dose_product_map m
   set ingredient_count = i.n,
       is_combo = (i.n > 1),
       form_note = coalesce(nullif(m.form_note,'') || ' | ', '') ||
         'Salt duplicate merged 2026-12-08 from the stored composition line: the salt or formulation row was dropped and the base row kept.'
  from (select product_id, count(*)::int n from public.product_ingredients group by 1) i
 where i.product_id = m.product_id
   and m.product_id in (1153,669,1441,1580,1581,60747,3566,57928,681,3889,3943,5221,527,4997,56549,1889);

select m.product_id, m.ingredient_count, m.is_combo, m.rule_applies,
       (select string_agg(coalesce(ingredient_en,'')||' '||coalesce(strength_value,'')||coalesce(strength_unit,''), ' + ' order by position)
          from public.product_ingredients p where p.product_id = m.product_id) as rows_now
  from public.dose_product_map m
 where m.product_id in (1153,669,1441,1580,1581,60747,3566,57928,681,3889,3943,5221,527,4997,56549,1889,55018,83344,83345)
 order by m.product_id;
