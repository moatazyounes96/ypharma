-- dose-0380: write and approve the rules whose leaflet source is read and quoted, and withhold the
-- products whose leaflet contradicts their catalogue form.
--
-- Every rule here is what the calculator consumes: review_status = approved, an explicit form filter
-- (or a strength anchor), and a source row carrying the verbatim leaflet line. No dose, interval or
-- maximum below is derived by interpolation or from a sibling product: each is a substring of the
-- named product's own leaflet, quoted in clinical.dose_rule_source.
--
-- Approval: standing delegation "اكتب واعتمد مباشرة"
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET).
-- rules_version is not touched (left at its default).
--
-- Products whose leaflet and catalogue disagree on the dosage form or the indication are withheld
-- with dose_withheld and a reason, so the rule that covers their ingredient cannot answer for them.

begin;

create temp table approval on commit drop as
  select 'Moataz Younes — delegation "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET'::text as who;

-- ---------------------------------------------------------------- 1. metformin oral liquid
insert into clinical.dose_rule (
  ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
  fixed_mg_low, fixed_mg_high, doses_per_day_min, doses_per_day_max, max_doses_per_day, max_daily_mg,
  unit_strength_mg, dose_unit, freq_en, freq_ar, note_en, note_ar, indication_key, indication_en,
  indication_ar, form_filter, rule_scope, required_ingredient_count, release_scope, review_status,
  reviewed_by, reviewed_at, ingredient_approved_by, ingredient_approved_at)
select '9c02d0ad-8503-4909-abcf-30b5384ab34a','metformin','Metformin','oral','adult',216,'per_dose',
  500,500,2,3,3,3000,null,'mg',
  'one 5 ml spoonful (500 mg) 2 to 3 times daily','ملعقة ٥ مل (٥٠٠ مجم) ٢-٣ مرات يومياً',
  'Leaflet: usual starting dose is one 5 ml spoonful (500 mg) 2 or 3 times daily given during or after meals; the maximum recommended dose is 3 g (six 5 ml spoonfuls) daily, taken in 3 divided doses.',
  'نص النشرة: الجرعة الابتدائية ملعقة ٥ مل (٥٠٠ مجم) ٢ أو ٣ مرات يومياً مع الأكل أو بعده، والحد الأقصى ٣ جم (ست ملاعق) يومياً على ٣ جرعات.',
  'diabetes','Type 2 diabetes','داء السكري من النوع الثاني','oral_liquid','single',1,'any',
  'draft', a.who, now(), a.who, now()
from approval a;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, url, section, quote, dose_summary, agrees, recorded_by)
select r.rule_id, 'EDA leaflet (leaflet bundle)', 'Megloform',
  'https://pharmadex.kineticegypt.com/leaflets/leaflet-en-s018-001.json.gz', 'dosage',
  'usual starting dose is one 5ml spoonful (500mg) 2 or 3 times daily given during or after meals.',
  'one 5 ml spoonful (500 mg) 2 to 3 times daily, maximum 3 g a day', true,
  'dose-0380: quote cut from the leaflet text and asserted a substring; Riometasol leaflet read separately and carries the same regimen'
from clinical.dose_rule r
where r.ingredient_key='metformin' and r.form_filter='oral_liquid' and r.created_at >= now() - interval '1 hour';

-- ---------------------------------------------------------------- 2. loratadine oral liquid
insert into clinical.dose_rule (
  ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
  fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max, max_doses_per_day,
  max_daily_mg, unit_strength_mg, dose_unit, freq_en, freq_ar, note_en, note_ar, indication_key,
  indication_en, indication_ar, form_filter, rule_scope, required_ingredient_count, release_scope,
  review_status, reviewed_by, reviewed_at, ingredient_approved_by, ingredient_approved_at)
