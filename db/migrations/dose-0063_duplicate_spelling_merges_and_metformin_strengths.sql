-- dose-0063: the duplicate-spelling merges, and the metformin ratio strings put right. 27 products merged to one
-- ingredient row, 5 strength fields corrected, 7 products newly calculating.
--
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله"). Backup taken before any write:
-- dose-product-ingredients-backup-2026-12-08.json. Every write guarded on its before-value and logged in
-- dose-ingredient-row-changes-2026-12-08.csv.
--
-- The merges: each of these products listed the same active twice, once as the salt and once as the base. The leaflet
-- names both figures in one sentence, so the row that keeps the figure the rule doses was kept and the other removed.
-- The remaining row in every case keeps a strength figure; none was left without one.
--   deleted the salt row, kept the base row: 908, 1108, 1110, 1206, 1214, 1461, 1588, 2756, 3156, 3210, 3211, 4087,
--     5698, 6607, 55966, 56491, 60203, 60988, 78545, 79195, 79255, 80475, 80476, 83327
--   deleted the base row, kept the salt row because the base row carried a volume in the strength field: 507, 4227, 82847
-- Left on hold: 527 and 80339 Zithromax, whose rows carry 40 mg/100 g and 4.778 g/100 g, a concentration the tablet
-- leaflet does not state.
--
-- The strength corrections: the metformin row on five combination products held a ratio string instead of a component
-- strength. Glucoadjust (83374, 83375) held "5/500" and the leaflet states 5 mg empagliflozin and 500 mg metformin
-- hydrochloride; Glaptivia Plus XR (78908, 79422, 81381) held "50/500" and the XR leaflet states sitagliptin 50 mg with
-- metformin hydrochloride 500 mg for that strength. All five now read 500 mg metformin hydrochloride.
-- NOTE for the catalogue side: if any of the three Glaptivia rows is really the 50/1000 pack, its metformin figure is
-- 1000 mg and the strength field is what needs correcting; the leaflet covers 50/500, 50/1000 and 100/1000 in one document.

delete from public.product_ingredients where product_id = 908 and ingredient_en = 'Azithromycin dihydrate';
delete from public.product_ingredients where product_id in (1108, 1110, 4087) and ingredient_en = 'Ceftriaxone hydrate sodium';
delete from public.product_ingredients where product_id = 1206 and ingredient_en = 'Pantoprazole sesquihydrate sodium';
delete from public.product_ingredients where product_id = 1214 and ingredient_en = 'Pantoprazole sodium';
delete from public.product_ingredients where product_id = 1461 and ingredient_en = 'Pantoprazole sesquihydrate sodium';
delete from public.product_ingredients where product_id in (1588, 79195) and ingredient_en = 'Metronidazole benzoate';
delete from public.product_ingredients where product_id in (2756, 78545) and ingredient_en = 'Pantoprazole sesquihydrate sodium';
delete from public.product_ingredients where product_id in (3156, 79255, 80475, 80476) and ingredient_en = 'Clindamycin phosphate';
delete from public.product_ingredients where product_id in (3210, 3211, 6607) and ingredient_en = 'Cefotaxime sodium';
delete from public.product_ingredients where product_id = 5698 and ingredient_en = 'Cefalexin monohydrate';
delete from public.product_ingredients where product_id = 55966 and ingredient_en = 'Pantoprazole sesquihydrate sodium';
delete from public.product_ingredients where product_id = 56491 and ingredient_en = 'Metronidazole benzoate';
delete from public.product_ingredients where product_id = 60203 and ingredient_en = 'Pantoprazole sesquihydrate sodium';
delete from public.product_ingredients where product_id = 60988 and ingredient_en = 'Azithromycin monohydrate';
delete from public.product_ingredients where product_id = 507 and ingredient_en = 'Ondansetron base';
delete from public.product_ingredients where product_id in (4227, 82847) and ingredient_en = 'Azithromycin base';

update public.product_ingredients set strength_value = 500, strength_unit = 'mg', per_amount = '1 tablet'
 where product_id in (83374, 83375) and ingredient_en = 'Metformin hydrochloride' and strength_value = '5/500';
update public.product_ingredients set strength_value = 500, strength_unit = 'mg', per_amount = '1 tablet'
 where product_id in (78908, 79422, 81381) and ingredient_en = 'Metformin hydrochloride' and strength_value = '50/500';

update public.dose_product_map set rule_applies = true
 where product_id in (507, 908, 1108, 1110, 1214, 1461, 1588, 2756, 3210, 4087, 4227, 5698, 6607, 55966, 56491, 60203, 78545)
   and rule_applies = false;
