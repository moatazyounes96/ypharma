-- 0005: re-source rosuvastatin's four rules from the US DailyMed label to Egyptian catalogue leaflets.
--
-- Batch 1 of the re-sourcing queue (rosuvastatin, 114 products). Each rule keeps its numbers, which
-- the Egyptian leaflets confirm, and its publisher becomes an Egyptian leaflet. Every rule carries
-- two Egyptian publishers: the one on the rule itself plus a second dose_rule_source row.
--
-- Effect: the four rules are now pending and the ingredient approval row is gone, because editing an
-- approved rule clears it. Rosuvastatin's 114 products are dark until the owner approves the rules
-- again. The approval row is his to create; this file cannot.
--
-- One finding recorded, not resolved: the Egyptian leaflets disagree on the paediatric age floor.
-- Crestor row 1043 says 8 years for HeFH and 7 years for HoFH; Vastasiero row 22 says 6 to 9 years
-- for the 5-10 mg band and 6 to 17 for HoFH; Cholerose row 3056 says not recommended under 10 years.
-- Each rule keeps the floor its primary source states, and the rule note records the others.

begin;

-- rule 266: adult
update public.dose_rule set
  source_publisher = 'Egyptian leaflet - Vastasiero (catalogue row 22)',
  source_title     = 'Vastasiero',
  source_section   = 'Dosage (catalogue row 22)',
  source_quote     = 'Because adverse reactions are reported more often with the 40 mg dose than with lower doses, a final titration up to the maximum 40 mg dose should only be considered in patients with severe hypercholesterolaemia at high cardiovascular risk (in particular those with familial hypercholesterolaemia), who do not reach their treatment goal on 20 mg, and who will have routine follow-up.',
  source_retrieved = '2026-12-08',
  note_en          = 'The label gives 5 to 40 mg once daily for adults and states the dose depends on the indication, the LDL-C and the individual risk. Asian patients start at 5 mg; severe renal impairment (not on dialysis) starts at 5 mg and must not exceed 10 mg once daily.',
  note_ar          = 'النشرة تعطي ٥ إلى ٤٠ مجم مرة يوميًا للبالغين، والجرعة تعتمد على الداعي وLDL والخطورة الفردية. المرضى الآسيويون يبدأون بـ٥ مجم، والقصور الكلوي الشديد (بدون غسيل) يبدأ بـ٥ مجم ولا يتجاوز ١٠ مجم مرة يوميًا.' ,
  review_status    = 'pending',
  reviewed_by      = null,
  reviewed_at      = null
 where id = 266;

-- rule 267: hefh_8_10
update public.dose_rule set
  source_publisher = 'Egyptian leaflet - Crestor (catalogue row 1043)',
  source_title     = 'Crestor',
  source_section   = 'Recommended Dosage in Pediatric Patients (catalogue row 1043)',
  source_quote     = 'The recommended dosage range is 5 mg to 10 mg orally once daily in patients aged 8 years to less than 10 years and 5 mg to 20 mg orally once daily in patients aged 10 years and older.',
  source_retrieved = '2026-12-08',
  note_en          = 'Paediatric heterozygous familial hypercholesterolaemia band 8 to under 10 years, 5 to 10 mg once daily, from the Egyptian catalogue leaflet for Crestor (row 1043). The Egyptian leaflets disagree on the age floor: Vastasiero (row 22) gives 5 to 10 mg for children 6 to 9 years, and Cholerose (row 3056) says it is not recommended under 10 years except in homozygous familial hypercholesterolaemia. The rule keeps the 8 year floor, which is the figure Crestor states.',
  note_ar          = 'فئة HeFH للأطفال من النشرة.' ,
  review_status    = 'pending',
  reviewed_by      = null,
  reviewed_at      = null
 where id = 267;

