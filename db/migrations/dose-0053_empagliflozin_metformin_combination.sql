-- dose-0053: the first combination key of the tranche. Empagliflozin with metformin, 32 products on.
--
-- Why a new key: a combination product's map row was keyed to a single ingredient, so the app reported it as a
-- multi-ingredient product and never read a rule. The new key empagliflozin_metformin carries its own rule, 364, and the
-- map rows are re-keyed to it.
--
-- The dose is stated by the empagliflozin component, because the tablet is fixed-dose and the metformin follows from the
-- strength dispensed. Synjardy (catalogue row 55322) states one tablet twice a day, starting from the strength matching
-- the metformin already taken, 850 mg or 1,000 mg twice a day, with 5 mg empagliflozin twice a day. Mellitofix Met
-- (rows 56939 and 56940) states a total daily empagliflozin dose of 10 mg, raisable to a maximum of 25 mg a day, with
-- metformin hydrochloride up to 2,000 mg a day, twice daily with meals.
--
-- The two labels state the metformin component differently, one by tablet count from 850 mg and one as a 2,000 mg daily
-- ceiling. Neither figure was averaged: both are carried in the rule note as their own label states them, and the
-- published dose is the empagliflozin figure both labels agree on.
--
-- Eleven further empagliflozin-with-metformin rows stay refused because their own ingredient rows do not resolve into the
-- two components; they are in the ungrouped list for the catalogue side.
--
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, per, fixed_mg_low,
  fixed_mg_high, interval_hours, max_doses_per_day, max_daily_mg, freq_en, freq_ar, note_en, note_ar, source_publisher,
  source_title, source_section, source_quote, source_retrieved, review_status, rule_scope, required_ingredient_count,
  dose_basis, doses_per_day_min, doses_per_day_max, indication_key, indication_en, indication_ar, form_filter,
  rules_version, dose_unit)
values
  (364, 'empagliflozin_metformin', 'Empagliflozin + Metformin', 'oral', 'adult', 216, 'day', 10, 25, 12, 2, 25,
   'Empagliflozin 10 mg a day in two doses with metformin, raised to a maximum of 25 mg of empagliflozin a day',
   'إمباجليفلوزين ١٠ مجم يوميًا على جرعتين مع الميتفورمين، ويُرفع إلى ٢٥ مجم إمباجليفلوزين يوميًا كحد أقصى',
   'Empagliflozin with metformin tablets, dosed by the empagliflozin component because the tablet is a fixed-dose combination and the metformin follows from which strength is dispensed. Synjardy (catalogue row 55322) states one tablet twice a day, starting from the strength that matches the metformin the patient already takes, 850 mg or 1,000 mg twice a day, with the lowest empagliflozin dose, 5 mg twice a day. Mellitofix Met (rows 56939 and 56940) states a total daily empagliflozin dose of 10 mg, which may be raised to a maximum of 25 mg a day in patients who tolerate 10 mg, with metformin hydrochloride up to a maximum of 2,000 mg a day, taken twice daily with meals. The two labels state the metformin component differently, one by tablet count from 850 mg and one as a 2,000 mg daily ceiling, so the metformin figures are given here as each label gives them rather than reconciled into a range neither states. The published dose is the empagliflozin component both labels agree on, 10 mg a day in two doses, with 25 mg a day as the ceiling.',
   'أقراص إمباجليفلوزين مع ميتفورمين، وتُحسب الجرعة على مكوّن الإمباجليفلوزين لأن القرص تركيبة ثابتة ويتبع الميتفورمين قوة القرص المصروف. تذكر Synjardy (صف ٥٥٣٢٢) قرصًا واحدًا مرتين يوميًا، بدءًا من القوة التي تطابق الميتفورمين الذي يتناوله المريض بالفعل ٨٥٠ أو ١٠٠٠ مجم مرتين يوميًا، مع أقل جرعة إمباجليفلوزين ٥ مجم مرتين يوميًا. وتذكر Mellitofix Met (صف ٥٦٩٣٩ و٥٦٩٤٠) جرعة إمباجليفلوزين اليومية الكلية ١٠ مجم، ويجوز رفعها إلى ٢٥ مجم يوميًا فيمن يتحمل ١٠ مجم، مع ميتفورمين هيدروكلوريد بحد أقصى ٢٠٠٠ مجم يوميًا، مرتين يوميًا مع الطعام. والنشرتان تذكران مكوّن الميتفورمين بصيغتين مختلفتين، إحداهما بعدد الأقراص من ٨٥٠ مجم والأخرى بسقف ٢٠٠٠ مجم يوميًا، ولذلك تُذكر أرقام الميتفورمين كما تذكرها كل نشرة دون دمجها في مدى لا تذكره أي منهما. والجرعة المنشورة هي مكوّن الإمباجليفلوزين الذي تتفق عليه النشرتان، ١٠ مجم يوميًا على جرعتين، بسقف ٢٥ مجم يوميًا.',
   'Egyptian leaflet - Synjardy (catalogue row 55322)', 'Synjardy', 'Dosage and administration',
   'The recommended dose is one tablet twice a day. Your doctor will usually start Synjardy treatment by prescribing the tablet strength that gives the same dose of metformin you are already taking (850 mg or 1 000 mg twice a day) and the lowest dose of empagliflozin (5 mg twice a day).', '2026-12-08', 'pending', 'combination', 2, 'per_day', 2, 2,
   'type2_diabetes', 'Type 2 diabetes, empagliflozin with metformin',
   'السكري من النوع الثاني، إمباجليفلوزين مع ميتفورمين',
   'oral_solid', 2, 'mg')
