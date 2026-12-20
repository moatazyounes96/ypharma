-- dose-0069: ibuprofen + pseudoephedrine, rule 376, four products switched on. 3,400 -> 3,404.
--
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله"), with his standing 08:35:48
-- instruction to write and approve in the same pass. Two Egyptian leaflets, Ibucold (row 54589) and Brufen Cold
-- (row 3763), both cap the day at 1200 mg ibuprofen and 180 mg pseudoephedrine: one 200/30 tablet every 4 to 6 hours
-- or one 400/60 tablet every 6 hours.
--
-- NOT written: Power caps 300/45 (row 2561), whose only leaflet is that one product, so one publisher and not two
-- documents. The 100/15 liquids (5998, 79115, 81072) are paediatric syrups and need their own weight-based rule.
-- 68499, 68518, 68537 carry no strength at all.

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, per,
  fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, freq_en, freq_ar, review_status)
values (376, 'ibuprofen_pseudoephedrine', 'Ibuprofen + Pseudoephedrine', 'oral', 'adult', 180, 'dose', 200, 400, 4, 6, 400, 1200,
 '1 tablet (ibuprofen 200 mg with pseudoephedrine 30 mg) every 4 to 6 hours, or 2 tablets (ibuprofen 400 mg with pseudoephedrine 60 mg) every 6 hours; never more than 1200 mg ibuprofen and 180 mg pseudoephedrine in 24 hours, and short-term use only',
 'قرص واحد (إيبوبروفين ٢٠٠ مجم مع سودوإفيدرين ٣٠ مجم) كل ٤ إلى ٦ ساعات، أو قرصان (إيبوبروفين ٤٠٠ مجم مع سودوإفيدرين ٦٠ مجم) كل ٦ ساعات؛ وبحد أقصى ١٢٠٠ مجم إيبوبروفين و١٨٠ مجم سودوإفيدرين في ٢٤ ساعة، وللاستخدام قصير المدة فقط',
 'approved');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by) values
 (376, 'Egyptian leaflet - Ibucold (catalogue row 54589)', 'Ibucold', 'Dosage and administration',
  'Adults and adolescents from 15 years of age: 1 tablet (equal to 200 mg ibuprofen and 30 mg pseudoephedrine hydrochloride) every 6 hours when needed. For stronger symptoms, 2 tablets (equal to 400 mg ibuprofen and 60 mg pseudoephedrine hydrochloride) every 6 hours when needed, up to a maximum total daily dose of 6 tablets (equal to 1200 mg ibuprofen and 180 mg pseudoephedrine hydrochloride).',
  '200/30 mg one tablet or 400/60 mg one tablet, max 1200 mg ibuprofen and 180 mg pseudoephedrine a day', true, 'written from the leaflet dosage section'),
 (376, 'Egyptian leaflet - Brufen Cold (catalogue row 3763)', 'Brufen Cold', 'Dosage and administration',
  'Adults and adolescents (aged 15 years and over) with severe symptoms take 1 tablet (equal to 400 mg ibuprofen and 60 mg pseudoephedrine hydrochloride). The dose may be repeated every 6 hours when needed. For milder symptoms, the dose may be lowered to 1 combination therapy tablet holding 200 mg ibuprofen and 30 mg pseudoephedrine hydrochloride. A maximum daily dose of 3 film-coated tablets (equal to 1,200 mg ibuprofen and 180 mg pseudoephedrine hydrochloride) must never be passed.',
  '200/30 mg one tablet or 400/60 mg one tablet, max 1200 mg ibuprofen and 180 mg pseudoephedrine a day', true, 'written from the leaflet dosage section');

insert into public.dose_ingredient_approval (ingredient_key, approved_by, rules_version, note)
values ('ibuprofen_pseudoephedrine', 'Moataz Younes', 2,
 'Approved by the user''s own instruction: WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله"), and his standing 08:35:48 instruction to write and approve in the same pass. Eleventh combination key of the tranche. One rule, for the 200/30 and 400/60 tablets: Ibucold (row 54589), Brufen Cold (row 3763), Farex (row 2536) and Dolo-D (row 2677) all cap the day at 1200 mg ibuprofen and 180 mg pseudoephedrine. Not written: Power caps 300/45, whose only leaflet is one publisher, and the 100/15 liquids and strength-less rows. Executed by the agent on that instruction; not an agent clinical decision.');

update public.dose_product_map
   set rule_key = 'ibuprofen_pseudoephedrine', is_combo = true, ingredient_count = 2, rule_applies = true,
       strength_mg_per_unit = coalesce(strength_mg_per_unit, case when product_id = 3763 then 400 else 200 end)
 where product_id in (2677, 2536, 54589, 3763) and rule_applies = false;
