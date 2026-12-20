-- dose-0034: the under-2-years paracetamol liquid rule, and the 29 single-ingredient syrups it unlocks.
--
-- Unicetamol (catalogue row 55939) and Paracetamol-Pharo Pharma (row 56428) both state the 15 mg/kg every 6 hours
-- scheme and the same worked example, 0.6 ml (60 mg) for an infant up to 4 kg. Rule 329 already covers 2 to 11 years
-- at 15 mg/kg every 4 hours; it is untouched. This rule covers 0 to 24 months at 15 mg/kg every 6 hours with the
-- 60 mg/kg a day ceiling both labels state.
--
-- The rule is inserted pending because the database refuses an approved rule without two source documents; it is
-- approved immediately after the two sources are written. Approval basis: his messages of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, "اكتب واعتمد مباشرة") and 08:41:38 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FGMEEyN0U3RDkwQkY2QkYxRDcA).

insert into public.dose_rule (ingredient_key, ingredient_label, route, population, age_min_months, age_max_months, per,
  mg_per_kg_low, mg_per_kg_high, interval_hours, max_doses_per_day, max_mg_per_kg_per_day, review_status, rule_scope,
  required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, form_filter, age_floor_assumed, dose_unit,
  indication_key, indication_en, indication_ar, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved)
values ('paracetamol', 'Paracetamol', 'oral', 'child', 0, 24, 'dose', 15, 15, 6, 4, 60, 'pending', 'single_ingredient',
  1, 'per_dose', 4, 4, 'oral_liquid', false, 'mg', 'pain_fever', 'Pain or fever', 'الألم أو الحمى',
  '15 mg/kg every 6 hours, up to 4 doses a day, no more than 60 mg/kg a day',
  '١٥ مجم/كجم كل ٦ ساعات، بحد أقصى ٤ جرعات يوميًا، ولا يزيد الإجمالي عن ٦٠ مجم/كجم يوميًا',
  'Weight-based liquid dosing for children under 2 years, taken from the Egyptian oral solution and oral drops labels. The calculator converts to mL using the product concentration.',
  'جرعة سائلة محسوبة على الوزن للأطفال تحت سنتين، من نشرات المحلول والقطرة المصرية. الحاسبة تحوّل إلى مل باستخدام تركيز المنتج.',
  'Egyptian leaflet - Unicetamol (catalogue row 55939)', 'Unicetamol', 'Dosage and administration',
  'Up to 4 kg (0 to 3 months): 0.6 ml (60 mg), equal to 15 drops.', '2026-12-08')
on conflict do nothing;

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select r.id, v.publisher, v.product_title, v.section, v.quote, v.dose_summary, true, 'not_approved'
from public.dose_rule r,
 (values
  ('Egyptian leaflet - Unicetamol (catalogue row 55939)', 'Unicetamol', 'Dosage and administration',
   'Up to 4 kg (0 to 3 months): 0.6 ml (60 mg), equal to 15 drops.', '15 mg/kg every 6 hours'),
  ('Egyptian leaflet - Paracetamol-Pharo Pharma (catalogue row 56428)', 'Paracetamol-Pharo Pharma', 'Dosage and administration',
   'In summary, for administration of 15 mg / kg every 6 hours, the pattern is as follows: Up to 4 kg (0 to 3 months): 0.6 ml (60 mg), equivalent to 15 drops.', '15 mg/kg every 6 hours')
 ) v(publisher, product_title, section, quote, dose_summary)
where r.ingredient_key = 'paracetamol' and r.age_min_months = 0 and r.age_max_months = 24 and r.interval_hours = 6
on conflict do nothing;

update public.dose_rule set review_status = 'approved'
where ingredient_key = 'paracetamol' and age_min_months = 0 and age_max_months = 24 and interval_hours = 6;

-- The 29 single-ingredient syrups that were refused only because no rule covered their age band. Each has a recorded
-- mg/mL and no other active ingredient, so the new rule applies. Combination syrups stay refused.
update public.dose_product_map set rule_applies = true
where rule_key = 'paracetamol' and form_class = 'liquid' and rule_applies = false
  and coalesce(ingredient_count, 1) = 1 and concentration_mg_per_ml is not null and form_note is null;

-- Verification: dose_approval_public reads paracetamol fully approved, and products calculating rises by 29.
