-- dose-0332: the only two rows the corrected gate admits from a fresh re-derivation of the unmapped set.
--
-- Re-derived 2026-12-09 16:45 EET against the current ingredient data (16,034 drug products with role='active' rows and
-- no profile). 161 of them resolve to an ingredient key that carries an approved rule. 7 pass the form gate and have a
-- strength a rule names; 5 of those 7 are refused because the product's own strength is missing from, or contradicts,
-- its ingredient rows, and are held for catalogue repair rather than written. These two are clean:
--
--   Dawatovast 20 mg chewable tablet - atorvastatin (as calcium trihydrate) 20 mg in both the product record and the
--   ingredient row; rule 232 names 10 to 80 mg once daily starting at 10 or 20 mg.
--   Arcoxia 120 mg film-coated tablet - etoricoxib 120 mg in both; rule 328 is the 120 mg once-daily rule, 8 days max.
--
-- The other 154 refusals: 76 have no dosage form recorded, 31 resolve to a key whose approved rule does not name their
-- strength, 24 have no approved rule for their form class, 23 contradict their own ingredient rows.
--
-- Idempotent: on conflict (product_id) do nothing.
begin;
insert into clinical.product_dose_profile (product_id, ingredient_id, rule_key, ingredient_count, is_combo, rule_applies,
  route_class, form_class, strength_ratio, strength_mg_per_unit, concentration_mg_per_ml, per_amount_text, form_note, dose_withheld)
values
 ('606a290c-9d0d-474f-a21a-8ab2e0400b05','b0accea3-85d0-4087-9b75-982c59a64ecb','atorvastatin',1,false,true,
  'oral','solid',null,20.0,null,'chewable tablet',null,false),
 ('0a96d554-2d33-4384-83eb-5eac9c95149c','e9e65d0c-ec10-4fad-96e4-9da3523ecf49','etoricoxib',1,false,true,
  'oral','solid',null,120.0,null,'film-coated tablet',null,false)
on conflict (product_id) do nothing;
select product_id, rule_key, strength_mg_per_unit from clinical.product_dose_profile
where product_id in ('606a290c-9d0d-474f-a21a-8ab2e0400b05','0a96d554-2d33-4384-83eb-5eac9c95149c');
commit;