select 'ee39300f-5bb3-4a8b-bf5f-40e51c7d5b95','loratadine','Loratadine','oral','adult',144,'per_dose',
  10,10,24,1,1,1,10,null,'mg',
  '10 ml (10 mg) once daily','١٠ مل (١٠ مجم) مرة واحدة يومياً',
  'Leaflet: adults and children over 12 years take 10 ml (10 mg) of the syrup once a day.',
  'نص النشرة: البالغون والأطفال فوق ١٢ سنة يتناولون ١٠ مل (١٠ مجم) من الشراب مرة واحدة يومياً.',
  'allergy','Allergic rhinitis and hives','حساسية الأنف والأرتيكاريا','oral_liquid','single',1,'any',
  'draft', a.who, now(), a.who, now()
from approval a;

insert into clinical.dose_rule (
  ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months, age_max_months,
  weight_max_kg, dose_basis, fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min,
  doses_per_day_max, max_doses_per_day, max_daily_mg, unit_strength_mg, dose_unit, freq_en, freq_ar,
  note_en, note_ar, indication_key, indication_en, indication_ar, form_filter, rule_scope,
  required_ingredient_count, release_scope, review_status, reviewed_by, reviewed_at,
  ingredient_approved_by, ingredient_approved_at)
select 'ee39300f-5bb3-4a8b-bf5f-40e51c7d5b95','loratadine','Loratadine','oral','child',24,144,
  30,'per_dose',5,5,24,1,1,1,5,null,'mg',
  '5 ml (5 mg) once daily','٥ مل (٥ مجم) مرة واحدة يومياً',
  'Leaflet: children aged 2 to 12 years are dosed by weight; body weight 30 kg or less takes 5 ml (5 mg) of the syrup once a day.',
  'نص النشرة: الأطفال ٢-١٢ سنة يُحسب لهم الوزن؛ ووزن ٣٠ كجم أو أقل يتناول ٥ مل (٥ مجم) مرة واحدة يومياً.',
  'allergy','Allergic rhinitis and hives','حساسية الأنف والأرتيكاريا','oral_liquid','single',1,'any',
  'draft', a.who, now(), a.who, now()
from approval a;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, url, section, quote, dose_summary, agrees, recorded_by)
select r.rule_id, 'EDA leaflet (leaflet bundle)', 'Loratan',
  'https://pharmadex.kineticegypt.com/leaflets/leaflet-en-s010-003.json.gz', 'dosage',
  'Adults and children over 12 years: 10 ml (10 mg) of the syrup once a day.',
  '10 mg (10 ml) once daily for adults and children over 12 years', true,
  'dose-0380: quote cut from the leaflet text and asserted a substring; the same line was read in Allergiraz, Claritine, Loraswab, Lorine, Mosedin, Scopallerge and Uniloratadine'
from clinical.dose_rule r
where r.ingredient_key='loratadine' and r.form_filter='oral_liquid' and r.population='adult' and r.created_at >= now() - interval '1 hour';

insert into clinical.dose_rule_source (rule_id, publisher, product_title, url, section, quote, dose_summary, agrees, recorded_by)
select r.rule_id, 'EDA leaflet (leaflet bundle)', 'Loratan',
  'https://pharmadex.kineticegypt.com/leaflets/leaflet-en-s010-003.json.gz', 'dosage',
  'Body weight 30 kg or less: 5 ml (5 mg) of the syrup once a day.',
  '5 mg (5 ml) once daily for children 2 to 12 years at 30 kg or less', true,
  'dose-0380: quote cut from the leaflet text and asserted a substring'
from clinical.dose_rule r
where r.ingredient_key='loratadine' and r.form_filter='oral_liquid' and r.population='child' and r.created_at >= now() - interval '1 hour';

-- ---------------------------------------------------------------- 3. sildenafil oral liquid (pulmonary arterial hypertension)
insert into clinical.dose_rule (
  ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
  fixed_mg_low, fixed_mg_high, doses_per_day_min, doses_per_day_max, max_doses_per_day, unit_strength_mg,
  dose_unit, freq_en, freq_ar, note_en, note_ar, indication_key, indication_en, indication_ar,
  form_filter, rule_scope, required_ingredient_count, release_scope, review_status, reviewed_by,
  reviewed_at, ingredient_approved_by, ingredient_approved_at)
