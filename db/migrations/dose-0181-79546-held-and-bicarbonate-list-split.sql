-- dose-0181: main's correction at 14:37. The fill rule allows the mass from the strength column and the
-- assay from the ingredient row, but forbids a figure taken from a sibling product. 79546's own row has
-- no assay, so the 22.5% it was filled with came from another product's pellet figure. It comes off and
-- its strength goes back to null, because a base derived from a sibling assay is not derivable at all.
update public.dose_product_map set strength_mg_per_unit = null, rule_applies = false,
  form_note = 'Held 2026-12-08 (dose-0181): the ingredient row states only esomeprazole 88.86 mg and no assay, so no base is derivable from this product''s own record. It was briefly filled to 20 mg on 2026-12-08 by taking the 22.5% pellet figure from other products'' rows; that is a sibling figure and the fill was reverted. Do not re-add a strength here without an assay on this row.'
 where product_id = 79546;
-- 58196, 57123 and 55550 are not bicarbonate packs, so they leave that list and are held individually.
update public.dose_product_map set form_note = 'Held 2026-12-08 (dose-0181): held as an individual strength question, not part of the esomeprazole with bicarbonate group. Its row states only esomeprazole 2.5 mg.'
 where product_id = 58196;
update public.dose_product_map set form_note = 'Held 2026-12-08 (dose-0181): held as an individual strength question, not part of the esomeprazole with bicarbonate group. Its row states only esomeprazole 15%, a percentage with no mass.'
 where product_id = 57123;
update public.dose_product_map set form_note = 'Held 2026-12-08 (dose-0181): held as an individual strength question, not part of the esomeprazole with bicarbonate group. Its row states only esomeprazole 88.86 mg; 88.86 x 22.5% would give 20 mg but that assay belongs to other products'' rows, not this one, so it stays dark.'
 where product_id = 55550;
select product_id, rule_applies, strength_mg_per_unit, left(form_note,60) from public.dose_product_map where product_id in (79546,58196,57123,55550) order by 1;
