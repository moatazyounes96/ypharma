-- dose-0088: the answers to the two ask files, applied.
--
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله"), for the catalogue repair.
--
-- 1) Three ingredient rows were sitting on the wrong product. Each target product already held the right row, so the
--    fix is a delete, not a move - writing the row again would have given one pack two sets of ingredients:
--      541 Abimol, rectal suppository: held paracetamol 150 mg per 5 ml. That is the oral syrup, and row 473
--          (Abimol 5 ml + 150 mg Oral Syrup) already carries paracetamol 150 mg per 5 ml.
--      58721 Cetal, rectal suppository: held paracetamol 10 mg/ml. That is the infusion, and row 56511
--          (Cetal 10 mg/ml Solution For I.V Infusion) already carries paracetamol 10 mg/ml.
--      3547 Adwiflam, oral granules in sachet: held diclofenac potassium 50 mg per capsule. That is the capsule, and
--          row 1894 (Adwiflam 50 ER capsules) already carries diclofenac potassium 50 mg per capsule.
--    All three products keep their own form and stay dark; their ingredient_count goes to 0 because they hold no rows.
--
-- 2) 55413 Atozet cannot be given a pack. Its row holds only "10 mg", the ezetimibe half, and all four Atozet/Atoreza
--    packs are already named by other rows (10/10 by 3651, 10/20 by 80614, 10/40 by 80615, 10/80 by 80612), so it
--    duplicates one of them. The two rows written on the 10/10 assumption in dose-0082 are removed and the product is
--    switched off with that reason on the row. Count 3,435 -> 3,434.
--
-- 3) Four form fields the answers settle, no switch touched:
--      79959 Olfen 100 mg: form_class other -> solid, route unknown -> oral (the leaflet states a sustained-release capsule).
--      82081 Olfen 75 mg: form_class other -> injection, route -> injection (it duplicates row 79963, which is on).
--      78564 Aripiprex: form_class solid -> liquid, route oral (1 mg/ml oral solution; the catalogue form field said
--            film-coated tablets, which contradicts a per-ml strength). No aripiprazole rule covers a liquid, so nothing shows.
--      78565 Aripiprex: form_class solid -> injection, route -> injection (9.75 mg/1.3 ml long-acting intramuscular).
--            No aripiprazole rule covers an injection, so nothing shows.
--
-- Not done, and why: 56798, 3399 and 82080 cannot be settled from the catalogue and stay as they are; 83150/83151
-- Glyxambi, 59098/79140 Empacombomet, 61985 Conventin and 78937 Rani now have a settled pack but no ingredient rows,
-- and a product is not switched on without the rows that let its strength be checked.
update public.dose_product_map set ingredient_count = 0, is_combo = false where product_id in (541, 58721, 3547, 55413);
update public.dose_product_map set strength_mg_per_unit = null, rule_applies = false,
       form_note = 'The row holds only "10 mg", the ezetimibe half, so the atorvastatin strength cannot be named from the catalogue. All four Atozet/Atoreza packs are already named by other rows - 10/10 by 3651 Atoreza, 10/20 by 80614, 10/40 by 80615, 10/80 by 80612 - so this row duplicates one of them. Left dark with no rows rather than given a pack it cannot prove.'
 where product_id = 55413;
update public.dose_product_map set form_class='solid', route_class='oral' where product_id = 79959;
update public.dose_product_map set form_class='injection', route_class='injection' where product_id in (82081, 78565);
update public.dose_product_map set form_class='liquid', route_class='oral' where product_id = 78564;