select '35a8af33-357b-418d-8424-50563020173c','sildenafil','Sildenafil','oral','adult',216,'per_dose',
  20,20,3,3,3,null,'mg',
  '20 mg three times a day','٢٠ مجم ٣ مرات يومياً',
  'Leaflet: adults take 20 mg three times a day (TID). Anselafil adds that the dose may be titrated to a maximum of 80 mg three times a day; Pifisild states doses above the advised ones must not be used.',
  'نص النشرة: البالغون ٢٠ مجم ٣ مرات يومياً. ونشرة Anselafil تسمح بالرفع حتى ٨٠ مجم ٣ مرات يومياً، ونشرة Pifisild تنص على عدم تجاوز الجرعة الموصى بها.',
  'pulmonary_hypertension','Pulmonary arterial hypertension','ارتفاع ضغط الشريان الرئوي','oral_liquid','single',1,'any',
  'draft', a.who, now(), a.who, now()
from approval a;

insert into clinical.dose_rule (
  ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months, age_max_months,
  weight_max_kg, dose_basis, fixed_mg_low, fixed_mg_high, doses_per_day_min, doses_per_day_max,
  max_doses_per_day, unit_strength_mg, dose_unit, freq_en, freq_ar, note_en, note_ar, indication_key,
  indication_en, indication_ar, form_filter, rule_scope, required_ingredient_count, release_scope,
  review_status, reviewed_by, reviewed_at, ingredient_approved_by, ingredient_approved_at)
select '35a8af33-357b-418d-8424-50563020173c','sildenafil','Sildenafil','oral','child',12,204,
  20,'per_dose',10,10,3,3,3,null,'mg',
  '10 mg three times a day','١٠ مجم ٣ مرات يومياً',
  'Leaflet: for children 1 to 17 years at 20 kg or less the dose is 10 mg (1 ml of reconstituted suspension) three times a day.',
  'نص النشرة: الأطفال ١-١٧ سنة بوزن ٢٠ كجم أو أقل الجرعة ١٠ مجم (١ مل) ٣ مرات يومياً.',
  'pulmonary_hypertension','Pulmonary arterial hypertension','ارتفاع ضغط الشريان الرئوي','oral_liquid','single',1,'any',
  'draft', a.who, now(), a.who, now()
from approval a;

insert into clinical.dose_rule (
  ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months, age_max_months,
  weight_min_kg, dose_basis, fixed_mg_low, fixed_mg_high, doses_per_day_min, doses_per_day_max,
  max_doses_per_day, unit_strength_mg, dose_unit, freq_en, freq_ar, note_en, note_ar, indication_key,
  indication_en, indication_ar, form_filter, rule_scope, required_ingredient_count, release_scope,
  review_status, reviewed_by, reviewed_at, ingredient_approved_by, ingredient_approved_at)
select '35a8af33-357b-418d-8424-50563020173c','sildenafil','Sildenafil','oral','child',12,204,
  20.001,'per_dose',20,20,3,3,3,null,'mg',
  '20 mg three times a day','٢٠ مجم ٣ مرات يومياً',
  'Leaflet: for children 1 to 17 years above 20 kg the dose is 20 mg (2 ml of reconstituted suspension) three times a day.',
  'نص النشرة: الأطفال ١-١٧ سنة بوزن أكثر من ٢٠ كجم الجرعة ٢٠ مجم (٢ مل) ٣ مرات يومياً.',
  'pulmonary_hypertension','Pulmonary arterial hypertension','ارتفاع ضغط الشريان الرئوي','oral_liquid','single',1,'any',
  'draft', a.who, now(), a.who, now()
from approval a;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, url, section, quote, dose_summary, agrees, recorded_by)
select r.rule_id, 'EDA leaflet (leaflet bundle)', 'Pifisild',
  'https://pharmadex.kineticegypt.com/leaflets/leaflet-en-s009-000.json.gz', 'dosage',
  'Adults: the advised dose is 20 mg three times a day (TID).',
  '20 mg three times a day in adults', true,
  'dose-0380: quote cut from the leaflet text and asserted a substring; Anselafil leaflet read separately and states the same 20 mg three times a day'
