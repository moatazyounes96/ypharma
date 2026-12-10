-- dose-0149: four things main ordered at 14:18 EET.
-- 1. Off: 60189 and 60300 (paracetamol 1000 mg + ibuprofen sodium 384.36 mg) were printing the
--    paracetamol-only children's regimen (rule 347); 82624 (omeprazole 40 mg + bicarbonate 1100 mg)
--    was printing the omeprazole-only 20 mg regimen, and rule 365, the combination rule, is written
--    for 20 mg once daily so it does not fit a 40 mg pack.
-- 2. Parse junk merged: reconstitution text rows on twelve cefotaxime products and on 57484/83284.
-- 3. Brand duplicates merged: 57835 drops "Zithrovalcin", 57836 drops "Styloid", "Clavosigma",
--    "Teaspoonful will".
-- 4. Ingredient rows name molecules: 4332/4333 "Esomeprazole EVA Pharma" -> "Esomeprazole";
--    56098 "Levofloxacin Arabcomed" -> "Levofloxacin".
-- 4496 and 79963 stay on with their lidocaine row.

update public.dose_product_map set rule_applies = false,
  form_note = coalesce(nullif(form_note,'') || ' | ', '') ||
   'Switched off 2026-12-08: paracetamol 1000 mg + ibuprofen sodium 384.36 mg was printing the paracetamol-only children''s regimen (rule 347). Do not switch on without a paracetamol_ibuprofen combination rule.'
 where product_id in (60189, 60300);

update public.dose_product_map set rule_applies = false,
  form_note = coalesce(nullif(form_note,'') || ' | ', '') ||
   'Switched off 2026-12-08: omeprazole 40 mg + sodium bicarbonate 1100 mg was printing the omeprazole-only 20 mg regimen. Rule 365 is the combination rule but written for 20 mg once daily, so it does not fit a 40 mg pack. Needs a 40 mg omeprazole/bicarbonate rule.'
 where product_id = 82624;

delete from public.product_ingredients where
   (product_id in (1421, 78802, 80797) and ingredient_en in ('Reconstitution','Final concentration','Approximately','Likely cropped from'))
or (product_id in (55800, 55801, 56099, 56100, 80808, 80809) and ingredient_en = 'Approximately')
or (product_id in (57051, 59298) and ingredient_en = 'content Sodium')
or (product_id = 59630 and ingredient_en = 'Reconstitute')
or (product_id in (57484, 83284) and ingredient_en = 'After reconstitution')
or (product_id = 57835 and ingredient_en = 'Zithrovalcin')
or (product_id = 57836 and ingredient_en in ('Styloid','Clavosigma','Teaspoonful will'));

update public.product_ingredients set ingredient_en = 'Esomeprazole'
 where product_id in (4332, 4333) and ingredient_en = 'Esomeprazole EVA Pharma';
update public.product_ingredients set ingredient_en = 'Levofloxacin'
 where product_id = 56098 and ingredient_en = 'Levofloxacin Arabcomed';

update public.dose_product_map m
   set ingredient_count = i.n, is_combo = (i.n > 1)
  from (select product_id, count(*)::int n from public.product_ingredients group by 1) i
 where i.product_id = m.product_id
   and m.product_id in (1421,55800,55801,56099,56100,57051,59298,59630,78802,80797,80808,80809,57484,83284,57835,57836,4332,4333,56098);

select m.product_id, m.rule_key, m.rule_applies, m.ingredient_count, m.is_combo,
       (select string_agg(coalesce(ingredient_en,'')||' '||coalesce(strength_value,'')||coalesce(strength_unit,''), ' + ' order by position)
          from public.product_ingredients p where p.product_id = m.product_id) as rows_now
  from public.dose_product_map m
 where m.product_id in (1421,55800,55801,56099,56100,57051,59298,59630,78802,80797,80808,80809,57484,83284,57835,57836,4332,4333,56098,60189,60300,82624)
 order by m.product_id;
