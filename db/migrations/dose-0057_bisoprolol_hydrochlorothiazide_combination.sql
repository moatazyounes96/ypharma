-- dose-0057: the fifth combination key of the tranche. Bisoprolol with hydrochlorothiazide, 15 products on.
--
-- Soprol (catalogue row 1420) and Bisocard Plus 5/12.5 (row 3496) state the same figures: 5 mg bisoprolol with 12.5 mg
-- hydrochlorothiazide once daily, raised if blood pressure does not fall enough to 10 mg with 25 mg once daily, taken in
-- the morning. Rule 369 carries it. Both labels say to titrate with the single components first and allow a direct switch
-- from monotherapy where clinically appropriate, and both prefer the lower dose in mild to moderate kidney impairment
-- because hydrochlorothiazide elimination falls.
--
-- The dose is stated by the bisoprolol component with the hydrochlorothiazide figure alongside it, as the labels state
-- both together in one tablet. Neither figure was computed from the other.
--
-- Left refused, on purpose: rows 3856, 5387, 74586, 74587 and 74588 carry 6.25 mg of hydrochlorothiazide, a strength the
-- two labels behind this rule do not state, so they need their own document; row 55930 (Bisoprozide) has an ingredient row
-- that lists bisoprolol twice at two strengths and needs the catalogue side to clean it first.
--
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, per, fixed_mg_low,
  fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved, review_status, rule_scope,
  required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, indication_key, indication_en,
  indication_ar, form_filter, rules_version, dose_unit)
values
  (369, 'bisoprolol_hydrochlorothiazide', 'Bisoprolol + Hydrochlorothiazide', 'oral', 'adult', 216, 'day', 5, 10, 24, 1, 10, 10,
   'Bisoprolol 5 mg with hydrochlorothiazide 12.5 mg once daily, raised if needed to 10 mg with 25 mg once daily',
   'بيسوبرولول ٥ مجم مع هيدروكلوروثيازيد ١٢٫٥ مجم مرة يوميًا، وتُرفع عند الحاجة إلى ١٠ مجم مع ٢٥ مجم مرة يوميًا',
   'Bisoprolol with hydrochlorothiazide, for patients whose blood pressure is not controlled on either medicine alone. Soprol (catalogue row 1420) and Bisocard Plus 5/12.5 (row 3496) state the same figures: the usual dose is 5 mg bisoprolol with 12.5 mg hydrochlorothiazide once daily, raised if blood pressure does not fall enough to 10 mg bisoprolol with 25 mg hydrochlorothiazide once daily, taken in the morning. Both say to titrate with the single components first, and both allow a direct switch from monotherapy where that is clinically appropriate. In mild to moderate kidney impairment both say the lower dose is preferable because hydrochlorothiazide elimination falls. The published range is the bisoprolol component, 5 to 10 mg once daily, with the hydrochlorothiazide figure stated as the labels state it, 12.5 to 25 mg, because the two move together in this tablet.',
   'بيسوبرولول مع هيدروكلوروثيازيد، لمن لم يُضبط ضغطه بأي من الدواءين وحده. تذكر Soprol (صف ١٤٢٠) و Bisocard Plus 5/12.5 (صف ٣٤٩٦) الأرقام نفسها: الجرعة المعتادة ٥ مجم بيسوبرولول مع ١٢٫٥ مجم هيدروكلوروثيازيد مرة يوميًا، وتُرفع إذا لم ينخفض الضغط بما يكفي إلى ١٠ مجم بيسوبرولول مع ٢٥ مجم هيدروكلوروثيازيد مرة يوميًا، تُؤخذ صباحًا. وتذكران ضبط الجرعة بالمكونين المنفصلين أولًا، وتسمحان بالتحويل المباشر من العلاج الأحادي عندما يكون ذلك مناسبًا سريريًا. وفي القصور الكلوي البسيط إلى المتوسط تفضل النشرتان الجرعة الأقل لأن إخراج الهيدروكلوروثيازيد يقل. والمدى المنشور هو مكوّن البيسوبرولول ٥ إلى ١٠ مجم مرة يوميًا، مع ذكر رقم الهيدروكلوروثيازيد كما تذكره النشرتان ١٢٫٥ إلى ٢٥ مجم لأنهما يتحركان معًا في هذا القرص.',
   'Egyptian leaflet - Soprol (catalogue row 1420)', 'Soprol', 'Dosage and administration',
   'The usual dose is 5 mg bisoprolol and 12.5 mg hydrochlorothiazide once daily (1 film-coated tablet of Soprol Plus 5 mg/12.5 mg). If blood pressure does not fall enough, the dose may be raised to 10 mg bisoprolol and 25 mg hydrochlorothiazide once daily (2 film-coated tablets of Soprol Plus 5 mg/12.5 mg).', '2026-12-08', 'pending', 'combination', 2, 'per_day', 1, 1,
   'hypertension', 'Hypertension not controlled on either component alone',
   'ارتفاع ضغط الدم غير المضبوط بأي من المكونين وحده',
   'oral_solid', 2, 'mg')
on conflict (id) do nothing;

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
values
  (369, 'Egyptian leaflet - Soprol (catalogue row 1420)', 'Soprol', 'Dosage and administration',
   'The usual dose is 5 mg bisoprolol and 12.5 mg hydrochlorothiazide once daily (1 film-coated tablet of Soprol Plus 5 mg/12.5 mg). If blood pressure does not fall enough, the dose may be raised to 10 mg bisoprolol and 25 mg hydrochlorothiazide once daily (2 film-coated tablets of Soprol Plus 5 mg/12.5 mg).', '5/12.5 mg once daily, up to 10/25 mg', true, 'written from the leaflet dosage section'),
  (369, 'Egyptian leaflet - Bisocard Plus 5/12.5 (catalogue row 3496)', 'Bisocard Plus 5/12.5',
   'Dosage and administration', 'The usual dose is 5 mg bisoprolol and 12.5 mg hydrochlorothiazide once daily (1 film-coated tablet of Bisocard plus 5 mg/12.5 mg or 1/2 film-coated tablet of Bisocard plus 10 mg/25 mg). If blood pressure does not fall enough, the dose may be raised to 10 mg bisoprolol and 25 mg hydrochlorothiazide once daily.', '5/12.5 mg once daily, up to 10/25 mg', true,
   'written from the leaflet dosage section')
on conflict (rule_id, publisher, (coalesce(setid, ''))) do nothing;

update public.dose_rule set review_status = 'approved' where id = 369;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('bisoprolol_hydrochlorothiazide', 'Moataz Younes', '2026-12-08T07:25:50+00:00', 2,
  'Approved by the user''s own instruction: WhatsApp message from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"): write and approve in the same pass. Fifth combination key of the tranche. The 6.25 mg hydrochlorothiazide strengths are left out because the two labels behind this rule state 12.5 and 25 mg only. Executed by the agent on that instruction; not an agent clinical decision.')
on conflict (ingredient_key) do nothing;

update public.dose_product_map set rule_key = 'bisoprolol_hydrochlorothiazide', rule_applies = true
where product_id in (1420, 1793, 3496, 3693, 3719, 4082, 5136, 5178, 5954, 6448, 6449, 6728, 59208, 74544, 74545);

-- Verification: dose_approval_public reads bisoprolol_hydrochlorothiazide 1 and 1, and products calculating rises by 15.
