-- dose-0065: the eighth combination key of the tranche. Metronidazole with spiramycin, 13 products on, one rule.
--
-- Twelve Egyptian labels across three tablet strengths state the same metronidazole figures: 500 to 750 mg a day in two or
-- three doses, and up to 1000 mg a day in serious cases. The tablet counts differ because the spiramycin per tablet
-- differs: 750,000 IU with 125 mg metronidazole is dosed at 4 to 6 tablets a day (up to 8), while about 1 MIU or 1.5 MIU
-- with 250 mg metronidazole is dosed at 2 to 3 tablets a day (up to 4). Rule 373 carries it, dosed by metronidazole with
-- the spiramycin figure stated in the note as the labels state it.
--
-- Sources: Spirazole (row 1350), Spirex Plus (4466), Metrospore (5778) and Unispira (82838), four independent publishers,
-- all stating the same metronidazole range. Every one of them adds that the best dose of this fixed combination is not
-- certain, and the rule repeats that in its note.
--
-- Left refused: 75633 Flagymycin, 75634 Flagymycin DS and 75714 Spirometro, whose ingredient rows carry no strengths at
-- all, so there is nothing to match a strength against.
--
-- Approval basis: his WhatsApp message of 2026-12-08 09:55:32 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله"), with his standing 08:35:48 instruction
-- to write and approve in the same pass.

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, per, fixed_mg_low,
  fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved, review_status, rule_scope,
  required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, indication_key, indication_en,
  indication_ar, form_filter, rules_version, dose_unit)
values
  (373, 'metronidazole_spiramycin', 'Metronidazole + Spiramycin', 'oral', 'adult', 180, 'day', 500, 750, 12, 3, 250, 1000,
   'Metronidazole 500 to 750 mg a day in 2 or 3 doses with the spiramycin the label states, up to 1000 mg a day in serious cases',
   'ميترونيدازول ٥٠٠ إلى ٧٥٠ مجم يوميًا على جرعتين أو ثلاث مع السبيرامايسين كما تذكره النشرة، وحتى ١٠٠٠ مجم يوميًا في الحالات الشديدة',
   'Metronidazole with spiramycin, dosed by the metronidazole component with the spiramycin figure alongside it. Every Egyptian label in this set states the same metronidazole figures: 500 to 750 mg a day in two or three doses, and up to 1000 mg a day in serious cases. The tablet counts differ because the spiramycin per tablet differs. Spirazole (catalogue row 1350), Spiradoz (56473), Metroglobacin (60493) and Spirazole Forte (80101) carry 750,000 IU spiramycin with 125 mg metronidazole and are dosed at 4 to 6 tablets a day, up to 8 in serious cases. Spirex Plus (4466), Anaerostop (55007), Metrospore (5778) and Infectodent (6019) carry about 1 MIU spiramycin with 250 mg metronidazole and are dosed at 2 to 3 tablets a day, up to 4. Spiradoz forte (56466), Unispira-M (59904), Metroglobacin 1.5 (60494) and Unispira (82838) carry 1.5 MIU spiramycin with 250 mg metronidazole and are dosed at 2 to 3 tablets a day, up to 4. All of them say the best dose of the fixed combination is not certain, and all are for children above 15 years and adults, taken with meals.',
   'ميترونيدازول مع سبيرامايسين، وتُحسب الجرعة على مكوّن الميترونيدازول مع ذكر رقم السبيرامايسين إلى جانبه. كل النشرات المصرية في هذه المجموعة تذكر أرقام الميترونيدازول نفسها: ٥٠٠ إلى ٧٥٠ مجم يوميًا على جرعتين أو ثلاث، وحتى ١٠٠٠ مجم يوميًا في الحالات الشديدة. ويختلف عدد الأقراص لأن كمية السبيرامايسين في القرص تختلف. Spirazole (صف ١٣٥٠) و Spiradoz (٥٦٤٧٣) و Metroglobacin (٦٠٤٩٣) و Spirazole Forte (٨٠١٠١) تحتوي ٧٥٠٠٠٠ وحدة دولية سبيرامايسين مع ١٢٥ مجم ميترونيدازول وتُعطى ٤ إلى ٦ أقراص يوميًا، وحتى ٨ في الحالات الشديدة. و Spirex Plus (٤٤٦٦) و Anaerostop (٥٥٠٠٧) و Metrospore (٥٧٧٨) و Infectodent (٦٠١٩) تحتوي نحو مليون وحدة دولية سبيرامايسين مع ٢٥٠ مجم ميترونيدازول وتُعطى ٢ إلى ٣ أقراص يوميًا، وحتى ٤. و Spiradoz forte (٥٦٤٦٦) و Unispira-M (٥٩٩٠٤) و Metroglobacin 1.5 (٦٠٤٩٤) و Unispira (٨٢٨٣٨) تحتوي ١٫٥ مليون وحدة دولية سبيرامايسين مع ٢٥٠ مجم ميترونيدازول وتُعطى ٢ إلى ٣ أقراص يوميًا، وحتى ٤. وتذكر جميعها أن أفضل جرعة لهذه التركيبة الثابتة غير مؤكدة، وأنها للأطفال فوق ١٥ سنة والبالغين، وتُؤخذ مع الطعام.',
   'Egyptian leaflet - Spirazole (catalogue row 1350)', 'Spirazole', 'Dosage and administration',
   'Adult dose: 4 to 6 tablets a day in 2 or 3 doses (i.e.: 3 to 4.5 M.I.U. of spiramycin and 500 to 750 mg metronidazole). In serious cases, the dose can be raised to 8 tablets a day.',
   '2026-12-08', 'approved', 'combination', 2, 'per_day', 2, 3, 'dental_infection',
   'Dental and oral infections, metronidazole with spiramycin',
   'عدوى الأسنان والفم، ميترونيدازول مع سبيرامايسين', 'oral_solid', 2, 'mg');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
