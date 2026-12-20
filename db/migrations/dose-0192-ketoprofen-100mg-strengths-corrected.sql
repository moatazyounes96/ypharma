-- dose-0192: main's decision 2026-12-08 14:46 EET - "correct all five map strengths to 100 and accept the
-- silence. A wrong dose is worse than no dose ... Note on each row that the strength is corrected from the
-- product's own record and that no Egyptian oral 100 mg ketoprofen leaflet exists, so it stays dark until
-- one does."
-- These five rows are 100 mg ketoprofen products whose map strength was a parse artifact (200, 25, 25, 150,
-- 200), so each was binding a rule written for a different strength and printing a dose that was not theirs.
-- Correcting them takes four from a wrong dose to no dose, which is the trade main ordered.
update public.dose_product_map set strength_mg_per_unit=100,
  form_note='Map strength corrected 2026-12-08 (dose-0192) from '||strength_mg_per_unit::text||' to 100 from this product''s own ingredient row (ketoprofen 100 mg). It stays dark: there is no Egyptian oral 100 mg ketoprofen leaflet in the folder, so no 100 mg rule exists. Do not bind it to a 50 mg or 75 mg rule by strength alone.'
 where product_id in (79643,79644,79650,81628,81633);
update public.dose_product_map set strength_mg_per_unit=100,
  form_note='Map strength corrected 2026-12-08 (dose-0192) from 12.5 to 100 from this product''s own ingredient row (ketoprofen 100 mg). It was already dark and stays dark: no Egyptian oral 100 mg ketoprofen leaflet exists.'
 where product_id = 81627;
select product_id, strength_mg_per_unit, rule_applies, left(form_note,60) from public.dose_product_map where product_id in (79643,79644,79650,81627,81628,81633) order by 1;
