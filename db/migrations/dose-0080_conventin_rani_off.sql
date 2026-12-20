-- dose-0080: refuse two products that were switched on without ingredient rows and with a form the folder does not settle.
-- A product switched on without rows is a product whose strength the app cannot check, so it stays off until the
-- catalogue side names the pack. Approval basis: his WhatsApp message from his verified number +201010012564,
-- 2026-12-08 09:55:32 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله"),
-- which covers catalogue repair, and main's instruction of 2026-12-08 11:07 to refuse both.
update public.dose_product_map
   set rule_applies = false,
       form_note = '400 mg: the folder has a 400 mg hard capsule leaflet and 600/800 mg tablet leaflets, so the form is not settled; refused until the catalogue side names the pack'
 where product_id = 61985 and rule_applies = true;

update public.dose_product_map
   set rule_applies = false,
       form_note = '20 mg: the folder has a famotidine 20 mg sachet leaflet only and the row states no form; refused until the catalogue side names the pack'
 where product_id = 78937 and rule_applies = true;
