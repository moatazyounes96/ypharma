-- dose-0190: row 81629 is a 100 mg ketoprofen product whose map strength was 50, so the moment rule 408
-- existed it bound the 50 mg four-times-a-day rule and would have printed 50 mg per dose for a 100 mg
-- product. Corrected to the product's own ingredient row. It goes back to printing nothing, which is
-- where it was before dose-0189, so nothing that computed correctly stops computing.
update public.dose_product_map set strength_mg_per_unit=100,
  form_note='Map strength corrected 2026-12-08 (dose-0190) from 50 to 100 to match this product''s own ingredient row (ketoprofen 100 mg). It was binding the new 50 mg rule 408 by that wrong strength. No 100 mg ketoprofen rule exists yet, so this row prints nothing.'
 where product_id = 81629;
select product_id, strength_mg_per_unit, rule_applies from public.dose_product_map where product_id=81629;
