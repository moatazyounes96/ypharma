-- dose-0172: main's item 4. The solid rows that state the salt figure instead of a base now get their
-- base on the documented equivalence already used for 55018 and 55324 (EDA-29433: 44.5 mg esomeprazole
-- magnesium trihydrate = esomeprazole 40 mg, so 22.2 mg trihydrate = 20 mg). 22.x -> 20 mg, 44.x -> 40 mg.
-- The 45, 177.7, 235.3 and 470.6 rows are deliberately not in this list and stay dark.
update public.dose_product_map set
  strength_mg_per_unit = case when strength_mg_per_unit between 22 and 23 then 20 else 40 end,
  rule_applies = true,
  form_note = case when strength_mg_per_unit between 22 and 23
    then 'Strength filled 2026-12-08 (dose-0172): the ingredient row states only the salt, esomeprazole magnesium trihydrate ' || strength_mg_per_unit || ' mg. The 20 mg base follows the documented equivalence in EDA-29433 (44.5 mg trihydrate equivalent to esomeprazole 40 mg), the same salt ratio already applied to 55018 and 55324.'
    else 'Strength filled 2026-12-08 (dose-0172): the ingredient row states only the salt, esomeprazole magnesium trihydrate ' || strength_mg_per_unit || ' mg. The 40 mg base follows the documented equivalence in EDA-29433 (44.5 mg trihydrate equivalent to esomeprazole 40 mg), the same conversion already applied to 55018 and 55324.' end
 where product_id in (4646,59049,59779,59825,2208,4324,4647,59778,57928,2209,4266,4322,4990,58807)
   and form_class = 'solid';
select product_id, strength_mg_per_unit, rule_applies from public.dose_product_map where product_id in (4646,59049,59779,59825,2208,4324,4647,59778,57928,2209,4266,4322,4990,58807) order by 2,1;