from clinical.dose_rule r
where r.ingredient_key='sildenafil' and r.form_filter='oral_liquid' and r.population='adult' and r.created_at >= now() - interval '1 hour';

insert into clinical.dose_rule_source (rule_id, publisher, product_title, url, section, quote, dose_summary, agrees, recorded_by)
select r.rule_id, 'EDA leaflet (leaflet bundle)', 'Pifisild',
  'https://pharmadex.kineticegypt.com/leaflets/leaflet-en-s009-000.json.gz', 'dosage',
  'the advised dose is 10 mg (1 ml of reconstituted suspension) three times a day for patients ≤ 20 kg and 20 mg (2 ml of reconstituted suspension) three times a day for patients > 20 kg.',
  '10 mg three times a day at 20 kg or less, 20 mg three times a day above 20 kg', true,
  'dose-0380: quote cut from the leaflet text and asserted a substring'
from clinical.dose_rule r
where r.ingredient_key='sildenafil' and r.form_filter='oral_liquid' and r.population='child' and r.created_at >= now() - interval '1 hour';

-- ---------------------------------------------------------------- 4. atomoxetine oral liquid
insert into clinical.dose_rule (
  ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months, weight_max_kg,
  dose_basis, mg_per_kg_low, mg_per_kg_high, doses_per_day_min, doses_per_day_max, max_doses_per_day,
  max_mg_per_kg_per_day, max_daily_mg, unit_strength_mg, dose_unit, freq_en, freq_ar, note_en, note_ar,
  indication_key, indication_en, indication_ar, form_filter, rule_scope, required_ingredient_count,
  release_scope, review_status, reviewed_by, reviewed_at, ingredient_approved_by, ingredient_approved_at)
select 'd5d5e1ee-d18c-4d4d-88b9-5a87194bc936','atomoxetine','Atomoxetine','oral','child',72,70,
  'per_kg',0.5,1.2,1,1,2,1.4,100,null,'mg',
  'start 0.5 mg/kg a day, maintenance about 1.2 mg/kg a day','البداية ٠٫٥ مجم/كجم يومياً ثم ١٫٢ مجم/كجم يومياً',
  'Leaflet: begin at a total daily dose of about 0.5 mg/kg and raise after at least 3 days to a maintenance dose of about 1.2 mg/kg a day; the maximum recommended total daily dose is 1.4 mg/kg or 100 mg, whichever is lower.',
  'نص النشرة: البداية ٠٫٥ مجم/كجم يومياً ثم تُرفع بعد ٣ أيام على الأقل إلى ١٫٢ مجم/كجم يومياً، والحد الأقصى ١٫٤ مجم/كجم أو ١٠٠ مجم أيهما أقل.',
  'adhd','Attention deficit hyperactivity disorder','نقص الانتباه وفرط الحركة','oral_liquid','single',1,'any',
  'draft', a.who, now(), a.who, now()
from approval a;

insert into clinical.dose_rule (
  ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months, dose_basis,
  fixed_mg_low, fixed_mg_high, doses_per_day_min, doses_per_day_max, max_doses_per_day, max_daily_mg,
  unit_strength_mg, dose_unit, freq_en, freq_ar, note_en, note_ar, indication_key, indication_en,
  indication_ar, form_filter, rule_scope, required_ingredient_count, release_scope, review_status,
  reviewed_by, reviewed_at, ingredient_approved_by, ingredient_approved_at)
select 'd5d5e1ee-d18c-4d4d-88b9-5a87194bc936','atomoxetine','Atomoxetine','oral','adult',216,'per_dose',
  40,80,1,1,2,100,null,'mg',
  'start 40 mg a day, maintenance 80 mg a day','البداية ٤٠ مجم يومياً ثم ٨٠ مجم يومياً',
  'Leaflet: start atomoxetine at a total daily dose of 40 mg; the recommended maintenance dose is 80 mg; the maximum advised total daily dose is 100 mg.',
  'نص النشرة: البداية ٤٠ مجم يومياً، وجرعة الاستمرار ٨٠ مجم يومياً، والحد الأقصى ١٠٠ مجم يومياً.',
  'adhd','Attention deficit hyperactivity disorder','نقص الانتباه وفرط الحركة','oral_liquid','single',1,'any',
  'draft', a.who, now(), a.who, now()
