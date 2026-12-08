-- dose-0070: two more combination keys, rules 377 and 378, thirteen products switched on. 3,404 -> 3,417.
--
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله"), with his standing 08:35:48
-- instruction to write and approve in the same pass.
--
-- Rule 377 ibuprofen + paracetamol, the 400/500 tablet. Parofen (row 1278) and Mepabrufen (row 3678) both state one
-- tablet up to three times a day, at least six to eight hours apart, never more than three tablets, 1200 mg ibuprofen
-- and 1500 mg paracetamol, in 24 hours. Five products: 1278, 3678, 79520, 80007, 81839.
--
-- Rule 378 glimepiride + pioglitazone. Zanoglide (row 5536) and Amaglust (row 5962) both state one tablet once a day
-- with the first main meal, 30 mg pioglitazone with 2 mg or 4 mg glimepiride, titrated to response and tolerability.
-- Eight products: 3275, 5536, 5537, 5960, 5962, 54985, 78483, 80492. The 33.06 mg pioglitazone hydrochloride rows are
-- the same 30 mg base.
--
-- NOT written yet: the 200/325 and 200/500 ibuprofen/paracetamol tablets (78838, 79771, 80827, 58450), separate bands
-- with their own per-dose and daily limits. 73036, 73048, 73053 carry excipient rows and no strength at all.

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, per, fixed_mg_low, fixed_mg_high,
  interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, freq_en, freq_ar, review_status) values
 (377, 'ibuprofen_paracetamol', 'Ibuprofen + Paracetamol', 'oral', 'adult', 'dose', 400, 400, 6, 3, 400, 1200,
  '1 tablet (ibuprofen 400 mg with paracetamol 500 mg) up to 3 times a day, at least 6 to 8 hours apart, and never more than 3 tablets (1200 mg ibuprofen with 1500 mg paracetamol) in 24 hours; short-term use only',
  'قرص واحد (إيبوبروفين ٤٠٠ مجم مع باراسيتامول ٥٠٠ مجم) حتى ٣ مرات يوميًا، بفاصل ٦ إلى ٨ ساعات على الأقل، وبحد أقصى ٣ أقراص (١٢٠٠ مجم إيبوبروفين مع ١٥٠٠ مجم باراسيتامول) في ٢٤ ساعة؛ وللاستخدام قصير المدة فقط',
  'approved'),
 (378, 'glimepiride_pioglitazone', 'Glimepiride + Pioglitazone', 'oral', 'adult', 'day', 2, 4, 24, 1, 4, 4,
  '1 tablet once a day with the first main meal: pioglitazone 30 mg with glimepiride 2 mg or 4 mg, titrated to response and tolerability; swallowed whole, not split',
  'قرص واحد مرة واحدة يوميًا مع الوجبة الرئيسية الأولى: بيوجليتازون ٣٠ مجم مع جليميبيريد ٢ مجم أو ٤ مجم، ويُعدّل حسب الاستجابة والتحمل؛ ويُبلع كاملًا دون تقسيم',
  'approved');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by) values
 (377, 'Egyptian leaflet - Parofen (catalogue row 1278)', 'Parofen', 'Dosage and administration',
  'Adults: one tablet up to three times a day with water (every 8 hours). Do not take more than 3 tablets of Parofen (1500 mg paracetamol, 1200 mg ibuprofen) in any 24 hours.',
  '1 tablet 400/500 mg up to 3 times a day, max 3 tablets (1200 mg ibuprofen, 1500 mg paracetamol) a day', true, 'written from the leaflet dosage section'),
 (377, 'Egyptian leaflet - Mepabrufen (catalogue row 3678)', 'Mepabrufen', 'Dosage and administration',
  'Adults: take one tablet up to three times a day with water. Leave at least six hours between doses. Do not take more than three tablets (1500 mg paracetamol, 1200 mg ibuprofen) in any 24-hour period.',
  '1 tablet 400/500 mg up to 3 times a day, max 3 tablets (1200 mg ibuprofen, 1500 mg paracetamol) a day', true, 'written from the leaflet dosage section'),
 (378, 'Egyptian leaflet - Zanoglide (catalogue row 5536)', 'Zanoglide', 'Dosage and administration',
  'Take Zanoglide once a day with the first main meal. Zanoglide comes as a tablet of 30 mg pioglitazone plus 2 mg glimepiride, or 30 mg pioglitazone plus 4 mg glimepiride. If a combination tablet of pioglitazone and glimepiride is suitable, the recommended starting dose is 30 mg/2 mg or 30 mg/4 mg once a day, raised slowly if needed after checking the response and how well it is tolerated.',
  'one tablet 30/2 mg or 30/4 mg once daily with the first main meal', true, 'written from the leaflet dosage section'),
 (378, 'Egyptian leaflet - Amaglust (catalogue row 5962)', 'Amaglust', 'Dosage and administration',
  'Take Amaglust once daily with the first main meal. Amaglust tablets come as 30 mg pioglitazone plus 2 mg glimepiride, or 30 mg pioglitazone plus 4 mg glimepiride. The recommended starting dose is 30 mg/2 mg or 30 mg/4 mg once daily, gradually titrated as needed after assessing therapeutic response and tolerability.',
  'one tablet 30/2 mg or 30/4 mg once daily with the first main meal', true, 'written from the leaflet dosage section');

insert into public.dose_ingredient_approval (ingredient_key, approved_by, rules_version, note) values
 ('ibuprofen_paracetamol', 'Moataz Younes', 2,
  'Approved by the user''s own instruction: WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله"), and his standing 08:35:48 instruction to write and approve in the same pass. Twelfth combination key of the tranche. One rule, for the 400/500 tablet: Parofen (row 1278), Parofen Oblong (80007), Mepabrufen (3678, 79520, 81839) all state one tablet up to three times a day and no more than three tablets, 1200 mg ibuprofen and 1500 mg paracetamol, in 24 hours. The 200/325 and 200/500 tablets are separate bands, handled next; the two injections (60189, 60300) were already on.'),
 ('glimepiride_pioglitazone', 'Moataz Younes', 2,
  'Approved by the user''s own instruction: WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله"), and his standing 08:35:48 instruction to write and approve in the same pass. Thirteenth combination key of the tranche. One rule for both tablet strengths: Zanoglide (rows 5536, 5537), Amaglust (5960, 5962, 78483, 80492), Glimepiride Plus (3275) and Piompride (54985) all state one tablet once a day with the first main meal at 30 mg pioglitazone with 2 mg or 4 mg glimepiride, titrated to response.');

update public.dose_product_map
   set rule_key = 'ibuprofen_paracetamol', is_combo = true, ingredient_count = 2, rule_applies = true,
       strength_mg_per_unit = coalesce(strength_mg_per_unit, 400)
 where product_id in (1278, 3678, 79520, 80007, 81839) and rule_applies = false;

update public.dose_product_map m
   set rule_key = 'glimepiride_pioglitazone', is_combo = true, ingredient_count = 2, rule_applies = true,
       strength_mg_per_unit = coalesce(m.strength_mg_per_unit, v.st)
  from (values (3275,4),(5536,4),(5537,2),(5960,2),(5962,2),(54985,4),(78483,2),(80492,2)) as v(pid,st)
 where m.product_id = v.pid and m.rule_applies = false;
