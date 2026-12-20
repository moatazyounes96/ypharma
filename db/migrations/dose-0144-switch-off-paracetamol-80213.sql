-- dose-0144: switch off 80213, the one row in the is_combo audit whose ingredient set is not the
-- same molecule written twice. Its six product_ingredients rows are prose fragments from a leaflet
-- ("Initially 50mg", "Then 100mg", "Blood paracetamol levels fall below 200mcg", "Dilute 5%",
-- "N-acetylcysteine 20%"), not a composition line, so any dose printed against it is unsupported.
--
-- The other 21 rows that the audit flagged are NOT switched off, because their ingredient rows are
-- the same molecule written twice - base and salt, or a brand name and its salt:
--   ciprofloxacin base + ciprofloxacin hydrochloride: 1072, 5684, 5835, 78881, 81455
--   esomeprazole base + esomeprazole magnesium trihydrate: 4332, 4333, 55324, 57928
--   levofloxacin and its salt/brand rows: 5221, 56098
--   ketoprofen and its sustained-release form: 2710
--   diclofenac base + epolamine: 3889
--   prednisolone base + metasulphobenzoate: 81061
--   ondansetron + "Danasetron", an ondansetron brand: 83344, 83345
--   ceftriaxone + lidocaine 1%, the vial diluent: 79199, 79200, 79796, 81162, 81995
-- For those the printed dose is the right molecule's dose; switching them off would take working
-- products dark, so they wait for main's decision and for the ingredient rows to be deduplicated.

update public.dose_product_map
   set rule_applies = false,
       form_note = 'Switched off 2026-12-08: ingredient set is not a composition line - six product_ingredients rows are prose fragments from a leaflet ("Initially 50mg", "Then 100mg", "Blood paracetamol levels fall below 200mcg", "N-acetylcysteine 20%"). Any dose printed against it is unsupported. Do not switch on until its ingredient rows are rebuilt from the composition line.'
 where product_id = 80213;

select product_id, rule_key, rule_applies from public.dose_product_map where product_id = 80213;
