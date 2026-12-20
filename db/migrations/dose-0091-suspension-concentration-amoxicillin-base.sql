-- dose-0091: four amoxicillin/clavulanate suspensions carried a concentration in salt weight, which the
-- app divides a base-mg dose by, so the printed volume came out about 13% low.
--
-- The app turns a dose into millilitres as mg / concentration_mg_per_ml
-- (ui/screens2/DoseScreen.kt:590, and screens/Misc.kt:21). concentration_mg_per_ml had been set from the
-- ingredient row's strength, and where that row records amoxicillin trihydrate the value is the salt
-- weight: 688.73 / 5 = 137.74 instead of the 120 mg/mL of amoxicillin the leaflet states. Dividing a
-- dose expressed in amoxicillin by a concentration expressed in trihydrate prints about 13% less volume
-- than the right one.
--
-- Each new value is the amoxicillin content the product's own leaflet states, divided by the 5 mL the
-- leaflet states it in. No figure comes from arithmetic on the old value.
--
--   product  trade name        old       new     leaflet statement
--   60909    Mediclave 642.9   137.74    120.0   "Each 5 mL contains 688.73 mg amoxicillin trihydrate
--                                                equivalent to 600 mg amoxicillin" (EDA 37649, s.3)
--   5594     Mediclave 400/57  91.82     80.0    "every 5ml ... amoxicillin trihydrate 459.1 mg
--                                                equivalent to 400mg amoxicillin" (EDA 28405, s.2)
--   4659     Gardinova 457     91.832    80.0    "Each (5ml) contains ... Amoxicillin Trihydrate 459.16
--                                                (eq. to Amoxicillin 400 mg)" (EDA 26747, s.2)
--   81359    Gardinova 457     91.832    80.0    same leaflet (EDA 26747, s.2)
--
-- Ingredient rows are unchanged: they stay as the leaflets write them, salt weight and all. Only the
-- concentration the app divides by moves to the base.
--
-- Not changed, and it needs its own leaflet before it can be: 3188 Curam, concentration 144.636
-- (723.18 mg trihydrate per 5 mL). No Curam leaflet exists in the Drive leaflet set, and the base figure
-- must come from the leaflet rather than from dividing by the salt factor.

update public.dose_product_map set concentration_mg_per_ml = 120.0 where product_id = 60909;  -- was 137.74
update public.dose_product_map set concentration_mg_per_ml = 80.0  where product_id = 5594;   -- was 91.82
update public.dose_product_map set concentration_mg_per_ml = 80.0  where product_id = 4659;   -- was 91.832
update public.dose_product_map set concentration_mg_per_ml = 80.0  where product_id = 81359;  -- was 91.832
