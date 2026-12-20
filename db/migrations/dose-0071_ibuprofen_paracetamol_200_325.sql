-- dose-0071: ibuprofen + paracetamol, the 200/325 tablet, rule 379, three products switched on. 3,417 -> 3,420.
--
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله"), with his standing 08:35:48
-- instruction to write and approve in the same pass. Cetafen (rows 78838, 80827) and Megafen (79771) both state one or
-- two tablets up to three times a day, six hours apart, and no more than six tablets, 1200 mg ibuprofen and 1950 mg
-- paracetamol, in 24 hours.
--
-- The approval row for this ingredient key is one row, so its note was widened to cover both bands (rules 377 and 379)
-- rather than a second row inserted; the rule rows and their sources are unchanged.
-- NOT switched on: 58450 Cetafen 200/500, whose leaflet is the only one for that band - one publisher, not two documents.

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, per, fixed_mg_low, fixed_mg_high,
  interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, freq_en, freq_ar, review_status)
values (379, 'ibuprofen_paracetamol', 'Ibuprofen + Paracetamol', 'oral', 'adult', 'dose', 200, 400, 6, 3, 400, 1200,
 '1 or 2 tablets (ibuprofen 200 mg with paracetamol 325 mg each) up to 3 times a day, at least 6 hours apart, and never more than 6 tablets (1200 mg ibuprofen with 1950 mg paracetamol) in 24 hours; short-term use only',
 'قرص أو قرصان (إيبوبروفين ٢٠٠ مجم مع باراسيتامول ٣٢٥ مجم لكل قرص) حتى ٣ مرات يوميًا، بفاصل ٦ ساعات على الأقل، وبحد أقصى ٦ أقراص (١٢٠٠ مجم إيبوبروفين مع ١٩٥٠ مجم باراسيتامول) في ٢٤ ساعة؛ وللاستخدام قصير المدة فقط',
 'approved');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by) values
 (379, 'Egyptian leaflet - Cetafen (catalogue row 78838)', 'Cetafen', 'Dosage and administration',
  'Take one tablet up to three times a day with water. Leave at least 6 hours between doses. If one tablet does not control symptoms, a maximum of two tablets may be taken up to three times a day. Do not take more than six tablets of Cetafen (1950 mg paracetamol, 1200 mg ibuprofen) in any 24-hour period.',
  '1 or 2 tablets 200/325 mg up to 3 times a day, max 6 tablets (1200 mg ibuprofen, 1950 mg paracetamol) a day', true, 'written from the leaflet dosage section'),
 (379, 'Egyptian leaflet - Megafen (catalogue row 79771)', 'Megafen', 'Dosage and administration',
  'Adults: take one tablet up to three times a day with water. The interval between single doses should be at least six hours. If one tablet does not control symptoms, a maximum of two tablets may be taken up to three times a day. Do not take more than six tablets (1200 mg ibuprofen, 1950 mg paracetamol) in any 24-hour period.',
  '1 or 2 tablets 200/325 mg up to 3 times a day, max 6 tablets (1200 mg ibuprofen, 1950 mg paracetamol) a day', true, 'written from the leaflet dosage section');

update public.dose_product_map
   set rule_key = 'ibuprofen_paracetamol', is_combo = true, ingredient_count = 2, rule_applies = true,
       strength_mg_per_unit = coalesce(strength_mg_per_unit, 200)
 where product_id in (78838, 79771, 80827) and rule_applies = false;
