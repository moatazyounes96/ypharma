-- dose-0044: levofloxacin gets its two intravenous rules, 20 of its infusions come alive, and one eye drop stops
-- pretending to be an injection.
--
-- Tavanic (catalogue row 1843), Levoxin (2758), Venaxan 5 (2877) and Tavacin (55968) all state 500 mg per dose for the
-- 5 mg/mL solution for infusion. They split by indication rather than by strength: 500 mg once daily for acute
-- pyelonephritis, complicated urinary tract infection, chronic bacterial prostatitis and inhalation anthrax, and 500 mg
-- once or twice daily for community-acquired pneumonia and complicated skin and soft tissue infection. Two rules carry
-- that split, 356 for the once-daily group and 357 for the twice-daily group, so the calculator shows the interval the
-- indication asks for instead of one compromise figure. All four labels say the intravenous and oral forms are
-- bioequivalent, so the oral rules 252 to 254 are untouched.
--
-- The form correction: catalogue row 60341 (Optilevoxin) is an eye drop whose map row was classified as an injection.
-- Its leaflet states one drop in the conjunctival sac every 6 hours, so it is moved to the ophthalmic class and left
-- refused, with the rest of the eye-drop work waiting on his answer about the drops.
--
-- Catalogue row 59720 (Levofloxacin-Aman Pharma) is switched on because it is a 500 mg/100 mL infusion like the rest,
-- but it is not used as a source document: its leaflet text is another product's leaflet, carried with a notice saying
-- so. Its own registration is what the switch-on rests on.
--
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, per, fixed_mg_low,
  fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved, review_status, rule_scope,
  required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, indication_key, indication_en,
  indication_ar, form_filter, rules_version, dose_unit)
values
  (356, 'levofloxacin', 'Levofloxacin', 'iv', 'adult', 216, 'dose', 500, 500, 24, 1, 500, 500,
   '500 mg once daily by slow intravenous infusion',
   '٥٠٠ مجم مرة يوميًا بالتسريب الوريدي البطيء',
   'Levofloxacin 5 mg/mL solution for infusion, given as a slow intravenous infusion. Tavanic (row 1843), Levoxin (row 2758), Venaxan 5 (row 2877) and Tavacin (row 55968) all state 500 mg per dose: once daily for acute pyelonephritis, complicated urinary tract infection, chronic bacterial prostatitis and inhalation anthrax, and once or twice daily for community-acquired pneumonia and complicated skin and soft tissue infection. The dose is not reduced for the infusion form, because the labels state the intravenous and oral forms are bioequivalent. The renal adjustment in all four labels is by creatinine clearance: at 50 to 20 mL/min 125 mg then the reduced daily dose, at 19 to 10 mL/min 125 mg every 24 to 48 hours, and below 10 mL/min, including haemodialysis and CAPD, 125 mg every 24 to 48 hours with no extra dose after dialysis.',
   'ليفوفلوكساسين ٥ مجم/مل محلول للتسريب الوريدي، يُعطى تسريبًا وريديًا بطيئًا. نشرات Tavanic (صف ١٨٤٣) و Levoxin (صف ٢٧٥٨) و Venaxan 5 (صف ٢٨٧٧) و Tavacin (صف ٥٥٩٦٨) كلها تذكر ٥٠٠ مجم للجرعة: مرة يوميًا في التهاب حوض الكلى الحاد والتهاب المسالك البولية المعقد والتهاب البروستاتا البكتيري المزمن والجمرة الاستنشاقية، ومرة أو مرتين يوميًا في الالتهاب الرئوي المكتسب من المجتمع والتهاب الجلد والأنسجة الرخوة المعقد. ولا تُخفَّض الجرعة في الشكل الوريدي لأن النشرات تذكر أن الشكلين الوريدي والفموي متكافئان حيويًا. وتعديل الكلى في النشرات الأربع حسب تصفية الكرياتينين.',
   'Egyptian leaflet - Tavanic (catalogue row 1843)', 'Tavanic', 'Dosage and administration',
   'Community-acquired pneumonia 500 mg once or twice daily 7 – 14 days; Acute pyelonephritis 500 mg once daily 7 – 10 days; Complicated urinary tract infections 500 mg once daily 7 – 14 days; Chronic bacterial prostatitis 500 mg once daily 28 days; Inhalation anthrax 500 mg once daily 8 weeks.', '2026-12-08', 'approved', 'single_ingredient', 1, 'per_dose', 1, 1,
   'urinary_prostatic_anthrax',
   'Acute pyelonephritis, complicated urinary tract infection, chronic bacterial prostatitis, inhalation anthrax',
   'التهاب حوض الكلى الحاد، التهاب المسالك البولية المعقد، التهاب البروستاتا البكتيري المزمن، الجمرة الاستنشاقية',
   'injection', 3, 'mg'),
  (357, 'levofloxacin', 'Levofloxacin', 'iv', 'adult', 216, 'dose', 500, 500, 12, 2, 500, 1000,
   '500 mg every 12 hours by slow intravenous infusion, maximum 1,000 mg a day',
   '٥٠٠ مجم كل ١٢ ساعة بالتسريب الوريدي البطيء، بحد أقصى ١٠٠٠ مجم يوميًا',
   'Levofloxacin 5 mg/mL solution for infusion, given as a slow intravenous infusion. Tavanic (row 1843), Levoxin (row 2758), Venaxan 5 (row 2877) and Tavacin (row 55968) all state 500 mg per dose: once daily for acute pyelonephritis, complicated urinary tract infection, chronic bacterial prostatitis and inhalation anthrax, and once or twice daily for community-acquired pneumonia and complicated skin and soft tissue infection. The dose is not reduced for the infusion form, because the labels state the intravenous and oral forms are bioequivalent. The renal adjustment in all four labels is by creatinine clearance: at 50 to 20 mL/min 125 mg then the reduced daily dose, at 19 to 10 mL/min 125 mg every 24 to 48 hours, and below 10 mL/min, including haemodialysis and CAPD, 125 mg every 24 to 48 hours with no extra dose after dialysis.',
   'ليفوفلوكساسين ٥ مجم/مل محلول للتسريب الوريدي، يُعطى تسريبًا وريديًا بطيئًا. نشرات Tavanic (صف ١٨٤٣) و Levoxin (صف ٢٧٥٨) و Venaxan 5 (صف ٢٨٧٧) و Tavacin (صف ٥٥٩٦٨) كلها تذكر ٥٠٠ مجم للجرعة: مرة يوميًا في التهاب حوض الكلى الحاد والتهاب المسالك البولية المعقد والتهاب البروستاتا البكتيري المزمن والجمرة الاستنشاقية، ومرة أو مرتين يوميًا في الالتهاب الرئوي المكتسب من المجتمع والتهاب الجلد والأنسجة الرخوة المعقد. ولا تُخفَّض الجرعة في الشكل الوريدي لأن النشرات تذكر أن الشكلين الوريدي والفموي متكافئان حيويًا. وتعديل الكلى في النشرات الأربع حسب تصفية الكرياتينين.',
   'Egyptian leaflet - Venaxan 5 (catalogue row 2877)', 'Venaxan 5', 'Dosage and administration',
   'Community-acquired pneumonia 500 mg once or twice a day, 14 days of treatment; Complicated skin and soft tissue infections 500 mg once or twice a day, 14 days of treatment.', '2026-12-08', 'approved', 'single_ingredient', 1, 'per_dose', 1, 2,
   'pneumonia_skin',
   'Community-acquired pneumonia, complicated skin and soft tissue infection',
   'الالتهاب الرئوي المكتسب من المجتمع، التهاب الجلد والأنسجة الرخوة المعقد',
   'injection', 3, 'mg')
