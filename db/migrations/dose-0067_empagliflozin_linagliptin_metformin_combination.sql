-- dose-0067: the empagliflozin + linagliptin + metformin triple, rule 374, eleven products switched on.
-- 3,373 -> 3,384 products calculating.
--
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله"), with his standing 08:35:48
-- instruction to write and approve in the same pass. Two Egyptian leaflets state the same three figures:
-- Empacyrl Trio (row 59052) and Mellitofix Trio (row 59656) - start on empagliflozin 10 mg with linagliptin 5 mg
-- and a similar total daily metformin dose, top advised empagliflozin 25 mg, linagliptin 5 mg, metformin 2000 mg a day,
-- one tablet once a day with a meal in the morning. Dosed by the empagliflozin component.
-- Rule 374 was inserted with an explicit id because the dose_rule id sequence sits behind the table.
--
-- The eleven products carried rule_key 'empagliflozin' (the single-ingredient rule) and rule_applies false, so the
-- ingredient rows were right and only the key blocked them. Rekeyed, never switched on for a product whose form is wrong.
--
-- Junk row removed: 58093, 82355, 82748 Atometaflozine carried a third row "Lists only" 5 mg, a heading word, which
-- made a two-ingredient tablet look like a triple; the leaflet names empagliflozin and metformin only.

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, per, fixed_mg_low, fixed_mg_high,
  interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, freq_en, freq_ar, review_status)
values (374, 'empagliflozin_linagliptin_metformin', 'Empagliflozin + Linagliptin + Metformin', 'oral', 'adult', 'day',
  10, 25, 24, 1, 25, 25,
  'One tablet once a day with a meal in the morning: empagliflozin 10 mg or 25 mg with linagliptin 5 mg and metformin hydrochloride 1000 mg; do not go above empagliflozin 25 mg, linagliptin 5 mg and metformin 2000 mg a day',
  'قرص واحد مرة واحدة يوميًا مع وجبة في الصباح: إمباجليفلوزين ١٠ مجم أو ٢٥ مجم مع ليناجليبتين ٥ مجم وميتفورمين هيدروكلوريد ١٠٠٠ مجم؛ ولا تتجاوز إمباجليفلوزين ٢٥ مجم وليناجليبتين ٥ مجم وميتفورمين ٢٠٠٠ مجم يوميًا',
  'approved');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by) values
 (374, 'Egyptian leaflet - Empacyrl Trio (catalogue row 59052)', 'Empacyrl Trio', 'Dosage and administration',
  'Start with the tablet that gives a total daily dose of empagliflozin 10 mg and linagliptin 5 mg alongside a similar total daily metformin HCl dose, then adjust without going above empagliflozin 25 mg, linagliptin 5 mg and metformin HCl 2000 mg a day; one tablet once a day with a meal in the morning.',
  '10/5/1000 mg once daily, up to 25/5/1000 mg; max empagliflozin 25, linagliptin 5, metformin 2000 mg/day', true, 'written from the leaflet dosage section'),
 (374, 'Egyptian leaflet - Mellitofix Trio (catalogue row 59656)', 'Mellitofix Trio', 'Dosage and administration',
  'Switch to Mellitofix Trio with a similar total daily dose of metformin HCl and a total daily dose of empagliflozin 10 mg and linagliptin 5 mg; watch effectiveness and tolerability and adjust without exceeding empagliflozin 25 mg, linagliptin 5 mg and metformin HCl 2000 mg a day.',
  '10/5/1000 mg once daily, up to 25/5/1000 mg; max empagliflozin 25, linagliptin 5, metformin 2000 mg/day', true, 'written from the leaflet dosage section');

insert into public.dose_ingredient_approval (ingredient_key, approved_by, rules_version, note)
values ('empagliflozin_linagliptin_metformin', 'Moataz Younes', 2,
  'Approved by the user''s own instruction: WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله"), and his standing 08:35:48 instruction to write and approve in the same pass. Ninth combination key of the tranche, one rule because all eleven Egyptian labels state the same three figures: empagliflozin 10 mg start up to 25 mg, linagliptin 5 mg, metformin 2000 mg a day. Executed by the agent on that instruction; not an agent clinical decision.');

update public.dose_product_map
   set rule_key = 'empagliflozin_linagliptin_metformin', is_combo = true, ingredient_count = 3,
       route_class = case when route_class = 'unknown' then 'oral' else route_class end, rule_applies = true
 where product_id in (59052, 59053, 59074, 59242, 59258, 59508, 59509, 59656, 59657, 61765, 79527)
   and rule_applies = false;

delete from public.product_ingredients where product_id in (58093, 82355, 82748) and ingredient_en = 'Lists only';
update public.dose_product_map set ingredient_count = 2, is_combo = true
 where product_id in (58093, 82355, 82748);
