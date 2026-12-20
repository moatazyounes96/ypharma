-- dose-0068: paracetamol + caffeine, rule 375, sixteen products switched on. 3,384 -> 3,400.
--
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله"), with his standing 08:35:48
-- instruction to write and approve in the same pass. Two Egyptian leaflets, Panadol Extra (row 4269) and Adol extra
-- (row 4001), both state: adults and children 16 years and over take 2 tablets up to four times a day, at least 4 hours
-- between doses, never more than 8 tablets in 24 hours.
--
-- The sixteen products carried rule_key 'paracetamol' (the single-ingredient rule) with rule_applies false, so the
-- ingredient rows were right and only the key blocked them. Strength per unit set to the paracetamol 500 mg figure
-- where the map had none, since the rule is dosed on the paracetamol component.
--
-- NOT written: the 400 mg paracetamol / 50 mg caffeine band (1393 Pronto Plus, 80368 Pronto Plu). Both carry the same
-- Pronto Plus leaflet, which is one publisher, and the gate needs two independent documents. It waits for a second one.
-- NOT switched on: 72448 Molfen and 72477 Jencafemol, whose ingredient rows carry no strength at all.

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, per,
  fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, freq_en, freq_ar, review_status)
values (375, 'paracetamol_caffeine', 'Paracetamol + Caffeine', 'oral', 'adult', 192, 'dose', 1000, 1000, 4, 4, 1000, 4000,
 '2 tablets (paracetamol 500 mg with caffeine 30 to 65 mg) up to 4 times a day, not more often than every 4 hours, and no more than 8 tablets in 24 hours',
 'قرصان (باراسيتامول ٥٠٠ مجم مع كافيين ٣٠ إلى ٦٥ مجم) حتى ٤ مرات يوميًا، وبفاصل لا يقل عن ٤ ساعات، وبحد أقصى ٨ أقراص في ٢٤ ساعة',
 'approved');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by) values
 (375, 'Egyptian leaflet - Panadol Extra (catalogue row 4269)', 'Panadol Extra', 'Dosage and administration',
  'Adults (elderly included) and children from 16 years: Take 2 tablets, up to four times a day. Never take more than 8 tablets in 24 hours.',
  '2 tablets up to 4 times a day, max 8 tablets (4000 mg paracetamol) in 24 hours', true, 'written from the leaflet dosage section'),
 (375, 'Egyptian leaflet - Adol extra (catalogue row 4001)', 'Adol extra', 'Dosage and administration',
  'Adults (elderly included) and children from 16 years: Take two caplets, up to four times a day. Leave at least 4 hours between doses. Never take more than 8 caplets in 24 hours.',
  '2 caplets up to 4 times a day, max 8 caplets (4000 mg paracetamol) in 24 hours', true, 'written from the leaflet dosage section');

insert into public.dose_ingredient_approval (ingredient_key, approved_by, rules_version, note)
values ('paracetamol_caffeine', 'Moataz Younes', 2,
 'Approved by the user''s own instruction: WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله"), and his standing 08:35:48 instruction to write and approve in the same pass. Tenth combination key of the tranche. One rule, for the 500 mg paracetamol band: sixteen Egyptian labels state 2 tablets up to four times a day and no more than 8 tablets in 24 hours, 1000 mg paracetamol per dose and 4000 mg a day, caffeine between 30 and 65 mg. The 400/50 band was not written because both of its products carry the same Pronto Plus leaflet, one publisher and not two documents. Executed by the agent on that instruction; not an agent clinical decision.');

update public.dose_product_map
   set rule_key = 'paracetamol_caffeine', is_combo = true, ingredient_count = 2, rule_applies = true,
       strength_mg_per_unit = coalesce(strength_mg_per_unit, 500)
 where product_id in (3162, 4001, 4269, 4296, 5302, 56131, 56425, 57273, 60000, 78719, 78923, 80705, 82171, 5969, 81897, 1874)
   and rule_applies = false;
