-- dose-0130: correction to dose-0129 and the switch-on it allows.
--
-- dose-0129 left 82624 off on the belief that no omeprazole rule carries unit_strength 40. That was
-- wrong: rule 302 carries 20 and rule 303 carries 40 (gastric ulcer, 20 mg once daily with 40 mg for
-- poorly responsive ulcers). So the 40 mg Stomigas capsule does have a matching approved rule, its own
-- leaflet states the composition, and the rows are written. Switched on with the note corrected.

update public.dose_product_map
   set rule_applies = true,
       form_note = 'Omeprazole 40 mg with sodium bicarbonate 1100 mg per capsule (STOMIGAS). Ingredient rows written 2026-12-08 from the catalogue leaflet composition line. Rule 303 applies (omeprazole 40 mg once daily for poorly responsive gastric ulcer).'
 where product_id = 82624;

select product_id, rule_applies, ingredient_count, is_combo, left(form_note, 80) from public.dose_product_map where product_id = 82624;
