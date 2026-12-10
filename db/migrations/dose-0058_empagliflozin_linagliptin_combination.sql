-- dose-0058: the sixth combination key of the tranche. Empagliflozin with linagliptin, 12 products on.
--
-- Linajenta Plus (catalogue row 56200) and Glimpacare Plus (row 56669) state the same figures: 10 mg empagliflozin with
-- 5 mg linagliptin once daily in the morning, raised if tolerated and more control is needed to 25 mg empagliflozin with
-- 5 mg linagliptin once daily. Rule 370 carries it. Both labels keep the metformin dose unchanged when the combination is
-- added to metformin, warn that a lower sulphonylurea or insulin dose may be needed, and say to correct volume depletion
-- before starting.
--
-- The dose is stated by the empagliflozin component with the linagliptin figure alongside it. The linagliptin figure does
-- not change with the empagliflozin figure: it is 5 mg at both strengths. Neither figure was computed from the other.
--
-- Kept as its own key, separate from empagliflozin with metformin (rule 364) and from the triple, because a combination is
-- dosed by its own label and not by either ingredient alone.
--
-- Left refused, on purpose: the eleven rows whose ingredient rows carry linagliptin and metformin without a resolvable
-- empagliflozin figure, and the triple, which gets its own rule.
--
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, per, fixed_mg_low,
  fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved, review_status, rule_scope,
  required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, indication_key, indication_en,
  indication_ar, form_filter, rules_version, dose_unit)
values
  (370, 'empagliflozin_linagliptin', 'Empagliflozin + Linagliptin', 'oral', 'adult', 216, 'day', 10, 25, 24, 1, 25, 25,
   'Empagliflozin 10 mg with linagliptin 5 mg once daily, raised to a maximum of 25 mg empagliflozin once daily',
   'إمباجليفلوزين ١٠ مجم مع ليناجليبتين ٥ مجم مرة يوميًا، وتُرفع إلى ٢٥ مجم إمباجليفلوزين مرة يوميًا كحد أقصى',
   'Empagliflozin with linagliptin, dosed by the empagliflozin component with the linagliptin figure alongside it. Linajenta Plus (catalogue row 56200) and Glimpacare Plus (row 56669) both state the same: start at 10 mg empagliflozin with 5 mg linagliptin once a day in the morning, with or without food, and if that is tolerated and more blood sugar control is needed, go up to 25 mg empagliflozin with 5 mg linagliptin once a day. Both say that when the combination is added to metformin the metformin dose stays the same, and that a lower dose of a sulphonylurea or of insulin may be needed to cut the risk of hypoglycaemia. Both also say to correct volume depletion before starting. The linagliptin figure does not change with the empagliflozin figure: it is 5 mg at both strengths.',
   'إمباجليفلوزين مع ليناجليبتين، وتُحسب الجرعة على مكوّن الإمباجليفلوزين مع ذكر رقم الليناجليبتين إلى جانبه. تذكر Linajenta Plus (صف ٥٦٢٠٠) و Glimpacare Plus (صف ٥٦٦٦٩) الأمر نفسه: البدء بـ ١٠ مجم إمباجليفلوزين مع ٥ مجم ليناجليبتين مرة يوميًا صباحًا، مع الطعام أو بدونه، وإذا تحُمل ذلك واحتجت ضبطًا أكبر للسكر تُرفع إلى ٢٥ مجم إمباجليفلوزين مع ٥ مجم ليناجليبتين مرة يوميًا. وتذكران أنه عند إضافة التركيبة إلى الميتفورمين تبقى جرعة الميتفورمين كما هي، وقد يحتاج الأمر إلى جرعة أقل من السلفونيل يوريا أو الإنسولين لتقليل خطر نقص السكر. وتذكران تصحيح نقص السوائل قبل البدء. ورقم الليناجليبتين لا يتغير مع رقم الإمباجليفلوزين: هو ٥ مجم في القوتين.',
   'Egyptian leaflet - Linajenta Plus (catalogue row 56200)', 'Linajenta Plus', 'Dosage and administration',
   'Start Linajenta Plus at 10 mg empagliflozin/5 mg linagliptin once a day in the morning, with or without food. If this is well tolerated, the dose can go up to 25 mg empagliflozin/5 mg linagliptin once a day.',
   '2026-12-08', 'approved', 'combination', 2, 'per_day', 1, 1, 'type2_diabetes',
   'Type 2 diabetes, empagliflozin with linagliptin', 'السكري من النوع الثاني، إمباجليفلوزين مع ليناجليبتين', 'oral_solid', 2, 'mg');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
values
  (370, 'Egyptian leaflet - Linajenta Plus (catalogue row 56200)', 'Linajenta Plus', 'Dosage and administration',
   'Start Linajenta Plus at 10 mg empagliflozin/5 mg linagliptin once a day in the morning, with or without food. If this is well tolerated, the dose can go up to 25 mg empagliflozin/5 mg linagliptin once a day.',
   '10/5 mg once daily, up to 25/5 mg', true, 'written from the leaflet dosage section'),
  (370, 'Egyptian leaflet - Glimpacare Plus (catalogue row 56669)', 'Glimpacare Plus', 'Dosage and administration',
   'Start with one film-coated tablet of 10 mg empagliflozin plus 5 mg linagliptin once a day. If this dose is tolerated and more blood sugar control is needed, go up to one Glimpacare Plus 25 mg/5 mg film-coated tablet (25 mg empagliflozin plus 5 mg linagliptin) once a day.',
   '10/5 mg once daily, up to 25/5 mg', true, 'written from the leaflet dosage section');

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('empagliflozin_linagliptin', 'Moataz Younes', '2026-12-08T07:26:40+00:00', 2,
  'Approved by the user''s own instruction: WhatsApp message from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"): write and approve in the same pass. Sixth combination key of the tranche, kept separate from the empagliflozin-with-metformin key and from the triple. Executed by the agent on that instruction; not an agent clinical decision.');

update public.dose_product_map set rule_key = 'empagliflozin_linagliptin', rule_applies = true
 where product_id in (56200, 56669, 57574, 58105, 58718, 59050, 59350, 59675, 60635, 60677, 60951, 78857);