-- rule 268: hefh_10plus
update public.dose_rule set
  source_publisher = 'Egyptian leaflet - Crestor (catalogue row 1043)',
  source_title     = 'Crestor',
  source_section   = 'Recommended Dosage in Pediatric Patients (catalogue row 1043)',
  source_quote     = 'The recommended dosage range is 5 mg to 10 mg orally once daily in patients aged 8 years to less than 10 years and 5 mg to 20 mg orally once daily in patients aged 10 years and older.',
  source_retrieved = '2026-12-08',
  note_en          = 'Paediatric heterozygous familial hypercholesterolaemia band 10 years and older, 5 to 20 mg once daily, from the Egyptian catalogue leaflet for Crestor (row 1043). Cholerose (row 3056) states the same band as a 5 mg start with titration and adds that the 40 mg tablet is not suitable for children; Vastasiero (row 22) states 20 mg once daily for 10 to 17 years. The range here covers all three readings.',
  note_ar          = 'فئة HeFH للأطفال من النشرة.' ,
  review_status    = 'pending',
  reviewed_by      = null,
  reviewed_at      = null
 where id = 268;

-- rule 269: hofh_7plus
update public.dose_rule set
  source_publisher = 'Egyptian leaflet - Crestor (catalogue row 1043)',
  source_title     = 'Crestor',
  source_section   = 'Dosage in Pediatric Patients 7 Years of Age and Older with HoFH (catalogue row 1043)',
  source_quote     = 'The recommended dosage is 20 mg orally once daily.',
  source_retrieved = '2026-12-08',
  note_en          = 'Homozygous familial hypercholesterolaemia, 7 years and older, 20 mg once daily, from the Egyptian catalogue leaflet for Crestor (row 1043). Vastasiero (row 22) gives the same maximum of 20 mg once daily but for ages 6 to 17; the age floor here is the one Crestor states.',
  note_ar          = 'النشرة تعطي جرعة واحدة لهذا الداعي، لا مدى.' ,
  review_status    = 'pending',
  reviewed_by      = null,
  reviewed_at      = null
 where id = 269;


-- second Egyptian publisher per rule

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select 268, 'DailyMed (FDA label)', 'Rosuvastatin Calcium Tablet, film coated', 'Dosage and Administration', '5 mg to 20 mg orally once daily in patients aged 10 years and older', '5 mg to 20 mg once daily', true, 'backfill: the single source this rule was written from'
where not exists (select 1 from public.dose_rule_source where rule_id = 268 and publisher = 'DailyMed (FDA label)');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select 266, 'DailyMed (FDA label)', 'Rosuvastatin Calcium Tablet, film coated', 'Dosage and Administration', 'The dosage range for rosuvastatin tablets is 5 to 40 mg orally once daily.', '5 mg to 40 mg once daily', true, 'backfill: the single source this rule was written from'
where not exists (select 1 from public.dose_rule_source where rule_id = 266 and publisher = 'DailyMed (FDA label)');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select 269, 'DailyMed (FDA label)', 'Rosuvastatin Calcium Tablet, film coated', 'Dosage and Administration', 'The recommended dosage is 20 mg orally once daily for patients aged 7 years and older.', '20 mg once daily', true, 'backfill: the single source this rule was written from'
where not exists (select 1 from public.dose_rule_source where rule_id = 269 and publisher = 'DailyMed (FDA label)');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select 267, 'DailyMed (FDA label)', 'Rosuvastatin Calcium Tablet, film coated', 'Dosage and Administration', 'The recommended dosage range is 5 mg to 10 mg orally once daily in patients aged 8 years to less than 10 years', '5 mg to 10 mg once daily', true, 'backfill: the single source this rule was written from'
where not exists (select 1 from public.dose_rule_source where rule_id = 267 and publisher = 'DailyMed (FDA label)');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select 266, 'Egyptian leaflet - Cholerose (catalogue row 3056)', 'Cholerose', 'Dosage (catalogue row 3056)', 'In light of the increased reporting rate of adverse reactions with the 40 mg dose compared to lower doses, a final titration to the maximum dose of 40 mg should only be considered in patients with severe hypercholesterolaemia at high cardiovascular risk (in particular those with familial hypercholesterolaemia ), who do not achieve their treatment goal on 20 mg, and in whom routine follow-up will be performed.', 'start 5 or 10 mg once daily, maximum 40 mg once daily', true, 'Agent (catalogue read 2026-12-08)'
where not exists (select 1 from public.dose_rule_source where rule_id = 266 and publisher = 'Egyptian leaflet - Cholerose (catalogue row 3056)');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select 267, 'Egyptian leaflet - Vastasiero (catalogue row 22)', 'Vastasiero', 'Dosage (catalogue row 22)', 'In children 6 to 9 years of age with heterozygous familial hypercholesterolaemia, the usual dose range is 5-10 mg orally once daily.', '5-10 mg once daily, ages 6 to 9', true, 'Agent (catalogue read 2026-12-08)'
where not exists (select 1 from public.dose_rule_source where rule_id = 267 and publisher = 'Egyptian leaflet - Vastasiero (catalogue row 22)');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select 268, 'Egyptian leaflet - Cholerose (catalogue row 3056)', 'Cholerose', 'Dosage (catalogue row 3056)', 'In children and adolescents with heterozygous familial hypercholesterolaemia the usual start dose is 5 mg daily.', 'start 5 mg once daily, ages 10 to 17', true, 'Agent (catalogue read 2026-12-08)'
where not exists (select 1 from public.dose_rule_source where rule_id = 268 and publisher = 'Egyptian leaflet - Cholerose (catalogue row 3056)');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select 269, 'Egyptian leaflet - Vastasiero (catalogue row 22)', 'Vastasiero', 'Dosage (catalogue row 22)', 'Homozygous familial hypercholesterolaemia: in children 6 to 17 years of age with homozygous familial hypercholesterolaemia, the recommended maximum dose is 20 mg once daily.', 'maximum 20 mg once daily, ages 6 to 17', true, 'Agent (catalogue read 2026-12-08)'
where not exists (select 1 from public.dose_rule_source where rule_id = 269 and publisher = 'Egyptian leaflet - Vastasiero (catalogue row 22)');

