-- dose-0133: three things the leaflet index unblocked.
--
-- 1. Rule 390, risperidone 1 mg/mL oral solution. Row 3279 (Schizoperdal syrup) is stored as a
--    liquid and that is correct: EDA-25854 is "Schizoperdal ... Syrup ... Risperidone 1 mg / 1 ml".
--    There was no risperidone liquid rule at all; rules 279 and 280 are oral_solid only. The syrup
--    leaflet's own dosing section states: "Patients should start with 2 mg/day Schizoperdal. The
--    dosage may be increased on the second day to 4 mg ... Most patients will benefit from daily
--    doses between 4 and 6 mg. ... Doses above 10 mg/day have not demonstrated superior efficacy".
--    The rule carries the same 2 to 6 mg a day as the tablet rules, so the liquid card says what the
--    tablet card says.
--
-- 2. Row 78937, Rani-F 20 mg sachet. The folder holds EDA-34553-Rani-F 0.020 GM-SACHET, which opens
--    with an adoption note: no leaflet of Rani-F itself was found, and the text is the Olgafam
--    leaflet, same active substance, strength and dosage form, "adopted for this registration by the
--    owner's order". Composition: famotidine 20 mg effervescent powder per 5 g sachet. Under the
--    owner's adoption reading this is the registered documentation for the pack, so the row is
--    written against rule 335 (famotidine 20 mg once a day, oral solid). The note below records that
--    the text is the adopted Olgafam leaflet and that no Rani-F leaflet exists; it is never presented
--    as the Rani-F leaflet itself.
--
-- 3. Row 3279, Schizoperdal syrup: ingredient row risperidone 1 mg per 1 mL, concentration 1 mg/mL,
--    switched on against rule 390.
--
-- Owner authority: standing delegation, WhatsApp wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0
-- RjQ3NDk1NzUxQzkA, "اكتب واعتمد مباشرة", 2026-12-08 08:35:48 EET.

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population,
  age_min_months, age_max_months, per, fixed_mg_low, fixed_mg_high, interval_hours,
  max_doses_per_day, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved,
  review_status, reviewed_by, reviewed_at, rule_scope, required_ingredient_count, dose_basis,
  doses_per_day_min, doses_per_day_max, indication_key, indication_en, indication_ar,
  form_filter, rules_version, dose_unit)
values (390, 'risperidone', 'Risperidone', 'oral', 'adult',
  216, null, 'day', 2, 6, 24,
  1, 6,
  '2 mg once a day to start, then 4 to 6 mg once a day',
  '٢ مجم مرة واحدة يوميًا للبداية، ثم ٤ إلى ٦ مجم مرة واحدة يوميًا',
  'The oral solution rule for risperidone, the same numbers as the tablet rules 279 and 280. Schizoperdal 1 mg/mL syrup (EDA 25854) states a start of 2 mg/day, titration to 4 mg on the second day, most patients benefiting from 4 to 6 mg daily, and that doses above 10 mg/day show no superior efficacy. The syrup is 1 mg/mL, so the app prints the volume directly in mL.',
  'قاعدة ريسيريدون للشراب، بنفس أرقام قاعدتي الأقراص ٢٧٩ و٢٨٠. شيزوبيردال ١ مجم/مل شراب (هيئة الدواء ٢٥٨٥٤) يبدأ بـ٢ مجم يوميًا ثم ٤ مجم في اليوم الثاني، وأغلب المرضى يستفيدون من ٤ إلى ٦ مجم يوميًا، والجرعات فوق ١٠ مجم يوميًا لا تزيد الفعالية. تركيز الشراب ١ مجم/مل فيطبع التطبيق الحجم بالمل مباشرة.',
  'Egyptian leaflet - Schizoperdal 1 mg/mL syrup (EDA 25854)',
  'Schizoperdal syrup, risperidone 1 mg/mL, Delta Grand Pharma',
  '4.2 Posology and method of administration - adults, schizophrenia',
  'Patients should start with 2 mg/day Schizoperdal. The dosage may be increased on the second day to 4 mg ... Most patients will benefit from daily doses between 4 and 6 mg.',
  '2026-12-08',
  'pending',
  'Moataz Younes (WhatsApp 2026-12-08 08:35:48 EET); single documented label exception - Schizoperdal 1 mg/mL syrup (EDA 25854)',
  '2026-12-08T11:55:00+00:00',
  'single', 1, 'day', 1, 1,
  'schizophrenia_liquid', 'Schizophrenia, oral solution', 'الفصام، محلول فموي',
  'oral_liquid', 3, 'mg');

insert into public.dose_rule_source (rule_id, publisher, product_title, setid, section, quote, dose_summary, agrees, recorded_by) values
 (390, 'Egyptian leaflet - Schizoperdal 1 mg/mL syrup (EDA 25854)',
  'Schizoperdal syrup, risperidone 1 mg/mL, Delta Grand Pharma, EDA 25854', 'eda:25854',
  '4.2 Posology and method of administration - adults, schizophrenia',
  'Patients should start with 2 mg/day Schizoperdal. The dosage may be increased on the second day to 4 mg. Subsequently, the dosage can be maintained unchanged, or further individualised, if needed. Most patients will benefit from daily doses between 4 and 6 mg.',
  'start 2 mg/day, usual 4 to 6 mg/day, once daily; syrup is 1 mg/mL', true,
  'agent: risperidone oral solution rule 390');

update public.dose_rule set review_status = 'approved' where id = 390;

insert into public.product_ingredients (product_id, position, ingredient_en, ingredient_ar, strength_value, strength_unit, per_amount, origin)
select v.* from (values
 (3279, 1, 'Risperidone', null, '1', 'mg', '1 ml', 'leaflet composition line'),
 (78937, 1, 'Famotidine', null, '20', 'mg', 'sachet', 'adopted leaflet composition line')
) as v(product_id, position, ingredient_en, ingredient_ar, strength_value, strength_unit, per_amount, origin)
where not exists (select 1 from public.product_ingredients pi where pi.product_id = v.product_id);

update public.dose_product_map
   set ingredient_count = 1, is_combo = false, per_amount_text = '1 ml',
       concentration_mg_per_ml = 1.0, rule_applies = true,
       form_note = 'Risperidone 1 mg per 1 mL oral solution (Schizoperdal syrup, EDA-25854). The stored liquid form is correct; the row was waiting on a liquid rule, which is now rule 390.'
 where product_id = 3279;

update public.dose_product_map
   set ingredient_count = 1, is_combo = false, per_amount_text = 'sachet',
       strength_mg_per_unit = 20, form_class = 'solid', rule_applies = true,
       form_note = 'Famotidine 20 mg effervescent powder per 5 g sachet, taken once daily (rule 335). The text is the ADOPTED Olgafam leaflet in EDA-34553: no Rani-F leaflet of its own exists, and the adoption note states the Olgafam text was adopted for this registration by the owner order. This is not the Rani-F leaflet itself.'
 where product_id = 78937;

select id, ingredient_key, form_filter, fixed_mg_low, fixed_mg_high, interval_hours, review_status, rules_version from public.dose_rule where id = 390;
select product_id, rule_key, ingredient_count, is_combo, rule_applies, concentration_mg_per_ml, strength_mg_per_unit, form_class from public.dose_product_map where product_id in (3279, 78937) order by product_id;
select product_id, position, ingredient_en, strength_value, strength_unit, per_amount from public.product_ingredients where product_id in (3279, 78937) order by product_id, position;
