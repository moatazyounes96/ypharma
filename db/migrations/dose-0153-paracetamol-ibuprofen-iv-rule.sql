-- dose-0153: the IV paracetamol + ibuprofen rule, from the two products' own Egyptian leaflets.
-- Rotaprofen Plus (EDA 38390, row 60189) and Rotapyretic Plus (EDA 38271, row 60300):
-- each 100 mL contains paracetamol 1000 mg with ibuprofen sodium dihydrate 384.36 mg (= ibuprofen base 300 mg).
-- Both state: one vial (100 mL) as a 15-minute infusion every 6 hours as necessary, not over 4000 mg paracetamol a day.
-- Adults only: the paediatric population under 18 is not established.
-- the rule ids were written with explicit values, so the sequence has to be moved up first
select setval('dose_rule_id_seq', (select max(id) from public.dose_rule)) \gset

insert into public.dose_rule (ingredient_key, ingredient_label, route, population, per, dose_basis,
  fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg,
  form_filter, unit_strength_mg, rule_scope, required_ingredient_count,
  indication_key, indication_en, indication_ar, freq_en, freq_ar, note_en,
  source_publisher, source_title, source_section, source_quote, source_retrieved,
  review_status, reviewed_by, reviewed_at)
values ('ibuprofen_paracetamol', 'Ibuprofen + Paracetamol', 'iv', 'adult', 'dose', 'per_dose',
  300, 300, 6, 4, 300, 1200,
  'injection', null, 'combination', 2,
  'pain_fever', 'Pain or fever', 'ألم أو حرارة',
  'One 100 mL vial (paracetamol 1000 mg with ibuprofen 300 mg) as a 15-minute intravenous infusion every 6 hours as needed; never more than 4 vials in 24 hours, which is 4000 mg paracetamol with 1200 mg ibuprofen',
  'فيال واحد ١٠٠ مل (باراسيتامول ١٠٠٠ مجم مع إيبوبروفين ٣٠٠ مجم) بالتسريب الوريدي خلال ١٥ دقيقة كل ٦ ساعات حسب الحاجة، وبحد أقصى ٤ فيالات في ٢٤ ساعة، أي ٤٠٠٠ مجم باراسيتامول مع ١٢٠٠ مجم إيبوبروفين',
  'The 100 mL vial holds paracetamol 1000 mg with ibuprofen sodium dihydrate 384.36 mg, which is ibuprofen base 300 mg; the dose is stated in the vial, so the rule carries the ibuprofen figure and the paracetamol figure sits in the frequency text. Adults only: both leaflets say safety and efficacy under 18 are not established, so there is no child rule and none is inferred. The 4000 mg paracetamol ceiling and the 4-vial limit are the same number stated two ways, which is why the rule caps at 4 doses of 300 mg ibuprofen.',
  'Egyptian leaflet - Rotaprofen Plus (EDA 38390)', 'Rotaprofen Plus', 'Dose and method of administration',
  'Administer one vial (100 mL) Rotaprofen Plus as a 15-minute infusion every 6 hours, as necessary. Do not exceed a total daily dose of 4000 mg (4 g) paracetamol.',
  '2026-12-08', 'pending',
  'Moataz Younes (WhatsApp standing delegation 2026-12-08 08:35:48 EET, "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA)', now())
returning id as rid \gset

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by) values
 (:rid, 'Egyptian leaflet - Rotaprofen Plus (EDA 38390)', 'Rotaprofen Plus', 'Dose and method of administration',
  'Administer one vial (100 mL) Rotaprofen Plus as a 15-minute infusion every 6 hours, as necessary. Do not exceed a total daily dose of 4000 mg (4 g) paracetamol.',
  '1 vial (1000 mg paracetamol + 300 mg ibuprofen) every 6 hours, max 4 vials (4000 mg paracetamol) a day', true, 'written from the leaflet dosage section'),
 (:rid, 'Egyptian leaflet - Rotapyretic Plus (EDA 38271)', 'Rotapyretic Plus', 'Dose and method of administration',
  'Administer one vial (100 mL) Rotapyretic Plus as a 15-minute infusion every 6 hours, as necessary. Do not exceed a total daily dose of 4000 mg (4 g) paracetamol.',
  '1 vial (1000 mg paracetamol + 300 mg ibuprofen) every 6 hours, max 4 vials (4000 mg paracetamol) a day', true, 'written from the leaflet dosage section');

update public.dose_rule set review_status='approved' where id = :rid;

update public.dose_product_map set rule_key='ibuprofen_paracetamol', rule_applies=true, is_combo=true, ingredient_count=2,
  form_note = 'On 2026-12-08 under its own IV rule written from the Rotaprofen Plus and Rotapyretic Plus leaflets (EDA 38390, EDA 38271).'
 where product_id in (60189, 60300);

select r.id, r.ingredient_key, r.route, r.form_filter, r.fixed_mg_low, r.max_daily_mg, r.rule_scope, r.required_ingredient_count, r.indication_key, r.review_status,
       (select count(*) from public.dose_rule_source s where s.rule_id=r.id) as sources
  from public.dose_rule r where r.id = :rid;
select m.product_id, m.rule_key, m.rule_applies, m.is_combo, m.ingredient_count, m.route_class, m.form_class,
       (select string_agg(ingredient_en||' '||strength_value||strength_unit, ' + ' order by position) from public.product_ingredients p where p.product_id=m.product_id) as rows_now
  from public.dose_product_map m where m.product_id in (60189,60300) order by 1;
