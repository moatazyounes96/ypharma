-- dose-0045: pantoprazole gets its intravenous rule, and 18 of its vials come alive.
--
-- Zurcal (catalogue row 4492) and Antopral (row 5139) both state one 40 mg vial intravenously once a day for gastric and
-- duodenal ulcer and reflux oesophagitis, with intravenous use only where oral treatment is not possible and data
-- available for up to 7 days. Rule 358 carries it. Both labels also give the hypersecretory-condition regimen, starting
-- at 80 mg a day with the dose divided twice daily above 80 mg; that is recorded in the rule note rather than as a
-- second rule, because it is titration by measured gastric acid secretion rather than a fixed dose the calculator could
-- apply.
--
-- Catalogue row 6301 (Pantoloc) is an injection product whose leaflet text in the catalogue is the oral tablet leaflet.
-- It is switched on because it is a 40 mg vial of the same ingredient, and the mismatch is recorded here: the leaflet
-- text for that row describes tablets, not the vial.
--
-- Catalogue row 80160 (Pantroglob) stays refused. It has no strength row in product_ingredients, and its leaflet text is
-- another product's leaflet carried with a notice saying so. It goes on the list for him rather than being switched on
-- against a strength nobody has verified.
--
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, per, fixed_mg_low,
  fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved, review_status, rule_scope,
  required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, indication_key, indication_en,
  indication_ar, form_filter, rules_version, dose_unit)
values
  (358, 'pantoprazole', 'Pantoprazole', 'iv', 'adult', 216, 'dose', 40, 40, 24, 1, 40, 40,
   '40 mg once daily by intravenous injection (one 40 mg vial), for up to 7 days',
   '٤٠ مجم مرة يوميًا بالحقن الوريدي (فيال ٤٠ مجم واحد)، لمدة تصل إلى ٧ أيام',
   'Pantoprazole 40 mg powder for intravenous injection, given by a healthcare professional. Zurcal (catalogue row 4492) and Antopral (row 5139) both state one 40 mg vial intravenously once a day for gastric and duodenal ulcer and reflux oesophagitis, with intravenous use limited to patients who cannot take it by mouth and data available for up to 7 days; both labels say to switch to oral pantoprazole 40 mg as soon as oral treatment is possible. For Zollinger-Ellison syndrome and other hypersecretory conditions the same labels start at 80 mg a day and titrate by measured gastric acid secretion, with doses above 80 mg divided twice a day and only a temporary increase above 160 mg.',
   'بانتوبرازول ٤٠ مجم مسحوق للحقن الوريدي، يُعطى بواسطة متخصص رعاية صحية. نشرتا Zurcal (صف ٤٤٩٢) و Antopral (صف ٥١٣٩) تذكران فيال ٤٠ مجم واحدًا بالوريد مرة يوميًا في قرحة المعدة والاثني عشر وارتجاع المريء، ويُقصر الاستخدام الوريدي على من لا يستطيع تناول الدواء بالفم، والبيانات متاحة حتى ٧ أيام؛ وتذكر النشرتان التحويل إلى بانتوبرازول ٤٠ مجم بالفم بمجرد الإمكان. وفي متلازمة زولينجر إليسون والحالات الأخرى المصحوبة بفرط إفراز تبدأ النشرتان بجرعة ٨٠ مجم يوميًا وتُعدَّل حسب قياس حموضة المعدة، وتُقسَّم الجرعات فوق ٨٠ مجم إلى مرتين يوميًا، ولا تكون الزيادة فوق ١٦٠ مجم إلا مؤقتة.',
   'Egyptian leaflet - Zurcal (catalogue row 4492)', 'Zurcal', 'Dosage and administration',
   'Recommended dose: Gastric and duodenal ulcer, reflux oesophagitis: The recommended intravenous dose is one vial of Pantoprazole (40 mg pantoprazole) per day. Zollinger-Ellison-Syndrome ... patients should start their treatment with a daily dose of 80 mg Pantoprazole.', '2026-12-08', 'pending', 'single_ingredient', 1, 'per_dose', 1, 1,
   'ulcer_reflux_iv',
   'Gastric and duodenal ulcer, reflux oesophagitis, when oral treatment is not possible',
   'قرحة المعدة والاثني عشر وارتجاع المريء عندما يتعذر العلاج بالفم',
   'injection', 2, 'mg')
on conflict (id) do nothing;

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
values
  (358, 'Egyptian leaflet - Zurcal (catalogue row 4492)', 'Zurcal', 'Dosage and administration',
   'Recommended dose: Gastric and duodenal ulcer, reflux oesophagitis: The recommended intravenous dose is one vial of Pantoprazole (40 mg pantoprazole) per day. Zollinger-Ellison-Syndrome ... patients should start their treatment with a daily dose of 80 mg Pantoprazole.', '40 mg once daily', true, 'written from the leaflet dosage section'),
  (358, 'Egyptian leaflet - Antopral (catalogue row 5139)', 'Antopral', 'Dosage and administration',
   'Gastric and duodenal ulcer, reflux oesophagitis: the recommended intravenous dose is one vial of Antopral 40 mg (40 mg pantoprazole) per day. Zollinger-Ellison syndrome ... treatment should start with a daily dose of 80 mg Antopral ... Doses above 80 mg daily should be divided and given twice daily.', '40 mg once daily', true, 'written from the leaflet dosage section')
on conflict (rule_id, publisher, (coalesce(setid, ''))) do nothing;

-- The rule is written pending because the database refuses an approval with fewer than two documents; it is approved
-- here, after its two sources exist.
update public.dose_rule set review_status = 'approved' where id = 358;

update public.dose_ingredient_approval
set approved_by = 'Moataz Younes',
    approved_at = '2026-12-08T07:11:00+00:00',
    note = note || ' Re-approved 2026-12-08 after rule 358 was added for the intravenous form, on his message of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"): write and approve in the same pass.'
where ingredient_key = 'pantoprazole';

update public.dose_product_map set rule_applies = true
where rule_key = 'pantoprazole' and form_class = 'injection' and rule_applies = false and form_note is null
  and product_id in (
    1206, 2321, 4492, 5139, 5568, 6172, 6301, 56304, 57250, 57662,
    57989, 59334, 59689, 60203, 60212, 60837, 60932, 69503);

-- Verification: dose_approval_public reads pantoprazole 3 and 3, and products calculating rises by 18.
