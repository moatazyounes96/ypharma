-- dose-0093: the salt-row concentration audit, settled for the products it could settle.
--
-- The app prints a volume as dose_mg / concentration_mg_per_ml. Where the ingredient row records a salt
-- weight and the concentration was set from that same salt weight, the printed volume comes out low by
-- the salt factor. Three products were sourced and fixed, two could not be sourced and stop printing a
-- volume instead.
--
-- Fixed, each from the base its own Egyptian leaflet states, divided by the 5 mL the leaflet states it in:
--   54694 Clavimox 228.5 mg/5 mL   45.91  -> 40.0   EDA 27395: "Amoxicillin trihydrate 229.55 mg
--                                                  equivalent to 200 mg amoxicillin anhydrous"
--   4533  Magnabiotic 400/60       91.822 -> 80.0   EDA 26944: "Amoxicillin trihydrate 459.11 mg
--                                                  Equivalent to amoxicillin base 400 mg"
--   4227  Unizithrocure 200 mg/5 mL 41.928 -> 40.0  EDA 27390: "azithromycin dihydrate 209.64 mg/5 ml
--                                                  containing the equivalent of 200 mg azithromycin
--                                                  base per 5 ml"
--   715   Flumox 250               28.694 -> 25.0   EDA 15042: "Amoxycillin trihydrate 143.47 mg
--                                                  Equivalent to amoxycillin 125 mg" per 5 mL
--
-- Nulled, so no mL line prints until a leaflet is found (both Curam, no Curam file in the Drive set, and
-- neither row matches an Egyptian Curam pack - 228.5, 312.5 and 642 mg per 5 mL - so the row may be a
-- pack-identity error rather than only a concentration one):
--   3093 Curam, was 50.5084 (amoxicillin trihydrate 252.542 + clavulanate potassium 37.346 per 5 mL)
--   3188 Curam, was 144.636 (amoxicillin trihydrate 723.18 + clavulanate potassium 57.24 per 5 mL)
--
-- Not changed, because the audit's first pass wrongly flagged them: 4048 Pedicort, 56413 Hostapred,
-- 79036 Hostapred and 80009 Pedicort already hold 1.0 mg/mL, which is the 5 mg prednisolone base per
-- 5 mL those solutions contain. Their mL line was right all along. The flag came from a tolerance in the
-- audit script that was too loose for values near 1; the script's verdict column is not evidence on its
-- own and the four were re-read row by row before this file was written.

update public.dose_product_map set concentration_mg_per_ml = 40.0  where product_id = 54694;
update public.dose_product_map set concentration_mg_per_ml = 80.0  where product_id = 4533;
update public.dose_product_map set concentration_mg_per_ml = 40.0  where product_id = 4227;
update public.dose_product_map set concentration_mg_per_ml = 25.0  where product_id = 715;
update public.dose_product_map set concentration_mg_per_ml = null  where product_id in (3093, 3188);
