-- dose-0007: azithromycin's four paediatric rules re-sourced from the US label to Egyptian leaflets.
--
-- CORRECTED 2026-12-08 to match the live database. The earlier version of this file described an
-- approved state the database does not have: the emulator agent's source-document guard refused to
-- approve rules 196 to 199 with "needs two independent source documents, has 1", because the Egyptian
-- source rows carry neither setid nor url and so count as a single document. The live rules are
-- therefore pending and azithromycin's 95 products are dark until the guard's identifier format is
-- confirmed and the rules can be approved again.
--
-- The numbers were all confirmed unchanged against the Egyptian leaflets: sinusitis 10 mg/kg for 3
-- days; otitis media 30 mg/kg single dose or 10 mg/kg for 3 days; community-acquired pneumonia
-- 10 mg/kg day 1 then 5 mg/kg days 2 to 5; pharyngitis/tonsillitis 12 mg/kg for 5 days. The rule text
-- is byte-identical to what the owner approved; only the five source columns changed.
--
-- Two different Egyptian products are named, each with its own catalogue row: Zithrokan row 2122 on
-- the rule itself, Unizithrin row 2085 as the second source. Azomycin (row 1352) is a third product
-- and was never a source for these rules.

begin;

update public.dose_rule set
  source_publisher = 'Egyptian leaflet - Zithrokan (catalogue row 2122)', source_title = 'Zithrokan',
  source_section = 'Acute bacterial sinusitis (catalogue row 2122)', source_quote = 'Acute bacterial sinusitis (6 months and above): 10 mg/kg once daily for 3 days.',
  source_retrieved = '2026-12-08', review_status = 'pending',
  reviewed_by = null, reviewed_at = null
 where id = 196;

update public.dose_rule set
  source_publisher = 'Egyptian leaflet - Zithrokan (catalogue row 2122)', source_title = 'Zithrokan',
  source_section = 'Acute otitis media (catalogue row 2122)', source_quote = 'Acute otitis media (age 6 months and above): 30 mg/kg as a single dose, or 10 mg/kg once daily for 3 days, or 10 mg/kg on Day 1 then 5 mg/kg/day on Days 2 to 5.',
  source_retrieved = '2026-12-08', review_status = 'pending',
  reviewed_by = null, reviewed_at = null
 where id = 197;

update public.dose_rule set
  source_publisher = 'Egyptian leaflet - Zithrokan (catalogue row 2122)', source_title = 'Zithrokan',
  source_section = 'Community-acquired pneumonia (catalogue row 2122)', source_quote = 'Community-acquired pneumonia (6 months and above): 10 mg/kg on Day 1 then 5 mg/kg once daily on Days 2 to 5; the 3-day and 1-day regimens are not established for pneumonia, and the 5-day and 1-day regimens are not established for acute bacterial sinusitis and otitis media in children.',
  source_retrieved = '2026-12-08', review_status = 'pending',
  reviewed_by = null, reviewed_at = null
 where id = 198;