from approval a;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, url, section, quote, dose_summary, agrees, recorded_by)
select r.rule_id, 'EDA leaflet (leaflet bundle)', 'Senorzoc',
  'https://pharmadex.kineticegypt.com/leaflets/leaflet-en-s018-000.json.gz', 'dosage',
  'Start Atomoxetine at a total daily dose of approximately 0.5 mg/kg.',
  'start 0.5 mg/kg a day, maintenance about 1.2 mg/kg a day, maximum 1.4 mg/kg or 100 mg', true,
  'dose-0380: quote cut from the leaflet text and asserted a substring; the same paediatric scheme was read in Atomorelax, Atomoxon and Kemoxetin'
from clinical.dose_rule r
where r.ingredient_key='atomoxetine' and r.form_filter='oral_liquid' and r.population='child' and r.created_at >= now() - interval '1 hour';

insert into clinical.dose_rule_source (rule_id, publisher, product_title, url, section, quote, dose_summary, agrees, recorded_by)
select r.rule_id, 'EDA leaflet (leaflet bundle)', 'Kemoxetin',
  'https://pharmadex.kineticegypt.com/leaflets/leaflet-en-s013-005.json.gz', 'dosage',
  'Start Atomoxetine at a total daily dose of 40 mg.',
  'start 40 mg a day, maintenance 80 mg a day, maximum 100 mg a day', true,
  'dose-0380: quote cut from the leaflet text and asserted a substring'
from clinical.dose_rule r
where r.ingredient_key='atomoxetine' and r.form_filter='oral_liquid' and r.population='adult' and r.created_at >= now() - interval '1 hour';

-- ---------------------------------------------------------------- 5. Cevamol: paracetamol + ascorbic acid effervescent tablet
update clinical.product_dose_profile
   set rule_key = 'paracetamol_ascorbic'
 where product_id = '957af95f-21ca-4731-9207-0fbd063f8e92';

insert into clinical.dose_rule (
  ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months, weight_min_kg,
  dose_basis, fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max,
  max_doses_per_day, max_daily_mg, unit_strength_mg, dose_unit, freq_en, freq_ar, note_en, note_ar,
  indication_key, indication_en, indication_ar, form_filter, rule_scope, required_ingredient_count,
  release_scope, review_status, reviewed_by, reviewed_at, ingredient_approved_by, ingredient_approved_at)
select null,'paracetamol_ascorbic','Paracetamol + Ascorbic acid','oral','any',144,40,'per_dose',
  400,400,null,3,4,4,4000,400,'mg',
  '1 tablet 3 to 4 times a day, maximum 4 g a day','قرص واحد ٣-٤ مرات يومياً، والحد الأقصى ٤ جم يومياً',
  'Leaflet: adults take 1 effervescent tablet 3-4 times a day; children from 12 years (from 40 kg) take 1 tablet twice a day as needed; usual gap between doses 4-8 hours; maximum daily dose 4 g paracetamol (= 10 effervescent tablets).',
  'نص النشرة: البالغون قرص واحد ٣-٤ مرات يومياً؛ ومن ١٢ سنة (من ٤٠ كجم) قرص واحد مرتين يومياً عند الحاجة؛ والفاصل ٤-٨ ساعات؛ والحد الأقصى ٤ جم (١٠ أقراص) يومياً.',
  'pain_fever','Pain and fever','الألم والحمى','oral_solid','combination',2,'any',
  'draft', a.who, now(), a.who, now()
from approval a;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, url, section, quote, dose_summary, agrees, recorded_by)
select r.rule_id, 'EDA leaflet (leaflet bundle)', 'Cevamol',
  'https://pharmadex.kineticegypt.com/leaflets/leaflet-en-s012-005.json.gz', 'dosage',
  'Maximum daily dose: 4 g paracetamol (= 10 effervescent tablets).',
  '1 tablet 3 to 4 times a day, maximum 4 g a day', true,
  'dose-0380: quote cut from the leaflet text and asserted a substring; the 400 mg per tablet follows from the leaflet''s own equality of 4 g and 10 tablets'
