-- dose-0051: amoxicillin-clavulanate's oral products were a mapping gap, not a missing rule. 108 products on, no rule
-- written.
--
-- The ingredient already has three approved combination rules: 193 for the 7:1 formulations at 25 to 45 mg/kg a day of
-- the amoxicillin component every 12 hours, 194 for the 4:1 formulations at 20 to 40 mg/kg a day every 8 hours, and 195
-- for infants under 12 weeks at 30 mg/kg a day. The map row already carried each product's strength ratio. What was
-- missing was the flag: with rule_applies false and ingredient_count above 1, the app reports the product as a
-- multi-ingredient product and never reads the rules. Setting the flag is the whole fix.
--
-- Left refused, deliberately:
--   The ten injections (52, 68889, 68892, 68921, 79744, 79745, 81774, 81775, 81776, 81777) because rules 193 to 195 are
--   written for the oral form only, so an intravenous dose needs its own rule and its own two documents.
--   The five oral rows with a form note already recorded (58501, 61915, 61916, 78733, 79600), which stay in the form
--   conflict list rather than being switched on.
--
-- Caveat recorded here rather than hidden: rules 193, 194 and 195 rest on a single DailyMed label. They were approved
-- earlier on his instruction, and they are untouched by this migration. They are on the single-document worklist for an
-- Egyptian second document.

update public.dose_product_map set rule_applies = true
where rule_key = 'amoxicillin_clavulanate' and form_class in ('solid', 'liquid')
  and rule_applies = false and form_note is null;

-- Verification: products calculating rises by 108.