on conflict (id) do nothing;

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
values
  (356, 'Egyptian leaflet - Tavanic (catalogue row 1843)', 'Tavanic', 'Dosage and administration',
   'Community-acquired pneumonia 500 mg once or twice daily 7 – 14 days; Acute pyelonephritis 500 mg once daily 7 – 10 days; Complicated urinary tract infections 500 mg once daily 7 – 14 days; Chronic bacterial prostatitis 500 mg once daily 28 days; Inhalation anthrax 500 mg once daily 8 weeks.', '500 mg once daily', true, 'written from the leaflet dosage section'),
  (356, 'Egyptian leaflet - Levoxin (catalogue row 2758)', 'Levoxin', 'Dosage and administration',
   'Acute kidney and renal pelvis infection (pyelonephritis) 500 mg once a day, 10 days; Urinary tract infections with complications 500 mg once a day, 14 days; Long-lasting bacterial prostate inflammation 500mg once a day, 28 days; Anthrax by inhalation 500 mg once a day, 8 weeks.', '500 mg once daily', true, 'written from the leaflet dosage section'),
  (357, 'Egyptian leaflet - Venaxan 5 (catalogue row 2877)', 'Venaxan 5', 'Dosage and administration',
   'Community-acquired pneumonia 500 mg once or twice a day, 14 days of treatment; Complicated skin and soft tissue infections 500 mg once or twice a day, 14 days of treatment.', '500 mg once or twice daily, maximum 1000 mg/day', true, 'written from the leaflet dosage section'),
  (357, 'Egyptian leaflet - Tavacin (catalogue row 55968)', 'Tavacin', 'Dosage and administration',
   'community-acquired pneumonia, 500 mg once or twice daily, 7-14 days; complicated skin and soft tissue infections, 500 mg once or twice daily, 7-14 days.', '500 mg once or twice daily, maximum 1000 mg/day', true, 'written from the leaflet dosage section')
on conflict (rule_id, publisher, (coalesce(setid, ''))) do nothing;

-- The two rules above delete this ingredient's approval row, so it is restored on his 08:35:48 message.
update public.dose_ingredient_approval
set approved_by = 'Moataz Younes',
    approved_at = '2026-12-08T07:09:40+00:00',
    note = note || ' Re-approved 2026-12-08 after rules 356 and 357 were added for the intravenous form, on his message of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"): write and approve in the same pass. All five of this ingredient''s rules now end with two independent documents, and the two intravenous rules are sourced from four Egyptian leaflets (Tavanic 1843, Levoxin 2758, Venaxan 5 2877, Tavacin 55968).'
where ingredient_key = 'levofloxacin';

-- Catalogue row 60341 is an eye drop, not an injection. Left refused.
update public.dose_product_map set form_class = 'ophthalmic'
where rule_key = 'levofloxacin' and product_id = 60341;

update public.dose_product_map set rule_applies = true
where rule_key = 'levofloxacin' and form_class = 'injection' and rule_applies = false and form_note is null
  and product_id in (
    1843, 2758, 2877, 3304, 4060, 4865, 5544, 5891, 54698, 55968,
    56098, 56236, 56492, 56652, 56653, 56654, 57640, 59368, 59720, 60149);

-- Verification: dose_approval_public reads levofloxacin 5 and 5, and products calculating rises by 20.
