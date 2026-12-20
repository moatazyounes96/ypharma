-- dose-0062: ingredient rows repaired from the leaflet composition line, batch one. Eighteen rows added, five
-- excipient rows removed, nine products switched on to combination rules that were already approved.
--
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله"), answering the question whether the
-- ingredient rows may be added and removed. Backup taken before any write: dose-product-ingredients-backup-2026-12-08.json,
-- 140,935 rows. Every write below is guarded on its before-value and logged in
-- dose-ingredient-row-changes-2026-12-08.csv.
--
-- Hydrochlorothiazide added to four bisoprolol tablets, each leaflet naming both actives:
--   78949, 78951 Concor Plus 5/12.5 (leaflet: "One film-coated tablet contains 5.0 mg bisoprolol fumarate and 12.5 mg
--     hydrochlorothiazide"), 80715 Bisocard plus 5/12.5, 80785 Cardiocid ("Bisoprolol fumarate 5 mg, Hydrochlorothiazide
--     12.5 mg"). All four re-keyed to bisoprolol_hydrochlorothiazide, rule 369.
-- Ezetimibe added to three rosuvastatin tablets: 79486 Rosuvaling Plus, 80843 and 80844 Cholerose Plus, each leaflet naming
--   rosuvastatin with ezetimibe 10 mg. Re-keyed to ezetimibe_rosuvastatin, rule 367.
-- Empagliflozin added to two metformin tablets: 83374 and 83375 Glucoadjust 5/500 ("5 mg of empagliflozin and 500 mg of
--   metformin hydrochloride"). Re-keyed to empagliflozin_metformin, rule 364.
-- Sitagliptin added to three metformin tablets: 78908, 79422, 81381 Glaptivia Plus XR ("Metformin Hydrochloride 500 mg,
--   Sitagliptin phosphate monohydrate 64.30 mg equivalent to 50 mg sitagliptin base"). No approved rule for this
--   combination yet, so they stay refused and the key is left as it is.
-- Glibenclamide added to 80523 Amophage Extra 500/5 ("500 mg metformin hydrochloride and 5 mg glibenclamide"). No approved
--   rule yet, stays refused.
-- Potassium clavulanate added and the excipient row removed on five amoxicillin/clavulanate products: 824 Rivaclav (the
--   microcrystalline cellulose row sits inside the clavulanate phrase in the leaflet, not as a second active), 56446 and
--   61788 Clavocillin 400/57, 57498 and 57499 New-Clav 500/125 (the Avicel mix row is the tablet base). They stay refused
--   because the amoxicillin/clavulanate rules are still on the single-document worklist.

insert into public.product_ingredients (product_id, position, ingredient_en, strength_value, strength_unit, per_amount, origin)
values
  (78949, 3, 'Hydrochlorothiazide', 12.5, 'mg', '1 tablet', 'leaflet composition line'),
  (78951, 3, 'Hydrochlorothiazide', 12.5, 'mg', '1 tablet', 'leaflet composition line'),
  (80715, 3, 'Hydrochlorothiazide', 12.5, 'mg', '1 tablet', 'leaflet composition line'),
  (80785, 3, 'Hydrochlorothiazide', 12.5, 'mg', '1 tablet', 'leaflet composition line'),
  (79486, 3, 'Ezetimibe', 10, 'mg', '1 tablet', 'leaflet composition line'),
  (80843, 3, 'Ezetimibe', 10, 'mg', '1 tablet', 'leaflet composition line'),
  (80844, 3, 'Ezetimibe', 10, 'mg', '1 tablet', 'leaflet composition line'),
  (83374, 3, 'Empagliflozin', 5, 'mg', '1 tablet', 'leaflet composition line'),
  (83375, 3, 'Empagliflozin', 5, 'mg', '1 tablet', 'leaflet composition line'),
  (78908, 3, 'Sitagliptin', 50, 'mg', '1 tablet', 'leaflet composition line'),
  (79422, 3, 'Sitagliptin', 50, 'mg', '1 tablet', 'leaflet composition line'),
  (81381, 3, 'Sitagliptin', 50, 'mg', '1 tablet', 'leaflet composition line'),
  (80523, 3, 'Glibenclamide', 5, 'mg', '1 tablet', 'leaflet composition line'),
  (824, 3, 'Potassium clavulanate', 125, 'mg', '1 tablet', 'leaflet composition line'),
  (56446, 3, 'Potassium clavulanate', 57, 'mg', '1 chewable tablet', 'leaflet composition line'),
  (61788, 3, 'Potassium clavulanate', 57, 'mg', '1 chewable tablet', 'leaflet composition line'),
  (57498, 3, 'Potassium clavulanate', 125, 'mg', '1 dispersible tablet', 'leaflet composition line'),
  (57499, 3, 'Potassium clavulanate', 125, 'mg', '1 dispersible tablet', 'leaflet composition line');

delete from public.product_ingredients where product_id = 824 and ingredient_en = 'Microcrystalline cellulose';
delete from public.product_ingredients where product_id in (56446, 61788, 57498, 57499) and ingredient_en = 'Avicel mix';

update public.dose_product_map set rule_key = 'bisoprolol_hydrochlorothiazide', is_combo = true, ingredient_count = 2,
  rule_applies = true where product_id in (78949, 78951, 80715, 80785) and rule_applies = false;

update public.dose_product_map set rule_key = 'ezetimibe_rosuvastatin', is_combo = true, ingredient_count = 2,
  rule_applies = true where product_id in (79486, 80843, 80844) and rule_applies = false;

update public.dose_product_map set rule_key = 'empagliflozin_metformin', is_combo = true, ingredient_count = 2,
  rule_applies = true where product_id in (83374, 83375) and rule_applies = false;