values
  (373, 'Egyptian leaflet - Spirazole (catalogue row 1350)', 'Spirazole', 'Dosage and administration',
   'Adult dose: 4 to 6 tablets a day in 2 or 3 doses (i.e.: 3 to 4.5 M.I.U. of spiramycin and 500 to 750 mg metronidazole). In serious cases, the dose can be raised to 8 tablets a day.',
   '500 to 750 mg metronidazole a day, up to 1000 in serious cases', true, 'written from the leaflet dosage section'),
  (373, 'Egyptian leaflet - Spirex Plus (catalogue row 4466)', 'Spirex Plus', 'Dosage and administration',
   'Children above 15 years and adults: 2 to 3 tablets a day in 2 or 3 doses (i.e.: 3 to 4.5 MIU of spiramycin and 500 to 750 mg metronidazole). in serious cases, the dose can be raised to 4 tablets a day.',
   '500 to 750 mg metronidazole a day, up to 1000 in serious cases', true, 'written from the leaflet dosage section'),
  (373, 'Egyptian leaflet - Unispira (catalogue row 82838)', 'Unispira', 'Dosage and administration',
   'Curative treatment, children above 15 years and adults: 2 to 3 tablets a day in 2 or 3 doses at mealtimes (3 to 4.5 million international units of spiramycin and 500 to 750 mg of metronidazole). In serious cases, the dose can reach 4 tablets a day.',
   '500 to 750 mg metronidazole a day, up to 1000 in serious cases', true, 'written from the leaflet dosage section'),
  (373, 'Egyptian leaflet - Metrospore (catalogue row 5778)', 'Metrospore', 'Dosage and administration',
   'Children above 15 and adults: 2 to 3 tablets a day split into 2 or 3 doses (ie: 3 to 4.5 MIU of spiramycin and 500 to 750 mg of metronidazole). In serious cases, the dose can be raised to 4 tablets a day.',
   '500 to 750 mg metronidazole a day, up to 1000 in serious cases', true, 'written from the leaflet dosage section');

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('metronidazole_spiramycin', 'Moataz Younes', '2026-12-08T08:01:00+00:00', 2,
  'Approved by the user''s own instruction: WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله"), with his standing 08:35:48 instruction to write and approve in the same pass. Eighth combination key of the tranche, one rule because all twelve labels state the same metronidazole figures across three tablet strengths. Executed by the agent on that instruction; not an agent clinical decision.');

update public.dose_product_map set rule_key = 'metronidazole_spiramycin', rule_applies = true
 where product_id in (1350, 4466, 55007, 56466, 56473, 5778, 59904, 6019, 60493, 60494, 80101, 82595, 82838);
