-- dose-0176: main's item 4 on the three oseltamivir liquids. They are not the same.
-- 56665 Flutabirole: its own row states 78.8 mg oseltamivir phosphate equivalent to 60 mg of base per 5 mL,
--   which is 12 mg/mL. That stands on the row's own text.
-- 73609 Tamiflu: the row's strength column says 12 mg/mL, but the leaflet states 6 mg/mL:
--   "After reconstitution with 55 ml drinking water, the suspension reaches a final volume of
--   approximately 65 ml and contains 6 mg/ml oseltamivir." Corrected to 6 and quoted.
-- 73610 Taminil-N: a different brand with no leaflet in the folder, so it goes dark until its own leaflet
--   states the concentration.
update public.dose_product_map set concentration_mg_per_ml = 12,
  form_note = 'Concentration 12 mg/mL set 2026-12-08 (dose-0176) from the row''s own composition: oseltamivir phosphate 78.8 mg equivalent to 60 mg of oseltamivir base per 5 mL, which is 12 mg/mL.'
 where product_id = 56665;
update public.dose_product_map set concentration_mg_per_ml = 6,
  form_note = 'Concentration corrected to 6 mg/mL on 2026-12-08 (dose-0176). The row said 12 mg/mL, which the leaflet contradicts: Egyptian Tamiflu leaflet EDA-22122 states "After reconstitution with 55 ml drinking water, the suspension reaches a final volume of approximately 65 ml and contains 6 mg/ml oseltamivir."'
 where product_id = 73609;
update public.dose_product_map set rule_applies = false,
  form_note = 'Switched off 2026-12-08 (dose-0176): Taminil-N is a different brand with no leaflet in the folder, so its concentration is unknown. Stays dark until its own leaflet states the concentration.'
 where product_id = 73610;
select product_id, rule_applies, strength_mg_per_unit, concentration_mg_per_ml, left(form_note,70) from public.dose_product_map where product_id in (56665,73609,73610) order by 1;
