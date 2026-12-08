-- dose-0056: the fourth combination key of the tranche. Amoxicillin with flucloxacillin by mouth, 8 products on.
--
-- Flumox 500 (catalogue row 1668) and Hi-Flucil (row 2090) state the same regimen: adults get 1.5 g of the combination a
-- day in three doses, one 500 mg capsule or two 250 mg capsules morning, noon and evening, and the daily dose may be
-- doubled in severe infection or with less sensitive organisms. Rule 368 publishes 500 mg three times a day.
--
-- Left refused, on purpose:
--   the eleven injections, because the two Egyptian injection labels do not state the same dose. Amflux (row 2430) gives
--   only a maximum single dose of 1 g and the renal adjustments, while Flucamox (row 2760) gives indication-based ranges
--   from 250 mg four times a day to 2 g every 8 hours. Writing one rule from one of them would leave it on a single
--   document, so the intravenous rule waits for a second Egyptian label that states the same numbers.
--   Flumox 1000 (row 5790), because neither oral label states a 1.5 g a day regimen in 1 g units and a half-tablet
--   schedule is not something a label supports.
--   rows 68792, 68839, 68844, 68878, 68909, 68954, 68793 and 68906, because their own ingredient rows carry no strengths;
--   they are in the ungrouped list for the catalogue side.
--
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, per, fixed_mg_low,
  fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved, review_status, rule_scope,
  required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, indication_key, indication_en,
  indication_ar, form_filter, rules_version, dose_unit)
values
  (368, 'amoxicillin_flucloxacillin', 'Amoxicillin + Flucloxacillin', 'oral', 'adult', 216, 'dose', 500, 500, 8, 3, 500, 1500,
   '500 mg of the combination three times a day (1.5 g a day), doubled in severe infection',
   '٥٠٠ مجم من التركيبة ثلاث مرات يوميًا (١٫٥ جم يوميًا)، وتُضاعف في العدوى الشديدة',
   'Amoxicillin with flucloxacillin by mouth. Flumox 500 (catalogue row 1668) and Hi-Flucil (row 2090) state the same regimen: adults get 1.5 g of the combination a day split into three doses, which is one 500 mg capsule or two 250 mg capsules morning, noon and evening, and the daily dose may be doubled or more in severe infection or with less sensitive organisms. The published dose is 500 mg three times a day, the label''s own arithmetic for 1.5 g a day. The 1 g tablets are not covered by this rule: neither label states a 1.5 g a day regimen in 1 g units, and inventing a half-tablet schedule is not something a label supports.',
   'أموكسيسيلين مع فلوكلوكساسيلين بالفم. تذكر Flumox 500 (صف ١٦٦٨) و Hi-Flucil (صف ٢٠٩٠) النظام نفسه: يتناول البالغون ١٫٥ جم من التركيبة يوميًا مقسمة على ثلاث جرعات، أي كبسولة ٥٠٠ مجم واحدة أو كبسولتي ٢٥٠ مجم صباحًا وظهرًا ومساءً، ويجوز مضاعفة الجرعة اليومية أو أكثر في العدوى الشديدة أو مع ميكروبات أقل حساسية. والجرعة المنشورة ٥٠٠ مجم ثلاث مرات يوميًا، وهي حساب النشرة نفسه لـ ١٫٥ جم يوميًا. وأقراص ١ جم غير مشمولة بهذه القاعدة: لا تذكر أي من النشرتين نظام ١٫٥ جم يوميًا بوحدات ١ جم، واختراع جدول نصف قرص ليس مما تدعمه نشرة.',
   'Egyptian leaflet - Flumox 500 (catalogue row 1668)', 'Flumox 500', 'Dosage and administration',
   'Adults: Unless prescribed otherwise, adults get 1.5 g of the active substance combination a day, split into 3 single doses, which equals 1 capsule of Flumox 500 or 2 capsules of Flumox 250 each morning, noon and evening. In severe cases and/or with pathogens that are less sensitive, the daily dose can be raised to twice that or more.', '2026-12-08', 'pending', 'combination', 2, 'per_dose', 3, 3,
   'bacterial_infection', 'Susceptible bacterial infection, oral capsules',
   'عدوى بكتيرية حساسة، كبسولات فموية',
   'oral_solid', 2, 'mg')
on conflict (id) do nothing;

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
values
  (368, 'Egyptian leaflet - Flumox 500 (catalogue row 1668)', 'Flumox 500', 'Dosage and administration',
   'Adults: Unless prescribed otherwise, adults get 1.5 g of the active substance combination a day, split into 3 single doses, which equals 1 capsule of Flumox 500 or 2 capsules of Flumox 250 each morning, noon and evening. In severe cases and/or with pathogens that are less sensitive, the daily dose can be raised to twice that or more.', '1.5 g a day in 3 doses', true, 'written from the leaflet dosage section'),
  (368, 'Egyptian leaflet - Hi-Flucil (catalogue row 2090)', 'Hi-Flucil', 'Dosage and administration',
   'Adults: Unless prescribed otherwise, adults get 1.5 g of the combined active ingredients a day in 3 divided doses, 1 Hi-flucil capsule each, in the morning, at midday and in the evening. In severe cases or with less susceptible pathogens, the daily dose can be doubled or more.', '1.5 g a day in 3 doses', true, 'written from the leaflet dosage section')
on conflict (rule_id, publisher, (coalesce(setid, ''))) do nothing;

update public.dose_rule set review_status = 'approved' where id = 368;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('amoxicillin_flucloxacillin', 'Moataz Younes', '2026-12-08T07:25:20+00:00', 2,
  'Approved by the user''s own instruction: WhatsApp message from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"): write and approve in the same pass. Fourth combination key of the tranche. Only the oral form is published in this pass: the two Egyptian injection labels do not state the same dose, so the intravenous rule waits for a second document. Executed by the agent on that instruction; not an agent clinical decision.')
on conflict (ingredient_key) do nothing;

update public.dose_product_map set rule_key = 'amoxicillin_flucloxacillin', rule_applies = true
where product_id in (1668, 2090, 2464, 3665, 3737, 4633, 5212, 80521);

-- Verification: dose_approval_public reads amoxicillin_flucloxacillin 1 and 1, and products calculating rises by 8.
