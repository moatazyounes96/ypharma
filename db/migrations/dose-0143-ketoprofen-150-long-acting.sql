-- dose-0143: rule 396, ketoprofen 150 mg long-acting tablets, once daily, and two rows switched on.
--
-- Source: EDA-24118, Mepacofen 150 mg ketoprofen, "Long acting bisected tablets", prescribing
-- information, Dosage section, in its own words:
--   "Rheumatology - Long-term symptomatic treatment: 150 mg per day, either one single-dose tablet or
--    two doses of half-tablets"
--   "Short-term symptomatic treatment of acute attacks: 300 mg per day, ie two tablets of 150 mg in
--    2 divided doses"
--   Migraine: "Begin the treatment with one half-tablet of mepacofen 75 mg per crisis ... If the
--    75 mg dose is ineffective a 150 mg dose (mepacofen tablet) may be taken during a following
--    crisis"
-- The rule carries the long-term maintenance regimen the leaflet puts first: 150 mg once a day. The
-- acute 300 mg/day in two doses and the 75 mg migraine half-tablet are in the note, not invented
-- into the rule.
--
-- Rules 331, 332 and 333 are pending ketoprofen extended-release rules with no source recorded at
-- all. They are left exactly as they are; this rule is written fresh with its source rather than
-- editing a pending rule and firing the edit-reset trigger on a family that has four approved rules.
--
-- Switched on: 69304 ("Ketoprofen 150 mg per 1 tablet") and 69307 ("Ketoprofen 150 mg per 1
-- film-coated tablet"), both tablets, matching the leaflet's long-acting tablet form.
-- Held: 69305, "Ketoprofen 150 mg per 1 prolonged-release capsule" - a capsule is a different form
-- from the long-acting tablet this leaflet describes, so it waits for its own leaflet.

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population,
  age_min_months, age_max_months, per, fixed_mg_low, fixed_mg_high, interval_hours,
  max_doses_per_day, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved,
  review_status, reviewed_by, reviewed_at, rule_scope, required_ingredient_count, dose_basis,
  doses_per_day_min, doses_per_day_max, indication_key, indication_en, indication_ar,
  form_filter, rules_version, dose_unit, unit_strength_mg)
values
(396, 'ketoprofen', 'Ketoprofen', 'oral', 'adult', 216, null, 'dose', 150, 150, 24, 1, 150,
 'One 150 mg long-acting tablet once a day, swallowed whole with a large glass of water',
 'قرص واحد ١٥٠ مجم ممتد المفعول مرة واحدة يوميًا، يُبلع كاملًا مع كوب كبير من الماء',
 'Long-acting bisected tablets. The same leaflet gives 300 mg a day in two divided doses for short-term treatment of acute attacks, and a 75 mg half-tablet at the start of a migraine crisis. Maintenance as printed: 150 mg once a day.',
 'أقراص ممتدة المفعول قابلة للقسم. النشرة نفسها تعطي ٣٠٠ مجم يوميًا على جرعتين للعلاج القصير للنوبات الحادة، ونصف قرص ٧٥ مجم في بداية نوبة الصداع النصفي. الجرعة المعروضة: ١٥٠ مجم مرة يوميًا.',
 'Egyptian leaflet - Mepacofen 150 mg long acting tablets (EDA 24118)', 'Mepacofen 150 mg ketoprofen',
 'Dosage - Rheumatology, long-term symptomatic treatment',
 'Rheumatology - Long-term symptomatic treatment: 150 mg per day, either one single-dose tablet or two doses of half-tablets.',
 '2026-12-08', 'pending',
 'Moataz Younes (WhatsApp 2026-12-08 08:35:48 EET); single documented label exception - Mepacofen 150 mg (EDA 24118)',
 '2026-12-08T12:15:00+00:00', 'single', 1, 'dose', 1, 1,
 'pain_inflammation_long_acting', 'Pain and inflammation, long-acting', 'الألم والالتهاب، ممتد المفعول',
 'oral_solid', 3, 'mg', 150);

insert into public.dose_rule_source (rule_id, publisher, product_title, setid, section, quote, dose_summary, agrees, recorded_by) values
 (396, 'Egyptian leaflet - Mepacofen 150 mg long acting tablets (EDA 24118)', 'Mepacofen 150 mg ketoprofen', 'eda:24118',
  'Dosage - Rheumatology, long-term symptomatic treatment',
  'Long-term symptomatic treatment: 150 mg per day, either one single-dose tablet or two doses of half-tablets.',
  '150 mg once a day', true, 'agent: ketoprofen long-acting rule 396');

update public.dose_rule set review_status = 'approved' where id = 396;

update public.dose_product_map set rule_applies = true,
  form_note = 'Strength and form confirmed from the leaflet: EDA-24118 Mepacofen 150 mg ketoprofen, long acting bisected tablets, 150 mg once a day.'
 where product_id in (69304, 69307);

select count(*) as on_rows from public.dose_product_map where product_id in (69304, 69307) and rule_applies;
