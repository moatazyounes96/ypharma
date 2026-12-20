-- dose-0049: ciprofloxacin gets its intravenous rule, and 13 infusions come alive.
--
-- Ciprofloxacin - Rotabiogen (catalogue row 758) and Ciprocinoro (row 54777) both state 400 mg twice a day up to
-- 400 mg three times a day for lower respiratory tract infection, and 400 mg three times a day for malignant external
-- otitis. Rule 362 carries 400 mg every 12 hours with a ceiling of 1,200 mg a day, which is the frame both labels work
-- inside; the indication-specific intervals are in the rule note because the calculator has no indication filter for
-- them.
--
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, per, fixed_mg_low,
  fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved, review_status, rule_scope,
  required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, indication_key, indication_en,
  indication_ar, form_filter, rules_version, dose_unit)
values
  (362, 'ciprofloxacin', 'Ciprofloxacin', 'iv', 'adult', 216, 'dose', 400, 400, 12, 3, 400, 1200,
   '400 mg every 12 hours by intravenous infusion, up to every 8 hours in severe infection, maximum 1,200 mg a day',
   '٤٠٠ مجم كل ١٢ ساعة بالتسريب الوريدي، وحتى كل ٨ ساعات في العدوى الشديدة، بحد أقصى ١٢٠٠ مجم يوميًا',
   'Ciprofloxacin 2 mg/mL solution for infusion, given by intravenous infusion and switched to oral treatment as early as possible. Ciprofloxacin - Rotabiogen (catalogue row 758) and Ciprocinoro (row 54777) both state 400 mg twice a day up to 400 mg three times a day for lower respiratory tract infection, and 400 mg three times a day for malignant external otitis. The dose is set by the indication, its severity and site, the organism, the patient''s renal function, and body weight in children, so 400 mg every 12 hours with a ceiling of 1,200 mg a day is the adult frame the labels work inside rather than a single fixed dose for every infection.',
   'سيبروفلوكساسين ٢ مجم/مل محلول للتسريب الوريدي، ويُحوَّل إلى الفم في أقرب وقت ممكن. تذكر Ciprofloxacin - Rotabiogen (صف ٧٥٨) و Ciprocinoro (صف ٥٤٧٧) ٤٠٠ مجم مرتين يوميًا وحتى ٤٠٠ مجم ثلاث مرات يوميًا في عدوى الجهاز التنفسي السفلي، و٤٠٠ مجم ثلاث مرات يوميًا في التهاب الأذن الخارجية الخبيث. والجرعة يحددها الاستطباب وشدته وموضعه والميكروب ووظائف الكلى، والوزن في الأطفال، ولذلك فالإطار المنشور للبالغين ٤٠٠ مجم كل ١٢ ساعة بحد أقصى ١٢٠٠ مجم يوميًا.',
   'Egyptian leaflet - Ciprofloxacin - Rotabiogen (catalogue row 758)', 'Ciprofloxacin - Rotabiogen', 'Dosage and administration',
   'Infections of lower respiratory tract. From 400 mg twice daily up to 400 mg three times daily. ... Malignant external otitis. 400 mg given three times daily.', '2026-12-08', 'pending', 'single_ingredient', 1, 'per_dose', 2, 3,
   'bacterial_infection_iv',
   'Bacterial infection, intravenous, dosed by indication and severity',
   'العدوى البكتيرية، وريديًا، حسب الاستطباب وشدته',
   'injection', 2, 'mg')
on conflict (id) do nothing;

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
values
  (362, 'Egyptian leaflet - Ciprofloxacin - Rotabiogen (catalogue row 758)', 'Ciprofloxacin - Rotabiogen', 'Dosage and administration',
   'Infections of lower respiratory tract. From 400 mg twice daily up to 400 mg three times daily. ... Malignant external otitis. 400 mg given three times daily.', '400 mg twice to three times daily', true, 'written from the leaflet dosage section'),
  (362, 'Egyptian leaflet - Ciprocinoro (catalogue row 54777)', 'Ciprocinoro', 'Dosage and administration',
   'Lower respiratory tract infections. 400 mg twice a day to 400 mg three times a day. ... Malignant external otitis 400 mg three times a day.', '400 mg twice to three times daily', true, 'written from the leaflet dosage section')
on conflict (rule_id, publisher, (coalesce(setid, ''))) do nothing;

update public.dose_rule set review_status = 'approved' where id = 362;

update public.dose_ingredient_approval
set approved_by = 'Moataz Younes',
    approved_at = '2026-12-08T07:14:40+00:00',
    note = note || ' Re-approved 2026-12-08 after rule 362 was added for the intravenous form, on his message of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"): write and approve in the same pass.'
where ingredient_key = 'ciprofloxacin';

-- Catalogue row 59950 (Ciprofloxacin Injection) stays refused: it has no strength in the catalogue's ingredient data.


update public.dose_product_map set rule_applies = true
where rule_key = 'ciprofloxacin' and form_class = 'injection' and rule_applies = false and form_note is null
  and product_id in (
    227, 353, 758, 5684, 5835, 54568, 54777, 54804, 56538, 58161,
    80572, 80853, 81455);

-- Verification: dose_approval_public reads ciprofloxacin 4 and 4 approved, and products calculating rises by 13.
