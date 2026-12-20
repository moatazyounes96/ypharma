-- dose-0154: 55018 (AIG Esomeprazole 40 mg capsules). The stored composition line was truncated at
-- source, which is why this row was held. Its own leaflet, EDA-29433 (AIG Esomeprazole 40 mg hard
-- gelatin capsules), states in the generic name line: "Esomeprazole magnesium trihydrate 44.5 mg
-- eq to esomeprazole 40 mg", and repeats it in the composition section. So the 44.5 mg row is the
-- salt and 40 mg is the base. One molecule: keep the base row, relabelled from the brand token to
-- the molecule, and drop the salt row.
update public.product_ingredients set ingredient_en = 'Esomeprazole', ingredient_ar = 'إيزوميبرازول',
  strength_value = '40', strength_unit = 'mg', origin = 'leaflet composition line (EDA 29433)'
 where product_id = 55018 and position = 1;
delete from public.product_ingredients where product_id = 55018 and position = 2;
update public.dose_product_map set ingredient_count = 1, is_combo = false,
  form_note = coalesce(nullif(form_note,'') || ' | ', '') || 'Composition settled 2026-12-08 from its own leaflet EDA-29433: esomeprazole magnesium trihydrate 44.5 mg eq to esomeprazole 40 mg, so the salt row was merged into the 40 mg base row.'
 where product_id = 55018;
select m.product_id, m.rule_key, m.rule_applies, m.ingredient_count, m.is_combo,
       (select string_agg(ingredient_en||' '||coalesce(strength_value,'')||coalesce(strength_unit,''), ' + ' order by position) from public.product_ingredients p where p.product_id=m.product_id) as rows_now
  from public.dose_product_map m where m.product_id = 55018;
