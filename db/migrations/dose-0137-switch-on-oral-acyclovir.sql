-- dose-0137: switch the oral acyclovir products on now that rules 391-394 exist.
--
-- Every one of these 13 rows already carries its own product_ingredients row (Aciclovir 200/400/800
-- per tablet, 200/400 per 5 mL) and its own catalogue text, which states the same dose the rule
-- carries. Spot-checked text, one example each:
--   1754  "Treatment of herpes simplex infections: 200 mg Aciclovir five times a day ..."
--   2555  Zovirax tablets, disperse in water, hydrate on high doses
--   3522  "Treating varicella and herpes zoster infections: take 800 mg Acivirax five times a day"
--   79001 "Chickenpox and shingles: Cycloviral 800 mg is to be taken five times a day"
--   6462  "Borgavirax 200 mg is to be taken five times a day at about four-hour gaps"
--   5940  "For treatment of herpes simplex infections, 200 mg aciclovir suspension ..."
--
-- Held off, not switched:
--   59957, 59956, 59955  borrowed catalogue text (another product's leaflet), adoption rule applies.
--   80951  classified liquid at 80 mg/mL but its text is the Cycloviral 800 mg tablet text and its
--          ingredient row says "800 mg per 5 ml", which is 160 mg/mL. Form/concentration conflict,
--          goes to the review list instead of a guess.
--   1458, 59792  liquid with no concentration - nothing to divide by.
--   82955 solid 50 mg, 78414/74066/80350/80418 solids with no strength - no rule matches.
--   injections and topicals are out of scope; ophthalmics and otics are refused forms.
--
-- Additive only: no product that computes today changes. Regression guard run after the write.

update public.dose_product_map
   set rule_applies = true,
       rule_key = 'acyclovir'
 where product_id in (1754, 56381, 4519, 2555, 3522, 4157, 4521, 79001, 57610,
                      5940, 60585, 58051, 6462);

update public.dose_product_map
   set form_note = coalesce(form_note || ' | ', '') ||
     'Held: classified liquid at 80 mg/mL but the catalogue text is the Cycloviral 800 mg tablet text and the ingredient row says 800 mg per 5 ml (160 mg/mL). Concentration and form need to be settled before a liquid rule can divide by it.'
 where product_id = 80951;

select count(*) filter (where rule_applies) as on_rows from public.dose_product_map where rule_key = 'acyclovir';
