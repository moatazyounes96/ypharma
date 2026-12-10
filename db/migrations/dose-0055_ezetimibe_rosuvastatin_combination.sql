-- dose-0055: the third combination key of the tranche. Ezetimibe with rosuvastatin, 37 products on.
--
-- Zyrovazet (catalogue rows 56327 and 56443) and Cholerose Plus (rows 56706 and 56707) both state one tablet once daily
-- of the indicated strength, with or without food, and both say the combination is not for starting treatment: the
-- patient is already controlled on the same doses of the two medicines taken separately, and any start or adjustment is
-- made with the single components before switching. Rule 367 carries it.
--
-- The dose is stated by the tablet, not by a component total, because ezetimibe is 10 mg in every strength and
-- rosuvastatin is 5, 10, 20 or 40 mg, so the rosuvastatin figure follows the strength dispensed rather than being
-- calculated from anything. Both labels also state that the 5/10, 10/10 and 20/10 tablets are not suitable for a patient
-- needing 40 mg of rosuvastatin, and that the tablet is taken at least 2 hours before or 4 hours after a bile acid
-- sequestrant; both points are in the rule note.
--
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, per, fixed_mg_low,
  fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved, review_status, rule_scope,
  required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, indication_key, indication_en,
  indication_ar, form_filter, rules_version, dose_unit)
values
  (367, 'ezetimibe_rosuvastatin', 'Ezetimibe + Rosuvastatin', 'oral', 'adult', 216, 'day', 10, 10, 24, 1, 10, 10,
   'One tablet once daily: ezetimibe 10 mg with rosuvastatin 5, 10, 20 or 40 mg, whichever strength is dispensed',
   'قرص واحد مرة يوميًا: إيزيتيميب ١٠ مجم مع روزوفاستاتين ٥ أو ١٠ أو ٢٠ أو ٤٠ مجم، حسب القوة المصروفة',
   'Ezetimibe with rosuvastatin, dosed by the tablet: one tablet once daily of whichever strength is dispensed, with or without food. Zyrovazet (catalogue rows 56327 and 56443) and Cholerose Plus (rows 56706 and 56707) both state one tablet daily, and both say the combination is not for starting treatment: the patient should already be controlled on the same doses of the two medicines taken separately, and any start or adjustment is made with the single components before switching. Ezetimibe is 10 mg in every strength; rosuvastatin is 5, 10, 20 or 40 mg, so the rosuvastatin figure follows the tablet dispensed rather than being calculated. Both labels also state that the 5/10, 10/10 and 20/10 tablets are not suitable for a patient needing 40 mg of rosuvastatin, and that the tablet is taken at least 2 hours before or 4 hours after a bile acid sequestrant.',
   'إيزيتيميب مع روزوفاستاتين، وتُحسب الجرعة بالقرص: قرص واحد مرة يوميًا من القوة المصروفة، مع الطعام أو بدونه. تذكر Zyrovazet (صف ٥٦٣٢٧ و٥٦٤٤٣) و Cholerose Plus (صف ٥٦٧٠٦ و٥٦٧٠٧) قرصًا واحدًا يوميًا، وتذكران أن التركيبة ليست لبدء العلاج: يجب أن يكون المريض مضبوطًا على الجرعتين نفسيهما من الدواءين منفصلين، وأن البدء أو التعديل يكون بالمكونين المنفصلين قبل التحويل. والإيزيتيميب ١٠ مجم في كل القوى؛ والروزوفاستاتين ٥ أو ١٠ أو ٢٠ أو ٤٠ مجم، فتتبع جرعة الروزوفاستاتين القرص المصروف ولا تُحسب. وتذكر النشرتان أيضًا أن أقراص ٥/١٠ و١٠/١٠ و٢٠/١٠ غير مناسبة لمن يحتاج ٤٠ مجم روزوفاستاتين، وأن القرص يُؤخذ قبل مانح الأحماض الصفراوية بساعتين على الأقل أو بعده بأربع ساعات.',
   'Egyptian leaflet - Zyrovazet (catalogue row 56327)', 'Zyrovazet', 'Dosage and administration',
   'Recommended dose is one tablet daily, with or without food. Not suitable for initial therapy. Start treatment or adjust doses using monocomponents only, then switch to the matching fixed-dose combination. Zyrovazet 5/10, 10/10, and 20/10 tablets are not suitable for patients needing 40 mg rosuvastatin.', '2026-12-08', 'pending', 'combination', 2, 'per_day', 1, 1,
   'hypercholesterolaemia', 'Hypercholesterolaemia, controlled on the same doses of the separate components',
   'ارتفاع الكوليسترول المضبوط على الجرعتين نفسيهما من المكونين المنفصلين',
   'oral_solid', 2, 'mg')
on conflict (id) do nothing;

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
values
  (367, 'Egyptian leaflet - Zyrovazet (catalogue row 56327)', 'Zyrovazet', 'Dosage and administration',
   'Recommended dose is one tablet daily, with or without food. Not suitable for initial therapy. Start treatment or adjust doses using monocomponents only, then switch to the matching fixed-dose combination. Zyrovazet 5/10, 10/10, and 20/10 tablets are not suitable for patients needing 40 mg rosuvastatin.', 'one tablet once daily', true, 'written from the leaflet dosage section'),
  (367, 'Egyptian leaflet - Cholerose Plus (catalogue row 56706)', 'Cholerose Plus', 'Dosage and administration',
   'The recommended daily dose is one tablet of the indicated strength, with or without food. Cholerose Plus is not suitable for initial therapy. Starting treatment or adjusting the dose should be done only with the single components.', 'one tablet once daily', true, 'written from the leaflet dosage section')
on conflict (rule_id, publisher, (coalesce(setid, ''))) do nothing;

update public.dose_rule set review_status = 'approved' where id = 367;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('ezetimibe_rosuvastatin', 'Moataz Younes', '2026-12-08T07:24:30+00:00', 2,
  'Approved by the user''s own instruction: WhatsApp message from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"): write and approve in the same pass. Third combination key of the tranche, on his instruction that combinations are dosed by their own indication with two independent documents each. Executed by the agent on that instruction; not an agent clinical decision.')
on conflict (ingredient_key) do nothing;

update public.dose_product_map set rule_key = 'ezetimibe_rosuvastatin', rule_applies = true
where product_id in (
    56327, 56443, 56706, 56707, 58278, 58739, 58749, 58750, 59237, 59256,
    59357, 59370, 60222, 60223, 60224, 60452, 60453, 60596, 60602, 60950,
    61221, 61318, 61319, 61320, 61321, 61470, 61569, 61570, 61571, 61572,
    61647, 61709, 80145, 80420, 80709, 83077, 83078);

-- Verification: dose_approval_public reads ezetimibe_rosuvastatin 1 and 1, and products calculating rises by 37.
