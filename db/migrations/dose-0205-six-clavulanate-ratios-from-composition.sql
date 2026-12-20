-- dose-0205: six amoxicillin with clavulanate rows get the strength ratio their own composition states.
--
-- These rows carried a null strength_ratio, and the app's ratio gate is `rule ratio is null or row
-- ratio is null or they are equal`, so a silent row matches every clavulanate rule at once: at 16 kg
-- it was four cards, 320 to 640 mg from the 7:1 rule, 400 to 720 from the 4:1 rule, a flat 480 from
-- the ratio-less rule, and a flat 1440 from the 14:1 rule.
--
-- The ratio here comes from each row's own composition line and from nothing else. Rows whose
-- composition states no strength are left exactly as they are and named in the report.
begin;

-- 600 mg amoxicillin with 42.9 mg clavulanic acid per 5 mL is 14:1.
update public.dose_product_map set strength_ratio = '14:1',
  form_note = coalesce(nullif(form_note,'') || ' ', '') || 'Ratio set 2026-12-08 (dose-0205) from this row''s own composition, 600 mg amoxicillin with 42.9 mg clavulanic acid per 5 mL, which is 14:1.'
 where product_id in (4923, 55395, 81143) and strength_ratio is null;

-- 200 mg with 28.5 mg per 5 mL, and 400 mg with 57 mg per 5 mL, are 7:1.
update public.dose_product_map set strength_ratio = '7:1',
  form_note = coalesce(nullif(form_note,'') || ' ', '') || 'Ratio set 2026-12-08 (dose-0205) from this row''s own composition, which is 7:1.'
 where product_id in (4961, 79184, 79186) and strength_ratio is null;

commit;

select product_id, form_class, strength_ratio, concentration_mg_per_ml, rule_applies
  from public.dose_product_map where product_id in (4923,4961,55395,79184,79186,81143) order by 1;
