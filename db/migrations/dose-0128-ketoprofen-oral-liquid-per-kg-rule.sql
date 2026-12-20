-- dose-0128: rule 389, ketoprofen oral liquid for children, dosed by weight, so 55876 Ketoprek 5 mg/5 mL
-- stops printing nothing.
--
-- Source: Ketoprek 5 mg/5 mL oral suspension, Borg Pharmaceutical Industries, EDA 31354, leaflet
-- "Dosage & administration": "The usual dosage is 0.5 mg / kg / dose, 3 to 4 times daily, without
-- exceeding 2 mg / kg / day. The catches or dose must be spaced by a minimum interval of 4 hours.
-- Duration of treatment is usually 2 to 3 days." Indication: symptomatic treatment of febrile
-- illnesses in infants from 6 months and children up to 11 years. The dose is drawn with an oral
-- syringe graduated in kilograms, so the pack prints a weight-based instruction, not a fixed volume.
--
-- Approved on the single documented label policy in dose-0125 (owner's instruction 2026-12-08
-- 05:58:06 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FCM0IxNzhGNDM1NDc4N0EwOEYA). The rule keeps the
-- leaflet's own numbers: per-kg dose, 3 to 4 times a day, 4 hour minimum spacing, 2 mg/kg/day ceiling.

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population,
  age_min_months, age_max_months, per, fixed_mg_low, fixed_mg_high, interval_hours,
  max_doses_per_day, max_daily_mg, mg_per_kg_low, mg_per_kg_high, max_mg_per_kg_per_day,
  freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved,
  review_status, reviewed_by, reviewed_at, rule_scope, required_ingredient_count, dose_basis,
  doses_per_day_min, doses_per_day_max, indication_key, indication_en, indication_ar,
  form_filter, rules_version, dose_unit)
values (389, 'ketoprofen', 'Ketoprofen', 'oral', 'child',
  6, 132, 'dose', null, null, 4,
  4, null, 0.5, 0.5, 2,
  '0.5 mg per kg per dose, 3 to 4 times a day, at least 4 hours apart, no more than 2 mg per kg a day, for 2 to 3 days',
  '٠٫٥ مجم لكل كجم للجرعة، ٣ إلى ٤ مرات يوميًا بفاصل ٤ ساعات على الأقل، وبحد أقصى ٢ مجم لكل كجم يوميًا، لمدة ٢ إلى ٣ أيام',
  'The oral liquid rule for ketoprofen, dosed by weight. Ketoprek 5 mg/5 mL (EDA 31354) states 0.5 mg/kg per dose, 3 to 4 times a day, doses at least 4 hours apart, never more than 2 mg/kg a day, usually for 2 to 3 days, for febrile illness in infants from 6 months to children of 11 years. The pack is drawn with an oral syringe graduated in kilograms, so the app should print the weight-based dose and the volume from the 1 mg/mL concentration. The adult rules (330, 384, 385) do not apply to this pack.',
  'قاعدة كيتوبروفين للشراب، بجرعة حسب الوزن. كيتوبريك ٥ مجم/٥ مل (هيئة الدواء ٣١٣٥٤) تعطي ٠٫٥ مجم/كجم للجرعة، ٣ إلى ٤ مرات يوميًا، بفاصل ٤ ساعات على الأقل، وبحد أقصى ٢ مجم/كجم يوميًا، عادة لمدة ٢ إلى ٣ أيام، لعلاج الحمى من ٦ شهور حتى ١١ سنة. العبوة تُسحب بسرنجة مدرجة بالكيلوجرام، فيطبع التطبيق الجرعة حسب الوزن والحجم من تركيز ١ مجم/مل. قواعد البالغين (٣٣٠، ٣٨٤، ٣٨٥) لا تنطبق على هذه العبوة.',
  'Egyptian leaflet - Ketoprek 5 mg/5 mL oral suspension, Borg Pharmaceutical Industries (EDA 31354)',
  'Ketoprek 5 mg/5 mL oral suspension, Borg Pharmaceutical Industries, EDA 31354',
  'Dosage & administration',
  'The usual dosage is 0.5 mg / kg / dose, 3 to 4 times daily, without exceeding 2 mg / kg / day. The catches or dose must be spaced by a minimum interval of 4 hours. Duration of treatment is usually 2 to 3 days.',
  '2026-12-08',
  'pending', 'Moataz Younes (WhatsApp 2026-12-08 05:58:06 EET, "خد القرار المناسب للمصرين ومتربطش نفسك بقواعد مصدر او اتنين اعمل الاصح وراجع مع نتايج drugs.com ولو مظبوط اعتمد", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FCM0IxNzhGNDM1NDc4N0EwOEYA); single documented label exception: this rule rests on the Egyptian leaflet for Ketoprek 5 mg/5 mL (EDA 31354), which states the dose itself. The basis is his instruction, not his line-by-line review of this rule.',
  '2026-12-08T11:05:00+00:00',
  'single', 1, 'per_dose', 3, 4,
  'fever_paediatric_liquid', 'Fever in children, oral liquid', 'الحمى في الأطفال، شراب',
  'oral_liquid', 1, 'mg');

insert into public.dose_rule_source (rule_id, publisher, product_title, setid, section, quote, dose_summary, agrees, recorded_by) values
 (389, 'Egyptian leaflet - Ketoprek 5 mg/5 mL oral suspension (catalogue row 55876)',
  'Ketoprek 5 mg/5 mL oral suspension, Borg Pharmaceutical Industries, EDA 31354', 'catalogue:55876',
  'Dosage & administration',
  'The usual dosage is 0.5 mg / kg / dose, 3 to 4 times daily, without exceeding 2 mg / kg / day. The catches or dose must be spaced by a minimum interval of 4 hours.',
  '0.5 mg/kg per dose, 3 to 4 times a day, maximum 2 mg/kg a day', true,
  'agent: ketoprofen oral liquid rule 389');

update public.dose_rule set review_status = 'approved' where id = 389;

update public.dose_ingredient_approval
   set note = note || ' 2026-12-08 13:05 EET: rule 389 added, the paediatric oral liquid form, 0.5 mg/kg per dose 3 to 4 times a day with a 2 mg/kg/day ceiling, from the Egyptian leaflet for Ketoprek 5 mg/5 mL (EDA 31354), which states the dose itself.'
 where ingredient_key = 'ketoprofen';

select id, ingredient_key, form_filter, population, mg_per_kg_low, max_mg_per_kg_per_day, interval_hours, review_status from public.dose_rule where id = 389;
select review_status, count(*) from public.dose_rule group by 1;