on conflict (id) do nothing;

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
values
  (364, 'Egyptian leaflet - Synjardy (catalogue row 55322)', 'Synjardy', 'Dosage and administration',
   'The recommended dose is one tablet twice a day. Your doctor will usually start Synjardy treatment by prescribing the tablet strength that gives the same dose of metformin you are already taking (850 mg or 1 000 mg twice a day) and the lowest dose of empagliflozin (5 mg twice a day).', 'one tablet twice a day, empagliflozin 5 mg twice a day', true, 'written from the leaflet dosage section'),
  (364, 'Egyptian leaflet - Mellitofix Met (catalogue row 56940)', 'Mellitofix Met', 'Dosage and administration',
   'The recommended total daily empagliflozin dose is 10 mg. For more glycemic control, empagliflozin may be raised to a maximum total daily dose of 25 mg in patients who tolerate 10 mg daily, and metformin HCl may be raised to a maximum total daily dose of 2,000 mg ... Take Mellitofix Met by mouth twice daily with meals.', 'empagliflozin 10 mg a day, maximum 25 mg; metformin up to 2,000 mg a day, twice daily', true,
   'written from the leaflet dosage section')
on conflict (rule_id, publisher, (coalesce(setid, ''))) do nothing;

update public.dose_rule set review_status = 'approved' where id = 364;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('empagliflozin_metformin', 'Moataz Younes', '2026-12-08T07:16:40+00:00', 2,
  'Approved by the user''s own instruction: WhatsApp message from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"): write and approve in the same pass. This is the first combination ingredient key written in the combination tranche, on his instruction of 2026-12-08 that combinations are to be dosed by their own indication with two independent documents each. Executed by the agent on that instruction; not an agent clinical decision.')
on conflict (ingredient_key) do nothing;

update public.dose_product_map set rule_key = 'empagliflozin_metformin', rule_applies = true
where product_id in (
    55322, 55323, 56939, 56940, 57632, 57767, 58093, 58120, 59198, 59251,
    59476, 59701, 60143, 60327, 60388, 60389, 60538, 60945, 61404, 61405,
    61406, 61458, 61459, 61460, 61554, 61773, 61774, 61790, 61926, 61927,
    82355, 82748);

-- Verification: dose_approval_public reads empagliflozin_metformin 1 and 1, and products calculating rises by 32.
