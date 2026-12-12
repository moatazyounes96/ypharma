-- dose-0239: the three-day oral azithromycin course as its own statement, on main's order of 16:28.
--
-- Rule 198 (cap) states the five-day course: 10 mg/kg on day 1 then 5 mg/kg on days 2 to 5. The Egyptian
-- Azrolid suspension leaflet states the other course for children: 10 mg/kg once daily for 3 days. Two
-- Egyptian documents, two courses, so two statements with two keys, and the chooser tells a prescriber which
-- one they are picking. Widening 198 into a range would hide that there are two.
--
-- The key names the course, not a brand: paediatric_three_day_course. The duration is in freq_en in words,
-- because a course length is the thing being chosen and it must not sit in a note.
--
-- Source: EDA-20470, the Azrolid 200 mg/5 ml powder for oral suspension leaflet (the catalogue file is named
-- for the 500 mg product, but its own page header reads "Azrolid 200mg / 5ml Powder for Oral Suspension").
-- Age floor 6 months comes from that leaflet's own sentence: "There is no information on children less than
-- 6 months of age." Weight ceiling 45 kg likewise: "In children under 45 kg body weight ... Over 45 kg: dose
-- as per adults."
--
-- The leaflet also prints a weight table that rounds to pack volumes (15-25 kg: 5 ml = 200 mg, 26-35 kg:
-- 7.5 ml = 300 mg, 36-45 kg: 10 ml = 400 mg). At the bottom of a band that table gives more than 10 mg/kg,
-- so the per-kilogram figure is the rule's basis and the table is recorded in the note, not in the numbers.
--
-- Clinical content, so it costs azithromycin its approval and the approval is given again in the same
-- transaction under his 2026-12-08 08:35:48 instruction to write and approve directly
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

insert into public.dose_rule (
  ingredient_key, ingredient_label, route, indication, population, age_min_months, weight_max_kg,
  per, mg_per_kg_low, mg_per_kg_high, interval_hours, max_doses_per_day, dose_unit,
  freq_en, freq_ar, note_en,
  source_publisher, source_title, source_label_id, source_section, source_quote, source_retrieved,
  review_status, rule_scope, required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max,
  indication_key, indication_en, indication_ar, form_filter, rules_version)
select 'azithromycin', 'Azithromycin', 'oral', 'Susceptible bacterial infection, three-day course', 'child',
       6, 45, 'day', 10, 10, 24, 1, 'mg',
       '10 mg/kg once daily for 3 days',
       '١٠ مجم/كجم مرة واحدة يوميًا لمدة ٣ أيام',
       'The three-day course the Egyptian suspension leaflet states for children under 45 kg, kept separate from the five-day course on rule 198. The leaflet''s weight table rounds to pack volumes (15 to 25 kg: 5 ml, 200 mg; 26 to 35 kg: 7.5 ml, 300 mg; 36 to 45 kg: 10 ml, 400 mg), which gives slightly more than 10 mg/kg at the bottom of a band, so the per-kilogram figure is the basis here and the table is recorded for reference.',
       'Egyptian leaflet - Azrolid 200 mg/5 ml oral suspension (EDA 20470)',
       'Azrolid 200 mg/5 ml powder for oral suspension - package leaflet', 'EDA-20470',
       'Posology and method of administration',
       'In children under 45 kg body weight: Azithromycin should be used for children under 45 kg. There is no information on children less than 6 months of age. The dose in children is 10 mg/kg as a single daily dose for 3 days.',
       current_date, 'pending', 'single_ingredient', 1, 'per_day', 1, 1,
       'paediatric_three_day_course', 'Susceptible bacterial infection, three-day course',
       'عدوى بكتيرية حساسة، نظام ٣ أيام', 'oral_any', 1
where not exists (select 1 from public.dose_rule where indication_key = 'paediatric_three_day_course' and ingredient_key = 'azithromycin');

insert into public.dose_rule_source (rule_id, publisher, product_title, setid, section, quote, agrees, source_type, recorded_by)
select id, source_publisher, source_title, source_label_id, source_section, source_quote, true, 'leaflet_document',
       'Moataz Younes (WhatsApp 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA)'
  from public.dose_rule
 where ingredient_key = 'azithromycin' and indication_key = 'paediatric_three_day_course'
   and not exists (select 1 from public.dose_rule_source s where s.rule_id = public.dose_rule.id);

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes (WhatsApp 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); written 2026-12-08 16:28 EET on main''s order that the three-day course be its own statement',
       reviewed_at = now()
 where ingredient_key = 'azithromycin' and indication_key = 'paediatric_three_day_course' and review_status = 'pending';

update public.dose_ingredient_approval
   set approved_at = now(),
       rules_version = (select max(rules_version) from public.dose_rule where ingredient_key = 'azithromycin'),
       note = note || ' | Re-approved 2026-12-08 16:28 EET after adding rule paediatric_three_day_course (10 mg/kg once daily for 3 days, children 6 months to 45 kg) from the Egyptian Azrolid suspension leaflet EDA-20470, on main''s order that the three-day course be its own statement beside rule 198''s five-day course. Basis: his 2026-12-08 08:35:48 instruction to write and approve directly (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).'
 where ingredient_key = 'azithromycin';

commit;

select id, indication_key, population, age_min_months, weight_max_kg, per, mg_per_kg_low, interval_hours,
       review_status, source_docs_at_approval, freq_en
  from public.dose_rule where ingredient_key = 'azithromycin' order by id;
select ingredient_key, rule_count, approved_count, approved_at from public.dose_approval_public where ingredient_key = 'azithromycin';
select public.dose_check_approval_record();
