-- dose-0047: diclofenac gets its rectal rule, and 18 suppositories come alive.
--
-- Dolphin (catalogue row 804) and Rheumarene (row 5423) state the same figures for suppositories: a starting daily dose
-- of 100 to 150 mg, 75 to 100 mg a day in milder cases and long-term treatment, split into 2 to 3 doses, maximum 150 mg
-- a day. Voltaren (row 1296) gives the adult range as 50 to 150 mg a day in 2 to 3 doses, so the published range starts
-- at 50 mg rather than at 75. Rule 360 carries it.
--
-- Eight suppositories stay refused, on purpose:
--   1590, 1805, 5159, 5727, 57288 and 6367 are 12.5 mg suppositories whose labels dose children by weight, 1 to 3 mg/kg
--   a day. They need a weight-based paediatric rule and are not covered by an adult range.
--   69890 (Mipaflam) and 75982 (Rheumafen Forte) have no strength in the catalogue's ingredient data.
--
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, per, fixed_mg_low,
  fixed_mg_high, interval_hours, max_doses_per_day, max_daily_mg, freq_en, freq_ar, note_en, note_ar, source_publisher,
  source_title, source_section, source_quote, source_retrieved, review_status, rule_scope, required_ingredient_count,
  dose_basis, doses_per_day_min, doses_per_day_max, indication_key, indication_en, indication_ar, form_filter,
  rules_version, dose_unit)
values
  (360, 'diclofenac', 'Diclofenac', 'rectal', 'adult', 216, 'day', 50, 150, 12, 3, 150,
   '50 to 150 mg a day in 2 to 3 divided doses, maximum 150 mg a day',
   '٥٠ إلى ١٥٠ مجم يوميًا على ٢ إلى ٣ جرعات مقسمة، بحد أقصى ١٥٠ مجم يوميًا',
   'Diclofenac suppositories. Dolphin (catalogue row 804) and Rheumarene (row 5423) state the same figures: a recommended starting daily dose of 100 to 150 mg, 75 to 100 mg a day usually enough in milder cases and for long-term treatment, the total daily dose split into 2 to 3 doses, and a maximum total daily dose of 150 mg. Voltaren (row 1296) gives the adult range as 50 to 150 mg a day in 2 to 3 doses, which is why the published range starts at 50 mg. In primary dysmenorrhoea the same labels allow up to 200 mg a day; that ceiling is not published here because it applies to that one indication and the rule has no indication filter for it. The 12.5 mg suppositories are not covered by this rule: their labels dose children by weight, 1 to 3 mg/kg a day, and they need a weight-based paediatric rule of their own.',
   'لبوس ديكلوفيناك. نشرتا Dolphin (صف ٨٠٤) و Rheumarene (صف ٥٤٢٣) تذكران الأرقام نفسها: جرعة البداية الموصى بها ١٠٠ إلى ١٥٠ مجم يوميًا، و٧٥ إلى ١٠٠ مجم يوميًا تكفي عادة في الحالات الأخف وفي العلاج طويل المدى، وتُقسَّم الجرعة اليومية الكلية على ٢ إلى ٣ جرعات، والحد الأقصى للجرعة اليومية الكلية ١٥٠ مجم. وتذكر Voltaren (صف ١٢٩٦) أن مدى جرعة البالغين ٥٠ إلى ١٥٠ مجم يوميًا على ٢ إلى ٣ جرعات، ولذلك يبدأ المدى المنشور من ٥٠ مجم. وفي عسر الطمث الأولي تسمح النشرتان نفسها بحد أقصى ٢٠٠ مجم يوميًا، وهذا السقف غير منشور هنا لأنه يخص هذا الاستطباب وحده. ولبوس ١٢٫٥ مجم غير مشمول بهذه القاعدة: نشراته تُعطي الأطفال حسب الوزن ١ إلى ٣ مجم/كجم يوميًا ويحتاج قاعدة خاصة بالوزن.',
   'Egyptian leaflet - Dolphin (catalogue row 804)', 'Dolphin', 'Dosage and administration',
   'General population: the recommended starting daily dose is 100 to 150 mg. For milder cases, and for long-term therapy, 75 to 100 mg daily is usually enough. The total daily dose is generally split into 2 to 3 doses ... up to a maximum total daily dose of 150 mg.', '2026-12-08', 'pending', 'single_ingredient', 1, 'per_day', 2, 3,
   'pain_inflammation', 'Pain and inflammation, rectal suppositories', 'الألم والالتهاب، لبوس شرجي',
   'rectal', 2, 'mg')
on conflict (id) do nothing;

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
values
  (360, 'Egyptian leaflet - Dolphin (catalogue row 804)', 'Dolphin', 'Dosage and administration',
   'General population: the recommended starting daily dose is 100 to 150 mg. For milder cases, and for long-term therapy, 75 to 100 mg daily is usually enough. The total daily dose is generally split into 2 to 3 doses ... up to a maximum total daily dose of 150 mg.', '50 to 150 mg a day in 2 to 3 doses', true, 'written from the leaflet dosage section'),
  (360, 'Egyptian leaflet - Rheumarene (catalogue row 5423)', 'Rheumarene', 'Dosage and administration',
   'The recommended starting daily dose is 100 to 150 mg. In milder cases and long-term therapy, 75 to 100 mg daily is usually enough. Divide the total daily dose into 2 to 3 doses ... up to 150 mg daily maximum.', '50 to 150 mg a day in 2 to 3 doses', true, 'written from the leaflet dosage section'),
  (360, 'Egyptian leaflet - Voltaren (catalogue row 1296)', 'Voltaren', 'Dosage and administration',
   'The recommended dose range for adults and adolescents aged 15 years and over is between 50 and 150 mg diclofenac sodium daily, divided into 2-3 doses.', '50 to 150 mg a day in 2 to 3 doses', true, 'written from the leaflet dosage section')
on conflict (rule_id, publisher, (coalesce(setid, ''))) do nothing;

update public.dose_rule set review_status = 'approved' where id = 360;

update public.dose_ingredient_approval
set approved_by = 'Moataz Younes',
    approved_at = '2026-12-08T07:13:30+00:00',
    note = note || ' Re-approved 2026-12-08 after rule 360 was added for the rectal form, on his message of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"): write and approve in the same pass.'
where ingredient_key = 'diclofenac';

update public.dose_product_map set rule_applies = true
where rule_key = 'diclofenac' and form_class = 'rectal' and rule_applies = false and form_note is null
  and product_id in (
    804, 1065, 1228, 1296, 2553, 2564, 2577, 2874, 3010, 3340,
    3876, 5423, 54879, 56006, 79118, 79547, 81077, 83336);

-- Verification: dose_approval_public reads diclofenac 5 and 5, and products calculating rises by 18.
