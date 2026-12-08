-- dose-0073: ibuprofen + paracetamol, the 200/500 tablet, rule 380, one product switched on. 3,421 -> 3,422.
--
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله"), and main's ruling of 10:27 that a
-- non-Egyptian document may be the second document as corroboration only, with the rule's own dose stated in an
-- Egyptian leaflet and the foreign document named in the note.
--
-- Primary: the Cetafen leaflet (catalogue row 58450) states one tablet up to three times a day, up to two tablets a
-- dose, at least six hours apart, and no more than six tablets (3000 mg paracetamol, 1200 mg ibuprofen) in 24 hours.
-- Corroboration: the emc SmPC for Nuromol Dual Action Pain Relief 200mg/500mg tablets (UK) states the same figures and
-- is recorded as the foreign document in dose_rule_source and named in the approval note.
--
-- The approval row for this key is one row, so its note was widened to cover rule 380 as well as 377 and 379.

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, per, fixed_mg_low, fixed_mg_high,
  interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, freq_en, freq_ar, review_status)
values (380, 'ibuprofen_paracetamol', 'Ibuprofen + Paracetamol', 'oral', 'adult', 'dose', 200, 400, 6, 3, 400, 1200,
 '1 or 2 tablets (ibuprofen 200 mg with paracetamol 500 mg each) up to 3 times a day, at least 6 hours apart, and never more than 6 tablets (1200 mg ibuprofen with 3000 mg paracetamol) in 24 hours; short-term use only',
 'قرص أو قرصان (إيبوبروفين ٢٠٠ مجم مع باراسيتامول ٥٠٠ مجم لكل قرص) حتى ٣ مرات يوميًا، بفاصل ٦ ساعات على الأقل، وبحد أقصى ٦ أقراص (١٢٠٠ مجم إيبوبروفين مع ٣٠٠٠ مجم باراسيتامول) في ٢٤ ساعة؛ وللاستخدام قصير المدة فقط',
 'approved');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by) values
 (380, 'Egyptian leaflet - Cetafen (catalogue row 58450)', 'Cetafen', 'Dosage and administration',
  'Adults: take one tablet up to three times a day with water, leaving at least 6 hours between doses. If one tablet does not control symptoms, you may take up to two tablets up to three times a day, leaving at least 6 hours between doses. Do not take more than 6 tablets of Cetafen (3000 mg paracetamol, 1200 mg ibuprofen) in any 24 hours.',
  '1 or 2 tablets 200/500 mg up to 3 times a day, max 6 tablets (1200 mg ibuprofen, 3000 mg paracetamol) a day', true, 'written from the leaflet dosage section'),
 (380, 'emc SmPC - Nuromol Dual Action Pain Relief 200mg/500mg tablets (UK, foreign corroboration)', 'Nuromol Dual Action Pain Relief 200mg/500mg tablets', '4.2 Posology and method of administration',
  'Adults: One tablet to be taken up to three times per day with water. Leave at least six hours between doses. If the one tablet dose does not control symptoms, a maximum of two tablets may be taken up to three times a day. Do not take more than six tablets of Nuromol Dual Action Pain Relief (3000mg Paracetamol, 1200mg Ibuprofen) in any 24 hour period.',
  '1 or 2 tablets 200/500 mg up to 3 times a day, max 6 tablets (1200 mg ibuprofen, 3000 mg paracetamol) a day', true, 'fetched from the published SmPC at https://www.medicines.org.uk/emc/product/4967/smpc; named as the foreign document, the Egyptian Cetafen leaflet is the primary');

update public.dose_product_map
   set rule_key = 'ibuprofen_paracetamol', is_combo = true, ingredient_count = 2, rule_applies = true,
       strength_mg_per_unit = coalesce(strength_mg_per_unit, 200)
 where product_id = 58450 and rule_applies = false;