update public.dose_rule set
  source_publisher = 'Egyptian leaflet - Zithrokan (catalogue row 2122)', source_title = 'Zithrokan',
  source_section = 'Pharyngitis or tonsillitis (catalogue row 2122)', source_quote = 'Pharyngitis or tonsillitis (2 years and above): 12 mg/kg once daily for 5 days; the maximum per-day figures are in the weight tables.',
  source_retrieved = '2026-12-08', review_status = 'pending',
  reviewed_by = null, reviewed_at = null
 where id = 199;

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select 196, 'U.S. FDA / DailyMed', 'Azithromycin', 'Dosage and Administration', 'Acute bacterial sinusitis (6 months of age and older) 10 mg/kg once daily for 3 days.', '10 mg/kg once daily for 3 days', true, 'backfill: the single source this rule was written from'
where not exists (select 1 from public.dose_rule_source where rule_id = 196 and publisher = 'U.S. FDA / DailyMed');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select 196, 'Egyptian leaflet - Unizithrin (catalogue row 2085)', 'Unizithrin', 'Dosage (catalogue row 2085)', 'Otitis media and acute bacterial sinusitis, 3-day regimen: 10 mg/kg/day, with columns for weight (kg), 100 mg/5 mL for Days 1-3, 200 mg/5 mL for Days 1-3, total mL and total mg per course.', '10 mg/kg/day for 3 days', true, 'Agent (catalogue read 2026-12-08)'
where not exists (select 1 from public.dose_rule_source where rule_id = 196 and publisher = 'Egyptian leaflet - Unizithrin (catalogue row 2085)');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select 197, 'U.S. FDA / DailyMed', 'Azithromycin', 'Dosage and Administration', 'Acute otitis media (6 months of age and older) 30 mg/kg as a single dose or 10 mg/kg once daily for 3 days', '10 mg/kg once daily for 3 days', true, 'backfill: the single source this rule was written from'
where not exists (select 1 from public.dose_rule_source where rule_id = 197 and publisher = 'U.S. FDA / DailyMed');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select 197, 'Egyptian leaflet - Unizithrin (catalogue row 2085)', 'Unizithrin', 'Dosage (catalogue row 2085)', 'Acute otitis media: 30 mg/kg as a single dose, or 10 mg/kg once daily for 3 days, or 10 mg/kg as a single dose on Day 1 followed by 5 mg/kg/day on Days 2 to 5.', '30 mg/kg single dose or 10 mg/kg for 3 days', true, 'Agent (catalogue read 2026-12-08)'
where not exists (select 1 from public.dose_rule_source where rule_id = 197 and publisher = 'Egyptian leaflet - Unizithrin (catalogue row 2085)');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select 198, 'U.S. FDA / DailyMed', 'Azithromycin', 'Dosage and Administration', 'Community-acquired pneumonia (6 months of age and older) 10 mg/kg as a single dose on Day 1 followed by 5 mg/kg once daily on Days 2 through 5.', '10 mg/kg on day 1, then 5 mg/kg once daily on days 2 to 5', true, 'backfill: the single source this rule was written from'
where not exists (select 1 from public.dose_rule_source where rule_id = 198 and publisher = 'U.S. FDA / DailyMed');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select 198, 'Egyptian leaflet - Unizithrin (catalogue row 2085)', 'Unizithrin', 'Dosage (catalogue row 2085)', 'Community-acquired pneumonia: 10 mg/kg as a single dose on Day 1 followed by 5 mg/kg once daily on Days 2 to 5.', '10 mg/kg day 1, then 5 mg/kg days 2 to 5', true, 'Agent (catalogue read 2026-12-08)'
where not exists (select 1 from public.dose_rule_source where rule_id = 198 and publisher = 'Egyptian leaflet - Unizithrin (catalogue row 2085)');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select 199, 'U.S. FDA / DailyMed', 'Azithromycin', 'Dosage and Administration', 'Pharyngitis/tonsillitis (2 years of age and older) 12 mg/kg once daily for 5 days.', '12 mg/kg once daily for 5 days', true, 'backfill: the single source this rule was written from'
where not exists (select 1 from public.dose_rule_source where rule_id = 199 and publisher = 'U.S. FDA / DailyMed');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select 199, 'Egyptian leaflet - Unizithrin (catalogue row 2085)', 'Unizithrin', 'Dosage (catalogue row 2085)', 'Pharyngitis/tonsillitis: 12 mg/kg once daily for 5 days.', '12 mg/kg once daily for 5 days', true, 'Agent (catalogue read 2026-12-08)'
where not exists (select 1 from public.dose_rule_source where rule_id = 199 and publisher = 'Egyptian leaflet - Unizithrin (catalogue row 2085)');

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select 'azithromycin', 'Moataz Younes', '2026-12-07T13:29:07.276654+00:00', 2, 'Approved by the user''s own instruction: WhatsApp message from his verified number +201010012564, 2026-12-07 15:26 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FEQ0NBNjYzREZDOUZDQkM2ODAA ("تمام اعتمد الجرعات"). Executed by the agent on that instruction; not an agent clinical decision. The rules version recorded here is the version of that ingredient in the dose review file. Carried forward on 2026-12-08: rules 196 to 199 were re-sourced from the US label to Egyptian leaflets, every clinical field byte-identical. Each rule now names two different Egyptian products, Zithrokan (catalogue row 2122) on the rule itself and Unizithrin (catalogue row 2085) as the second source.'
where not exists (select 1 from public.dose_ingredient_approval where ingredient_key = 'azithromycin');

commit;

-- Verification: four azithromycin rules pending, each with a US source row and one Egyptian row, the
-- approval row present but unused until the rules can be approved again.
