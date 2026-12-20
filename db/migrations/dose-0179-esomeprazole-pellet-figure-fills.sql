-- dose-0179: main's fill rule at 14:36. Six rows whose strength derives from a pellet mass and an assay,
-- with the arithmetic written into the note. In four of them the mass comes from the catalogue strength
-- column and the assay from the ingredient row, so the note says which figure came from where.
-- Held, not touched: 56109, 60032, 61719, 79995, 80180.
update public.dose_product_map set strength_mg_per_unit=40, rule_applies=true,
  form_note='Strength filled 2026-12-08 (dose-0179): the ingredient row states esomeprazole magnesium trihydrate 40 mg, which is the 40 mg pack; the map carried 45, a rounded catalogue figure with no trihydrate mass behind it. Filled to 40 and switched on.'
 where product_id in (4994,59188);
update public.dose_product_map set strength_mg_per_unit=40, rule_applies=true,
  form_note='Strength filled 2026-12-08 (dose-0179): the ingredient row states esomeprazole magnesium trihydrate 22.5% pellets and the catalogue mass is 177.77 mg, so 177.77 x 0.225 = 40.0 mg esomeprazole. The mass comes from the map strength column, the assay from the row.'
 where product_id=59751;
update public.dose_product_map set strength_mg_per_unit=20, rule_applies=true,
  form_note='Strength filled 2026-12-08 (dose-0179): the ingredient row states esomeprazole 8.5% pellets and the catalogue mass is 235.3 mg, so 235.3 x 0.085 = 20.0 mg esomeprazole. The mass comes from the map strength column, the assay from the row.'
 where product_id=6195;
update public.dose_product_map set strength_mg_per_unit=40, rule_applies=true,
  form_note='Strength filled 2026-12-08 (dose-0179): the ingredient row states esomeprazole 8.5% pellets and the catalogue mass is 470.6 mg, so 470.6 x 0.085 = 40.0 mg esomeprazole. The mass comes from the map strength column, the assay from the row.'
 where product_id=6194;
update public.dose_product_map set strength_mg_per_unit=20, rule_applies=true,
  form_note='Strength filled 2026-12-08 (dose-0179): the ingredient row states esomeprazole 88.86 mg and the pellet assay is 22.5%, so 88.86 x 0.225 = 20.0 mg esomeprazole. The assay is not on this row; it is the same 22.5% pellet figure as rows 59751 and 61719.'
 where product_id=79546;
select product_id, strength_mg_per_unit, rule_applies from public.dose_product_map where product_id in (4994,59188,59751,6195,6194,79546) order by 2,1;
