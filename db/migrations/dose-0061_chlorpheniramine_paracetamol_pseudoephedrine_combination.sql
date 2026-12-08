-- dose-0061: the seventh combination key of the tranche. Chlorpheniramine with paracetamol and pseudoephedrine,
-- 12 products on across two tablet strengths. Rules 371 and 372.
--
-- 500 mg / 2 mg / 30 mg tablet: Fever N Flu (row 4022), Cold Stop-N (row 56964) and Coldvaba (row 58760) state the same
-- dose, 2 tablets with water every 6 hours when needed, up to 8 tablets in 24 hours, not for children under 12. Rule 371
-- carries it: 1000 mg paracetamol per dose (two tablets) every 6 hours, four doses, 4000 mg a day ceiling.
--
-- 650 mg / 4 mg / 60 mg tablet: RhinoCalm (row 82400), Congestal Day (row 80912) and Glasbiflu (row 79041) state the same
-- dose, one tablet three times a day with a daily maximum of three tablets. Rule 372 carries it: 650 mg per dose, three
-- doses, 1950 mg a day.
--
-- The two strengths are not averaged into one rule because the labels state different tablet counts and different daily
-- ceilings. The dose is stated by the paracetamol component with the chlorpheniramine and pseudoephedrine figures in the
-- note, as the labels state all three in one tablet.
--
-- Left refused, on purpose: row 78387 and row 82401, whose catalogue form says syrup while the strength field is a
-- tablet strength (they need the form field fixed first); row 6485 Noflu tablets, 400/3/60, whose label states 1 tablet
-- three to four times daily and which needs its own rule; rows 698 and 82404, the 160/1/15 syrup, dosed in millilitres by
-- age band and left for the syrup pass; rows 2087 and 75650, whose ingredient rows do not carry usable strengths.
--
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, per, fixed_mg_low,
  fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved, review_status, rule_scope,
  required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, indication_key, indication_en,
  indication_ar, form_filter, rules_version, dose_unit)
