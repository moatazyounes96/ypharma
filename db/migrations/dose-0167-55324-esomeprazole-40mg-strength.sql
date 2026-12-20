-- dose-0167: main's 14:30 decision, item 5. Product 55324 stays in the catalogue with its strength
-- filled to 40 mg: its own row states only the salt, esomeprazole magnesium trihydrate 44.56 mg, and
-- the documented equivalence for that exact salt comes from product 55018's own leaflet EDA-29433,
-- which states 44.5 mg esomeprazole magnesium trihydrate equivalent to esomeprazole 40 mg.
-- That is the same conversion already applied to 55018, not a new number.
update public.dose_product_map set
  strength_mg_per_unit = 40,
  form_note = 'Duplicate same-molecule ingredient rows merged 2026-12-08: the salt or brand duplicate was dropped and the base row kept, so the count now matches the molecule. Strength filled 2026-12-08: the ingredient row states the salt esomeprazole magnesium trihydrate 44.56 mg and no base figure; the base 40 mg is derived from the documented equivalence in its sister pack 55018 leaflet EDA-29433 (AIG Esomeprazole 40 mg: 44.5 mg esomeprazole magnesium trihydrate equivalent to esomeprazole 40 mg), the same conversion already applied to 55018. Still switched off: rule 241 (20 mg, null unit strength) outranks rule 242 (40 mg, null unit strength) on the lowest-id tie-break, so it would print 20 mg until the two esomeprazole rules carry unit strengths.'
 where product_id = 55324;
select product_id, rule_applies, strength_mg_per_unit, left(form_note,90) note from public.dose_product_map where product_id in (55018,55324);
