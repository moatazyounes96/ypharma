-- dose-0094: three of the 86 "unclear" salt rows settled from their own leaflets' composition lines.
--
-- Method, and the corpus audit is the reason for it: a file name is not evidence. Each row below was
-- matched by the leaflet's own composition line naming that row's strength, and the base is the figure
-- the leaflet pairs with it.
--
--   1949 Hibiotic 156/...     28.75 -> 25.0   leaflet: "Amoxicillin trihydrate 143.75 mg equivalent to
--                                            125 mg amoxicillin" per 5 mL (EDA 23402)
--   80524 Amoxicid            25.0  -> 50.0   leaflet: "Amoxicillin trihydrate 286 mg Equivalent to
--                                            250 mg Amoxicillin base" per 5 mL. Two sibling Amoxicid rows
--                                            (727, 78516) with the same 286 mg row already carry 50.0,
--                                            so this one was the odd one out.
--   80823 Ceporex             25.0  -> 50.0   leaflet: "Cephalexin monohydrate 279.5 mg equivalent to
--                                            250 mg cephalexin" per 5 mL (EDA 25161). Its sibling 508
--                                            already carries 50.0.
--
-- State of the 86-row pass after this file:
--   leaflet file found by brand for 85 of 86 products (only 3884 "Fever'n Flu" has none);
--   39 rows have a leaflet line that names the row's own salt figure with an equivalent base;
--   of those, 16 give one clean salt-to-base pairing: 6 already carried the right base, 4 are solids
--   with no mL line, 3 are fixed here, 2 are held for a hand read (3207 Augmentin Es-600, whose leaflet
--   pairs 759.043 mg with an unexpected 652.75 mg, and 5686 Viodrilnex, whose line reads "cefixime
--   trihydrate 11.9 mg Eq.to cefixime anhydrous 100 mg" and does not add up);
--   70 rows still need a hand read: 23 with a line whose pairing is ambiguous and 47 with no composition
--   line naming the row's strength.

update public.dose_product_map set concentration_mg_per_ml = 25.0 where product_id = 1949;
update public.dose_product_map set concentration_mg_per_ml = 50.0 where product_id = 80524;
update public.dose_product_map set concentration_mg_per_ml = 50.0 where product_id = 80823;
