-- dose-0147: ingredient rows name molecules, not manufacturers. Main's word 2026-12-08 14:17 EET.
-- 58007 and 58008 kept the row "Rosuvastatin October Pharma 20 mg" / "10 mg" after the salt duplicate
-- was dropped in dose-0146; the manufacturer token is relabelled out. Nothing else changes.

update public.product_ingredients set ingredient_en = 'Rosuvastatin'
 where product_id in (58007, 58008) and ingredient_en = 'Rosuvastatin October Pharma';

select product_id, position, ingredient_en, strength_value, strength_unit, per_amount
  from public.product_ingredients where product_id in (58007, 58008) order by product_id, position;
