-- dose-0231: the higher band as its own statement, for cephalexin, omeprazole and the two clavulanate ratios.
--
-- The forty-rule sample found three rules carrying the lower of two stated bands (see section 7 of
-- docs/defect-list-2026-12-08.md). Main's direction: write the higher band as a NEW rule with its own
-- indication key rather than widening the existing range, because a single widened range would let the
-- lower number stand for a severe case - the famotidine lesson.
--
-- Each new rule names the document it rests on and quotes the sentence. Where the Egyptian leaflet states
-- the higher band, that leaflet is the source, not a US label:
--   202 -> EDA-459  Cephalexin 250 mg, "In severe infections, the dosage may be doubled..."
--   302 -> EDA-18894 Risek 20 mg, "In patients with poorly responsive duodenal ulcer Risek 40 mg once daily..."
--   193 -> EDA-24563 Augmentin 457 mg/5 ml, "Higher dose: 45 mg/6.4mg/kg/day to 70 mg/10 mg/kg/day..."
--   194 -> EDA-18398 Augmentin 312.5 mg/5 ml, "Higher dose: 40 mg/10 mg/kg/day to 60 mg/15 mg/kg/day..."
--
-- The standard rules are untouched: no content change, no status change, no rules_version bump, no
-- approval lost. Each ingredient gains one approved rule, so rule_count and approved_count rise together
-- and the gate stays satisfied (cephalexin 3/3 -> 4/4, omeprazole 1/1 -> 2/2, amoxicillin_clavulanate
-- 5/5 -> 7/7).
--
-- The omeprazole rule carries a null unit_strength_mg on purpose: the leaflet states 40 mg as a dose, not
-- as a pack strength, and the patient who doubles a 20 mg capsule must still see the statement. A 40 mg
-- unit strength would have hidden it from every 20 mg product.
--
-- Idempotent: each insert is guarded on the indication key not existing yet.

begin;

