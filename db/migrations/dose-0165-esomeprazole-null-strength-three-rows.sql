-- dose-0165: the three esomeprazole rows that stayed on with no stated strength, settled from their
-- own stored composition rows.
-- 56826 and 57104: the ingredient row states "Esomeprazole 20 mg", so the strength column is filled
--   from it and both stay on (they print 20 mg under rule 241, which is right for them).
-- 55324: the ingredient row states only the salt, "Esomeprazole magnesium trihydrate 44.56 mg", with
--   no base figure. That is a 40 mg pack by the salt factor, but the row does not state it, so it comes
--   off rather than print 20 mg, and joins the list of rows needing a leaflet read.
update public.dose_product_map set strength_mg_per_unit = 20,
  form_note = coalesce(nullif(form_note,'') || ' | ', '') || 'Strength filled 2026-12-08 from its own ingredient row ("Esomeprazole 20 mg").'
 where product_id in (56826, 57104);
update public.dose_product_map set rule_applies = false,
  form_note = coalesce(nullif(form_note,'') || ' | ', '') ||
   'Switched off 2026-12-08: its ingredient row states only the salt (esomeprazole magnesium trihydrate 44.56 mg) and no base figure, so the row has no stated strength and would print 20 mg for a 40 mg pack. Needs its leaflet read.'
 where product_id = 55324;
select product_id, rule_applies, strength_mg_per_unit, left(form_note,70) from public.dose_product_map where product_id in (55324,56826,57104);