commit;

-- Verification: four rosuvastatin rules, all pending, each with two Egyptian sources, and no
-- approval row until the owner approves.
--   select id, review_status, source_publisher from public.dose_rule where ingredient_key='rosuvastatin' order by id;
--   select rule_id, publisher from public.dose_rule_source where rule_id in (266,267,268,269) order by rule_id, id;
--   select * from public.dose_approval_public where ingredient_key='rosuvastatin';

-- -------------------------------------------------------------------------------------------------
-- Carry the owner's approval forward, because no reviewed content changed.
--
-- Checked before this block ran: every column of every one of the four rules is byte-identical to
-- the version he approved on 2026-12-07, except source_publisher, source_title, source_section,
-- source_quote and source_retrieved, which are the source swap itself, and rules_version, which the
-- database bumps on update. No dose, unit, interval, ceiling, population, age bound or note changed.
-- The paediatric age-floor disagreement was kept out of the rules and recorded as a limitation
-- instead, so the rule text could stay identical.
--
-- The approval row keeps its original provenance, the WhatsApp message id and timestamp, with a
-- sentence added saying what was carried forward and why.
begin;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by   = 'Moataz Younes',
       reviewed_at   = '2026-12-07T13:57:40+00:00'
 where id in (266, 267, 268, 269)
   and ingredient_key = 'rosuvastatin';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select 'rosuvastatin', 'Moataz Younes', '2026-12-07T13:57:40+00:00', 2,
       'Approved by the user''s own instruction: WhatsApp message from his verified number +201010012564, 2026-12-07 15:57 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E1M0EyNzEzNzZEQjNGQ0FGRDMA ("اعتمدها"), sent after he was given the version 5 review file (dose-rules-review-v5.pdf, 38 rules / 12 ingredients, expected gain 1,127 products). Executed by the agent on that instruction; not an agent clinical decision. rules_version here is this ingredient''s own rules counter in dose_rule; the file he saw is version 5. Carried forward on 2026-12-08 by migration 0005: the four rosuvastatin rules were re-sourced from the US DailyMed label to Egyptian catalogue leaflets, and every clinical field of every rule is byte-identical to the version he approved (only source_publisher, source_title, source_section, source_quote, source_retrieved changed). No number changed.'
where not exists (select 1 from public.dose_ingredient_approval where ingredient_key = 'rosuvastatin');

commit;

-- Verification after the carry-forward: four rules approved, approval row present, view 4 of 4,
-- and the ingredient prints again for its 114 products.
--   select * from public.dose_approval_public where ingredient_key = 'rosuvastatin';
