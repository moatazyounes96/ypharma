-- dose-0203: the eight paracetamol 10 mg/mL infusions get form, concentration and an honest note.
--
-- Main's ruling, 2026-12-08 15:04 EET: the five-card screen was not a resolver defect. The age test
-- in DoseRule.matches is skipped when no age is supplied, so every age band survives and every band
-- renders. Age-banded products behave that way across the app and the screen fix is a card that asks
-- for the age, not a reason to leave a true fact unwritten.
--
-- The rows carried form_class solid with no concentration and a form_note saying "This form is a
-- tablet or capsule and has no concentration per mL, so none is stored", which is false for an
-- infusion: the catalogue composition line on each row reads "Paracetamol 10mg/1 ml", that is
-- 10 mg/mL, the 1 g in 100 mL bag. All three fields move together; a form without the concentration
-- would only move which field is wrong.
begin;

update public.dose_product_map
   set form_class = 'injection',
       concentration_mg_per_ml = 10,
       form_note = 'Form corrected 2026-12-08 (dose-0203) from solid to injection and concentration set to 10 mg/mL, both from this product''s own catalogue composition line "Paracetamol 10mg/1 ml" (1 g in 100 mL). The earlier note calling it a tablet or capsule was wrong. Binds the paracetamol injection rules 347, 348, 349, 350 and 398, which are weight bands; with no age supplied the app renders every band it matches.'
 where product_id in (79315, 79316, 79858, 82628, 82629, 83447, 83448, 83450)
   and form_class = 'solid';

commit;

select product_id, route_class, form_class, concentration_mg_per_ml, rule_applies
  from public.dose_product_map where product_id in (79315,79316,79858,82628,82629,83447,83448,83450) order by 1;
