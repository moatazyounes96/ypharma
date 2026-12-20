-- dose-0064: the junk rows and the excipient rows, removed from 18 products. Eight products newly calculating.
--
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله"). Backup taken before any write.
-- Every write guarded on its before-value and logged in dose-ingredient-row-changes-2026-12-08.csv.
--
-- Junk rows, where a word sat where an ingredient should be and the leaflet names one active:
--   2071, 2072, 79505, 79506 Hebitaxime, the row read "About" 48 mg; the leaflet states cefotaxime sodium equivalent to
--     cefotaxime 500 mg or 1 g.
--   3087, 6596 Lipona, the row read "Table" 29 mg and 6 mg; the leaflet states atorvastatin calcium 40 mg and 80 mg.
--   57783 Metformin Tablet, the row read "Quantitative Composition" 1000 mg; the leaflet states metformin hydrochloride
--     1000 mg.
-- Excipient rows, named as actives by no leaflet:
--   1804 Mexicam, "Lactose monohydrate" 102.5 mg; the leaflet states meloxicam 15 mg per 3 ml ampoule with lidocaine as
--     an excipient. Not switched on: the catalogue form is a solid while the leaflet is an ampoule.
--   3920 Ibiamox, "Flavored pinkish-white" 200 mg; the leaflet states amoxicillin trihydrate equivalent to 200 mg.
--   5697 and 81819 Mediceflexin, "Benzoate sodium" 5 ml; the leaflet states cefalexin monohydrate equivalent to 250 mg.
--   59073, 61391, 61392 Contafever N, lactose rows; the leaflet states ibuprofen 200, 400 and 600 mg.
--   71547 Esomeprazole-Eva, "Edetate disodium" and "Sodium hydroxide"; the leaflet states esomeprazole magnesium
--     trihydrate equivalent to esomeprazole 40 mg.
-- Duplicate spellings found inside the excipient set:
--   5237 Prednisolone and 3250 Disprelone-D each carried prednisolone metasulphobenzoate sodium and prednisolone base;
--     the leaflet states the salt equivalent to 20 mg prednisolone, so the base row was kept.

delete from public.product_ingredients where product_id in (2071, 2072, 79505, 79506) and ingredient_en = 'About';
delete from public.product_ingredients where product_id in (3087, 6596) and ingredient_en = 'Table';
delete from public.product_ingredients where product_id = 57783 and ingredient_en = 'Quantitative Composition';
delete from public.product_ingredients where product_id = 1804 and ingredient_en = 'Lactose monohydrate';
delete from public.product_ingredients where product_id = 3920 and ingredient_en = 'Flavored pinkish-white';
delete from public.product_ingredients where product_id in (5697, 81819) and ingredient_en = 'Benzoate sodium';
delete from public.product_ingredients where product_id in (59073, 61391) and ingredient_en = 'Lactose spray-dried';
delete from public.product_ingredients where product_id = 61392 and ingredient_en = 'Lactose';
delete from public.product_ingredients where product_id = 71547 and ingredient_en in ('Edetate disodium', 'Sodium hydroxide');
delete from public.product_ingredients where product_id = 5237 and ingredient_en = 'Prednisolone metasulfobenzoate sodium';
delete from public.product_ingredients where product_id = 3250 and ingredient_en = 'Prednisolone metasulphobenzoate sodium';

update public.dose_product_map set is_combo = false, ingredient_count = 1
 where product_id in (2071, 2072, 79505, 79506, 3087, 6596, 57783, 1804, 3920, 5697, 81819, 59073, 61391, 61392, 71547, 5237, 3250);

update public.dose_product_map set rule_applies = true
 where product_id in (3087, 6596, 57783, 3920, 5697, 81819, 59073, 61391, 61392, 71547, 5237, 3250)
   and rule_applies = false;
