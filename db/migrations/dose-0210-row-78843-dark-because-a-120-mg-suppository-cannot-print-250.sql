-- dose-0210: row 78843, a 120 mg paracetamol suppository, goes dark on main's instruction of 2026-12-08 15:12.
--
-- The app's unit gate runs only when form_class is solid, so this row bound the new 250 mg rectal rules
-- 421 and 422 as soon as they existed and would print a 250 mg card for a pack that cannot deliver it.
-- Two 120 mg suppositories is 240 mg, which is arithmetic the card does not state and the app did not do.
--
-- The row's own catalogue dosage text does give a 120 mg regimen - children 1 to 5 years, 10 to 18 kg,
-- 1 to 2 suppositories, every 4 to 6 hours, up to 4 doses and a maximum of 1 g in 24 hours - so a
-- 120 mg rule is the real fix. That is a separate decision for main and this row stays dark until it.
begin;

update public.dose_product_map set rule_applies=false,
  form_note='Switched off 2026-12-08 (dose-0210) on main''s instruction, not to close a gap but because the number was wrong: the app compares pack strength to the rule only for solid forms, so this 120 mg suppository bound the 250 mg rectal rules 421 and 422 and would print a 250 mg card. Its own catalogue dosage text gives a 120 mg regimen (children 1 to 5 years, 10 to 18 kg, 1 to 2 suppositories every 4 to 6 hours, maximum 1 g in 24 hours), so the fix is a 120 mg rule and this row returns when that is written.'
 where product_id=78843;

commit;

select product_id, rule_applies, left(form_note, 80) from public.dose_product_map where product_id=78843;