values
  (371, 'chlorpheniramine_paracetamol_pseudoephedrine', 'Chlorpheniramine + Paracetamol + Pseudoephedrine', 'oral', 'adult', 144, 'dose', 1000, 1000, 6, 4, 1000, 4000,
   '2 tablets (paracetamol 1000 mg with chlorpheniramine 4 mg and pseudoephedrine 60 mg) every 6 hours when needed, up to 8 tablets in 24 hours',
   'قرصان (باراسيتامول ١٠٠٠ مجم مع كلورفينيرامين ٤ مجم وسودوإيفيدرين ٦٠ مجم) كل ٦ ساعات عند الحاجة، بحد أقصى ٨ أقراص في ٢٤ ساعة',
   'Chlorpheniramine with paracetamol and pseudoephedrine, the 500 mg / 2 mg / 30 mg tablet. Dosed by the paracetamol component with the other two figures alongside it, as the labels state all three in one tablet. Fever N Flu (catalogue row 4022), Cold Stop-N (row 56964) and Coldvaba (row 58760) all state the same: adults and children 12 years and over take 2 tablets with water every 6 hours when needed, up to a maximum of 8 tablets in 24 hours, and it is not for children under 12. Two tablets carry 1000 mg paracetamol with 4 mg chlorpheniramine and 60 mg pseudoephedrine, and 8 tablets a day carry 4000 mg paracetamol, 16 mg chlorpheniramine and 240 mg pseudoephedrine. The 4000 mg daily paracetamol ceiling is the reason the labels stop at 8 tablets, so the maximum is stated as the labels state it.',
   'كلورفينيرامين مع باراسيتامول وسودوإيفيدرين، قرص ٥٠٠ مجم / ٢ مجم / ٣٠ مجم. تُحسب الجرعة على مكوّن الباراسيتامول مع ذكر الرقمين الآخرين إلى جانبه، لأن النشرات تذكر الثلاثة في قرص واحد. تذكر Fever N Flu (صف ٤٠٢٢) و Cold Stop-N (صف ٥٦٩٦٤) و Coldvaba (صف ٥٨٧٦٠) الأمر نفسه: يتناول البالغون والأطفال من ١٢ سنة قرصين مع الماء كل ٦ ساعات عند الحاجة، بحد أقصى ٨ أقراص في ٢٤ ساعة، وهو غير مخصص لمن هم دون ١٢ سنة. والقرصان يحملان ١٠٠٠ مجم باراسيتامول مع ٤ مجم كلورفينيرامين و ٦٠ مجم سودوإيفيدرين، و٨ أقراص يوميًا تحمل ٤٠٠٠ مجم باراسيتامول و١٦ مجم كلورفينيرامين و٢٤٠ مجم سودوإيفيدرين. وسقف الباراسيتامول اليومي ٤٠٠٠ مجم هو سبب توقف النشرات عند ٨ أقراص، فالحكم مذكور كما تذكره النشرات.',
   'Egyptian leaflet - Fever N Flu (catalogue row 4022)', 'Fever N Flu', 'Dosage and administration',
   'Take 2 tablets with water every 6 hours as needed, up to a maximum of 8 tablets within 24 hours.', '2026-12-08',
   'approved', 'combination', 3, 'per_dose', 1, 4, 'cold_flu', 'Cold and flu symptoms with nasal congestion',
   'أعراض البرد والأنفلونزا مع احتقان الأنف', 'oral_solid', 2, 'mg'),
  (372, 'chlorpheniramine_paracetamol_pseudoephedrine', 'Chlorpheniramine + Paracetamol + Pseudoephedrine', 'oral', 'adult', 144, 'dose', 650, 650, 8, 3, 650, 1950,
   '1 tablet (paracetamol 650 mg with chlorpheniramine 4 mg and pseudoephedrine 60 mg) three times a day, maximum 3 tablets a day',
   'قرص واحد (باراسيتامول ٦٥٠ مجم مع كلورفينيرامين ٤ مجم وسودوإيفيدرين ٦٠ مجم) ثلاث مرات يوميًا، بحد أقصى ٣ أقراص يوميًا',
   'Chlorpheniramine with paracetamol and pseudoephedrine, the 650 mg / 4 mg / 60 mg tablet. Dosed by the paracetamol component with the other two figures alongside it. RhinoCalm (catalogue row 82400), Congestal Day (row 80912) and Glasbiflu (row 79041) all state the same: adults and children 12 years and over take one tablet three times a day, and the daily maximum is three tablets. Three tablets carry 1950 mg paracetamol with 12 mg chlorpheniramine and 180 mg pseudoephedrine. The labels also say to swallow the tablet whole, and that the score line is only to make swallowing easier, not for splitting the dose.',
   'كلورفينيرامين مع باراسيتامول وسودوإيفيدرين، قرص ٦٥٠ مجم / ٤ مجم / ٦٠ مجم. تُحسب الجرعة على مكوّن الباراسيتامول مع ذكر الرقمين الآخرين إلى جانبه. تذكر RhinoCalm (صف ٨٢٤٠٠) و Congestal Day (صف ٨٠٩١٢) و Glasbiflu (صف ٧٩٠٤١) الأمر نفسه: يتناول البالغون والأطفال من ١٢ سنة قرصًا واحدًا ثلاث مرات يوميًا، والحد الأقصى اليومي ثلاثة أقراص. والثلاثة أقراص تحمل ١٩٥٠ مجم باراسيتامول مع ١٢ مجم كلورفينيرامين و١٨٠ مجم سودوإيفرين. وتذكر النشرات أيضًا بلع القرص كاملًا، وأن خط الانقسام لتسهيل البلع فقط وليس لتقسيم الجرعة.',
   'Egyptian leaflet - RhinoCalm (catalogue row 82400)', 'RhinoCalm', 'Dosage and administration',
   'Adults and children 12 years and over: take one tablet three times a day; the highest daily dose must not be more than three tablets/day.', '2026-12-08',
   'approved', 'combination', 3, 'per_dose', 1, 3, 'cold_flu', 'Cold and flu symptoms with nasal congestion',
   'أعراض البرد والأنفلونزا مع احتقان الأنف', 'oral_solid', 2, 'mg');

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
values
  (371, 'Egyptian leaflet - Fever N Flu (catalogue row 4022)', 'Fever N Flu', 'Dosage and administration',
   'Take 2 tablets with water every 6 hours as needed, up to a maximum of 8 tablets within 24 hours.',
   '2 tablets every 6 hours, max 8 a day', true, 'written from the leaflet dosage section'),
  (371, 'Egyptian leaflet - Cold Stop-N (catalogue row 56964)', 'Cold Stop-N', 'Dosage and administration',
   'Adults and children 12 years and over: 2 tablets with water every 6 hours when needed, no more than 8 tablets in 24 hours.',
   '2 tablets every 6 hours, max 8 a day', true, 'written from the leaflet dosage section'),
  (371, 'Egyptian leaflet - Coldvaba (catalogue row 58760)', 'Coldvaba', 'Dosage and administration',
   'Adults and children 12 years and over: take 2 film coated tablets with water every 6 hours when needed. Do not take more than 8 film coated tablets in 24 hours.',
   '2 tablets every 6 hours, max 8 a day', true, 'written from the leaflet dosage section'),
  (372, 'Egyptian leaflet - RhinoCalm (catalogue row 82400)', 'RhinoCalm', 'Dosage and administration',
   'Adults and children 12 years and over: take one tablet three times a day; the highest daily dose must not be more than three tablets/day.',
   '1 tablet three times a day, max 3 a day', true, 'written from the leaflet dosage section'),
  (372, 'Egyptian leaflet - Congestal Day (catalogue row 80912)', 'Congestal Day', 'Dosage and administration',
   'Adults and children from 12 years: one tablet three times a day; the daily maximum is 3 tablets.',
   '1 tablet three times a day, max 3 a day', true, 'written from the leaflet dosage section'),
  (372, 'Egyptian leaflet - Glasbiflu (catalogue row 79041)', 'Glasbiflu', 'Dosage and administration',
   'Adults and children 12 years and over: take one tablet three times daily; the maximum daily dosage should not exceed three tablets/day.',
   '1 tablet three times a day, max 3 a day', true, 'written from the leaflet dosage section');

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('chlorpheniramine_paracetamol_pseudoephedrine', 'Moataz Younes', '2026-12-08T07:56:00+00:00', 2,
  'Approved by the user''s own instruction: WhatsApp message from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"): write and approve in the same pass. Seventh combination key of the tranche, two rules inside it because the labels state two different tablet strengths with different daily maximums. Executed by the agent on that instruction; not an agent clinical decision.');

update public.dose_product_map set rule_key = 'chlorpheniramine_paracetamol_pseudoephedrine', rule_applies = true
 where product_id in (4022, 56964, 58760, 60509, 78388, 80390, 80900, 81309, 78953, 79041, 80912, 82400);