-- The id sequence has fallen behind the table (rows were inserted with explicit ids at some point), so
-- nextval would collide. Point it at max(id)+1 first.
select setval('public.dose_rule_id_seq', coalesce((select max(id) from public.dose_rule), 0) + 1, false);
do $do$ begin if not exists (select 1 from public.dose_rule where indication_key = 'bacterial_infection_severe') then
with ins as (
insert into public.dose_rule (ingredient_key, ingredient_label, route, indication, population, age_min_months, age_max_months, weight_min_kg, weight_max_kg, per, mg_per_kg_low, mg_per_kg_high, fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, max_mg_per_kg_per_day, freq_en, freq_ar, note_en, note_ar, source_publisher, source_title, source_label_id, source_url, source_section, source_quote, source_retrieved, review_status, reviewed_by, reviewed_at, rule_scope, required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, indication_key, indication_en, indication_ar, condition_en, condition_ar, form_filter, strength_ratio, age_floor_assumed, weight_floor_kg, weight_floor_note, rules_version, ingredient_approved_by, ingredient_approved_at, unit_strength_mg, dose_unit, source_docs_at_approval)
select ingredient_key, ingredient_label, route, indication, population, age_min_months, age_max_months, weight_min_kg, weight_max_kg, per, 50, 100, fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, max_mg_per_kg_per_day, '50 to 100 mg/kg per day in divided doses for severe infections; 75 to 100 mg/kg per day in four divided doses for otitis media', '٥٠ إلى ١٠٠ مجم/كجم يوميًا بجرعات مقسمة للعدوى الشديدة؛ ٧٥ إلى ١٠٠ مجم/كجم يوميًا على أربع جرعات لالتهاب الأذن الوسطى', 'The higher band the same leaflet states, split out as its own statement so the standard rule keeps its own number. Egyptian leaflet EDA-459 (Cephalexin 250 mg), section 4.2: "In severe infections, the dosage may be doubled. In the therapy of otitis media, clinical studies have shown that a dosage of 75-100mg/kg/day in 4 divided doses is required." Doubling the standard 25 to 50 mg/kg/day gives this range. Rule 202 remains the standard-dose statement.', 'النشرة تذكر أن الجرعة قد تُضاعف في العدوى الشديدة وأن التهاب الأذن الوسطى يحتاج ٧٥ إلى ١٠٠ مجم/كجم يوميًا. هذه القاعدة لتلك الحالة، والقاعدة ٢٠٢ تبقى للجرعة المعتادة.', 'Egyptian leaflet - Cephalexin 250 mg (EDA 459)', 'Cephalexin 250 mg capsules - package leaflet', 'EDA-459', source_url, '4.2 Posology and method of administration', 'In severe infections, the dosage may be doubled. In the therapy of otitis media, clinical studies have shown that a dosage of 75-100mg/kg/day in 4 divided doses is required.', source_retrieved, 'approved', 'Moataz Younes (WhatsApp 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); written 2026-12-08 16:18 EET on main''s direction to split the higher band out as its own statement', now(), rule_scope, required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, 'bacterial_infection_severe', 'Susceptible bacterial infection, severe (higher dose)', 'عدوى بكتيرية حساسة، شديدة (الجرعة الأعلى)', condition_en, condition_ar, form_filter, strength_ratio, age_floor_assumed, weight_floor_kg, weight_floor_note, rules_version, ingredient_approved_by, ingredient_approved_at, unit_strength_mg, dose_unit, source_docs_at_approval
  from public.dose_rule where id = 202
returning id, source_publisher, source_title, source_label_id, source_section, source_quote, reviewed_by
)
insert into public.dose_rule_source (rule_id, publisher, product_title, setid, section, quote, agrees, source_type, recorded_by)
select id, source_publisher, source_title, source_label_id, source_section, source_quote, true, 'leaflet_document', reviewed_by from ins;
end if; end $do$;
do $do$ begin if not exists (select 1 from public.dose_rule where indication_key = 'duodenal_ulcer_poorly_responsive') then
with ins as (
insert into public.dose_rule (ingredient_key, ingredient_label, route, indication, population, age_min_months, age_max_months, weight_min_kg, weight_max_kg, per, mg_per_kg_low, mg_per_kg_high, fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, max_mg_per_kg_per_day, freq_en, freq_ar, note_en, note_ar, source_publisher, source_title, source_label_id, source_url, source_section, source_quote, source_retrieved, review_status, reviewed_by, reviewed_at, rule_scope, required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, indication_key, indication_en, indication_ar, condition_en, condition_ar, form_filter, strength_ratio, age_floor_assumed, weight_floor_kg, weight_floor_note, rules_version, ingredient_approved_by, ingredient_approved_at, unit_strength_mg, dose_unit, source_docs_at_approval)
select ingredient_key, ingredient_label, route, indication, population, age_min_months, age_max_months, weight_min_kg, weight_max_kg, per, mg_per_kg_low, mg_per_kg_high, 40, 40, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, max_mg_per_kg_per_day, '40 mg once daily for a duodenal ulcer that has not healed after the initial course; healing usually within four weeks', '٤٠ مجم مرة يوميًا لقرحة الاثني عشر التي لم تلتئم بعد الجرعة الأولى؛ الشفاء عادة خلال أربعة أسابيع', 'The higher band the same leaflet states for the same indication, split out so the standard 20 mg statement stays intact. Egyptian leaflet EDA-18894 (Risek 20 mg), section 4.2: "In patients with poorly responsive duodenal ulcer Risek 40 mg once daily is recommended and healing is usually achieved within four weeks." unit_strength_mg is deliberately null: the leaflet states 40 mg as a dose, not as a pack strength, and the patient who doubles a 20 mg capsule must still see this statement. Rule 302 remains the standard-dose statement.', 'النشرة تذكر ٤٠ مجم مرة يوميًا للقرحة التي لا تستجيب، وهذه القاعدة لتلك الحالة. القاعدة ٣٠٢ تبقى للجرعة المعتادة ٢٠ مجم.', 'Egyptian leaflet - Risek 20 mg (EDA 18894)', 'Risek 20 mg capsules - summary of product characteristics', 'EDA-18894', source_url, '4.2 Posology and method of administration', 'In patients with poorly responsive duodenal ulcer Risek 40 mg once daily is recommended and healing is usually achieved within four weeks.', source_retrieved, 'approved', 'Moataz Younes (WhatsApp 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); written 2026-12-08 16:18 EET on main''s direction to split the higher band out as its own statement', now(), rule_scope, required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, 'duodenal_ulcer_poorly_responsive', 'Duodenal ulcer not healed by the initial course (higher dose)', 'قرحة الاثني عشر التي لم تلتئم بالجرعة الأولى (الجرعة الأعلى)', condition_en, condition_ar, form_filter, strength_ratio, age_floor_assumed, weight_floor_kg, weight_floor_note, rules_version, ingredient_approved_by, ingredient_approved_at, null, dose_unit, source_docs_at_approval
  from public.dose_rule where id = 302
returning id, source_publisher, source_title, source_label_id, source_section, source_quote, reviewed_by
)
insert into public.dose_rule_source (rule_id, publisher, product_title, setid, section, quote, agrees, source_type, recorded_by)
select id, source_publisher, source_title, source_label_id, source_section, source_quote, true, 'leaflet_document', reviewed_by from ins;
end if; end $do$;
do $do$ begin if not exists (select 1 from public.dose_rule where indication_key = 'bacterial_infection_7to1_severe') then
with ins as (
insert into public.dose_rule (ingredient_key, ingredient_label, route, indication, population, age_min_months, age_max_months, weight_min_kg, weight_max_kg, per, mg_per_kg_low, mg_per_kg_high, fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, max_mg_per_kg_per_day, freq_en, freq_ar, note_en, note_ar, source_publisher, source_title, source_label_id, source_url, source_section, source_quote, source_retrieved, review_status, reviewed_by, reviewed_at, rule_scope, required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, indication_key, indication_en, indication_ar, condition_en, condition_ar, form_filter, strength_ratio, age_floor_assumed, weight_floor_kg, weight_floor_note, rules_version, ingredient_approved_by, ingredient_approved_at, unit_strength_mg, dose_unit, source_docs_at_approval)
select ingredient_key, ingredient_label, route, indication, population, age_min_months, age_max_months, weight_min_kg, weight_max_kg, per, 45, 70, fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, max_mg_per_kg_per_day, '45/6.4 to 70/10 mg/kg per day of the amoxicillin component, divided every 12 hours, for otitis media, sinusitis and lower respiratory tract infections', '٤٥/٦٫٤ إلى ٧٠/١٠ مجم/كجم يوميًا من مكوّن الأموكسيسيلين، مقسمة كل ١٢ ساعة، لالتهاب الأذن الوسطى والجيوب والجهاز التنفسي السفلي', 'The higher band of the same Egyptian leaflet, split out so the standard statement keeps its own number. EDA-24563 (Augmentin 457 mg/5 ml), section 4.2: "Higher dose: 45 mg/6.4mg/kg/day to 70 mg/10 mg/kg/day given as two divided doses may be considered for some infections (such as otitis media, sinusitis and lower respiratory tract infections)." Doses are of the amoxicillin component. Rule 193 remains the standard-dose statement.', 'النشرة تذكر جرعة أعلى لبعض العداوى، وهذه القاعدة لها. القاعدة ١٩٣ تبقى للجرعة المعتادة.', 'Egyptian leaflet - AUGMENTIN 457 mg/5 ml (EDA 24563)', 'Augmentin 457 mg/5 ml powder for oral suspension - summary of product characteristics', 'EDA-24563', source_url, '4.2 Posology and method of administration', 'Higher dose: 45 mg/6.4mg/kg/day to 70 mg/10 mg/kg/day given as two divided doses may be considered for some infections (such as otitis media, sinusitis and lower respiratory tract infections).', source_retrieved, 'approved', 'Moataz Younes (WhatsApp 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); written 2026-12-08 16:18 EET on main''s direction to split the higher band out as its own statement', now(), rule_scope, required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, 'bacterial_infection_7to1_severe', 'Susceptible bacterial infection, 7:1 formulation, higher dose (otitis media, sinusitis, lower respiratory tract)', 'عدوى بكتيرية حساسة، تركيبة ٧:١، الجرعة الأعلى (التهاب الأذن الوسطى والجيوب والجهاز التنفسي السفلي)', condition_en, condition_ar, form_filter, strength_ratio, age_floor_assumed, weight_floor_kg, weight_floor_note, rules_version, ingredient_approved_by, ingredient_approved_at, unit_strength_mg, dose_unit, source_docs_at_approval
  from public.dose_rule where id = 193
returning id, source_publisher, source_title, source_label_id, source_section, source_quote, reviewed_by
)
insert into public.dose_rule_source (rule_id, publisher, product_title, setid, section, quote, agrees, source_type, recorded_by)
select id, source_publisher, source_title, source_label_id, source_section, source_quote, true, 'leaflet_document', reviewed_by from ins;
end if; end $do$;
do $do$ begin if not exists (select 1 from public.dose_rule where indication_key = 'bacterial_infection_4to1_severe') then
with ins as (
insert into public.dose_rule (ingredient_key, ingredient_label, route, indication, population, age_min_months, age_max_months, weight_min_kg, weight_max_kg, per, mg_per_kg_low, mg_per_kg_high, fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, max_mg_per_kg_per_day, freq_en, freq_ar, note_en, note_ar, source_publisher, source_title, source_label_id, source_url, source_section, source_quote, source_retrieved, review_status, reviewed_by, reviewed_at, rule_scope, required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, indication_key, indication_en, indication_ar, condition_en, condition_ar, form_filter, strength_ratio, age_floor_assumed, weight_floor_kg, weight_floor_note, rules_version, ingredient_approved_by, ingredient_approved_at, unit_strength_mg, dose_unit, source_docs_at_approval)
select ingredient_key, ingredient_label, route, indication, population, age_min_months, age_max_months, weight_min_kg, weight_max_kg, per, 40, 60, fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, max_mg_per_kg_per_day, '40/10 to 60/15 mg/kg per day of the amoxicillin component, divided every 8 hours (higher dose)', '٤٠/١٠ إلى ٦٠/١٥ مجم/كجم يوميًا من مكوّن الأموكسيسيلين، مقسمة كل ٨ ساعات (الجرعة الأعلى)', 'The higher band of the same Egyptian leaflet, split out so the standard statement keeps its own number. EDA-18398 (Augmentin 312.5 mg/5 ml), section 4.2: "Higher dose: 40 mg/10 mg/kg/day to 60 mg/15 mg/kg/day given in three divided doses." Doses are of the amoxicillin component. Rule 194 remains the standard-dose statement.', 'النشرة تذكر جرعة أعلى، وهذه القاعدة لها. القاعدة ١٩٤ تبقى للجرعة المعتادة.', 'Egyptian leaflet - AUGMENTIN 312.5 mg/5 ml (EDA 18398)', 'Augmentin 312.5 mg/5 ml powder for oral suspension - summary of product characteristics', 'EDA-18398', source_url, '4.2 Posology and method of administration', 'Higher dose: 40 mg/10 mg/kg/day to 60 mg/15 mg/kg/day given in three divided doses.', source_retrieved, 'approved', 'Moataz Younes (WhatsApp 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); written 2026-12-08 16:18 EET on main''s direction to split the higher band out as its own statement', now(), rule_scope, required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, 'bacterial_infection_4to1_severe', 'Susceptible bacterial infection, 4:1 formulation, higher dose', 'عدوى بكتيرية حساسة، تركيبة ٤:١، الجرعة الأعلى', condition_en, condition_ar, form_filter, strength_ratio, age_floor_assumed, weight_floor_kg, weight_floor_note, rules_version, ingredient_approved_by, ingredient_approved_at, unit_strength_mg, dose_unit, source_docs_at_approval
  from public.dose_rule where id = 194
returning id, source_publisher, source_title, source_label_id, source_section, source_quote, reviewed_by
)
insert into public.dose_rule_source (rule_id, publisher, product_title, setid, section, quote, agrees, source_type, recorded_by)
select id, source_publisher, source_title, source_label_id, source_section, source_quote, true, 'leaflet_document', reviewed_by from ins;
end if; end $do$;
commit;

select id, ingredient_key, indication_key,
       coalesce(mg_per_kg_low::text,'')||'-'||coalesce(mg_per_kg_high::text,''),
       coalesce(fixed_mg_low::text,'')||'-'||coalesce(fixed_mg_high::text,''),
       coalesce(unit_strength_mg::text,'null'), review_status, source_docs_at_approval
  from public.dose_rule
 where indication_key in ('bacterial_infection_severe','duodenal_ulcer_poorly_responsive',
                          'bacterial_infection_7to1_severe','bacterial_infection_4to1_severe')
 order by id;

select ingredient_key, rule_count, approved_count
  from public.dose_approval_public
 where ingredient_key in ('cephalexin','omeprazole','amoxicillin_clavulanate') order by 1;

select public.dose_check_approval_record();