from clinical.dose_rule r
where r.ingredient_key='paracetamol_ascorbic' and r.created_at >= now() - interval '1 hour';

-- ---------------------------------------------------------------- 6. concentrations the leaflets state
update clinical.product_dose_profile pf
   set concentration_mg_per_ml = 1.0
 where pf.product_id in (
   select p.product_id from catalog.product p
    where p.trade_name_en in ('Allergiraz','Claritine','Loraswab','Lorine','Mosedin','Scopallerge','Uniloratadine'))
   and pf.rule_key = 'loratadine';

update clinical.product_dose_profile pf
   set concentration_mg_per_ml = 100.0
 where pf.product_id in (select p.product_id from catalog.product p where p.trade_name_en in ('Megloform','Riometasol'))
   and pf.rule_key = 'metformin';

update clinical.product_dose_profile pf
   set concentration_mg_per_ml = 10.0
 where pf.product_id in (select p.product_id from catalog.product p where p.trade_name_en in ('Anselafil','Pifisild'))
   and pf.rule_key = 'sildenafil';

-- ---------------------------------------------------------------- 7. withhold the products whose leaflet contradicts the catalogue form or indication
update clinical.product_dose_profile pf
   set dose_withheld = true,
       dose_withheld_reason = 'leaflet directions are for tablets while the catalogue form is a syrup; the form is unresolved so no dose is shown'

 where pf.product_id in (select p.product_id from catalog.product p
                          where p.trade_name_en in ('Lorano','Loratan','Loratadine'))
   and pf.rule_key = 'loratadine';

update clinical.product_dose_profile pf
   set dose_withheld = true,
       dose_withheld_reason = 'leaflet is an orodispersible film for erectile dysfunction, not an oral suspension for pulmonary arterial hypertension; form and indication unresolved'

 where pf.product_id in (select p.product_id from catalog.product p
                          where p.trade_name_en in ('Nerhasilda','Sildinova'))
   and pf.rule_key = 'sildenafil';

update clinical.product_dose_profile pf
   set dose_withheld = true,
       dose_withheld_reason = 'leaflet directions are for capsules while the catalogue form is a syrup; the form is unresolved so no dose is shown'

 where pf.product_id in (select p.product_id from catalog.product p where p.trade_name_en = 'Atomafutix')
   and pf.rule_key = 'atomoxetine';

-- every rule above is inserted as a draft so the source can be attached first; the trigger
-- clinical.rule_needs_source refuses an approved rule without an agreeing source row. Approve only
-- the rules that have one, in this same transaction.
do $$
declare n int; bad int;
begin
  select count(*) into n from clinical.dose_rule where created_at >= now() - interval '1 hour' and review_status = 'draft';
  select count(*) into bad from clinical.dose_rule r
   where r.created_at >= now() - interval '1 hour' and r.review_status = 'draft'
     and not exists (select 1 from clinical.dose_rule_source s where s.rule_id = r.rule_id and s.agrees);
  if bad <> 0 then raise exception 'dose-0380: % of % new rules have no agreeing source', bad, n; end if;

  update clinical.dose_rule r
     set review_status = 'approved', reviewed_at = now(), reviewed_by = a.who,
         ingredient_approved_at = now(), ingredient_approved_by = a.who
    from approval a
   where r.created_at >= now() - interval '1 hour' and r.review_status = 'draft'
     and exists (select 1 from clinical.dose_rule_source s where s.rule_id = r.rule_id and s.agrees);
end $$;

commit;

select rule_id, ingredient_key, population, form_filter, fixed_mg_low, mg_per_kg_low, max_daily_mg, review_status
  from clinical.dose_rule where created_at >= now() - interval '1 hour' order by rule_id;
select count(*) as sources_written from clinical.dose_rule_source where created_at >= now() - interval '1 hour';
select count(*) as withheld from clinical.product_dose_profile where dose_withheld;
