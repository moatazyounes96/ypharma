-- dose-0115: rule 387, ondansetron 8 mg per dose oral liquid (8 mg twice a day),
-- so the three switched-on ondansetron syrups stop printing nothing.
--
-- The three syrups are 4 mg/5 mL products (catalogue rows 62009, 62010, 62012 Schizoswab,
-- 78828 Jonda). They had no rule because rule 354 is written for oral solids only.
--
-- Two documents state these numbers:
--   Jonda 4 mg/5 mL syrup, Egyptian leaflet, EDA 34843, approved 5/11/2025, section 4.2:
--   "For oral administration: 10 ml (8 mg) taken 1 to 2 hours before chemotherapy or radiation
--   treatment, followed by 10 ml (8 mg) every 12 hours for a maximum of 5 days" and
--   "The recommended dose for oral administration is 10 ml (8 mg) to be taken twice daily."
--   Danofran tablets, Egyptian leaflet (catalogue row 70), section 4.2, the same regimen for the
--   oral tablet: 8 mg 1 to 2 hours before, then 8 mg every 12 hours.
-- The numbers are rule 354's numbers exactly. Jonda is 4 mg/5 mL, so 8 mg prints as 10 mL.
--
-- Owner authority: standing delegation, WhatsApp wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0
-- RjQ3NDk1NzUxQzkA, "اكتب واعتمد مباشرة", 2026-12-08 08:35:48 EET.

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population,
  age_min_months, age_max_months, per, fixed_mg_low, fixed_mg_high, interval_hours,
  max_doses_per_day, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved,
  review_status, reviewed_by, reviewed_at, rule_scope, required_ingredient_count, dose_basis,
  doses_per_day_min, doses_per_day_max, indication_key, indication_en, indication_ar,
  form_filter, rules_version, dose_unit)
values (387, 'ondansetron', 'Ondansetron', 'oral', 'adult',
  216, null, 'dose', 8, 8, 12,
  2, 16,
  '8 mg 1 to 2 hours before chemotherapy or radiotherapy, then 8 mg every 12 hours for at most 5 days',
  '٨ مجم قبل العلاج الكيميائي أو الإشعاعي بساعة إلى ساعتين، ثم ٨ مجم كل ١٢ ساعة لمدة ٥ أيام على الأكثر',
  'The oral liquid rule for ondansetron, the same numbers as the tablet rule 354. Jonda 4 mg/5 mL syrup (EDA 34843) states 10 mL (8 mg) 1 to 2 hours before chemotherapy or radiotherapy, then 10 mL (8 mg) every 12 hours for up to 5 days; the Danofran tablet leaflet states the same oral regimen. Two documents, one syrup and one tablet. The syrup is 4 mg/5 mL, so an 8 mg dose prints as 10 mL. The leaflet also allows a single 24 mg dose for highly emetogenic chemotherapy and a 32 mg total daily dose in that setting; this rule keeps the twice-a-day 8 mg regimen only.',
  'قاعدة أوندانسيترون للشراب، بنفس أرقام قاعدة الأقراص ٣٥٤. شراب جوندا ٤ مجم/٥ مل (هيئة الدواء ٣٤٨٤٣) يعطي ١٠ مل (٨ مجم) قبل العلاج بساعة إلى ساعتين ثم كل ١٢ ساعة حتى ٥ أيام، ونشرة أقراص دانوفران تعطي نفس النظام. مستندان، شراب وقرص. الشراب ٤ مجم/٥ مل، فتُطبع جرعة ٨ مجم ١٠ مل. النشرة تسمح أيضًا بجرعة واحدة ٢٤ مجم للعلاج شديد التقيؤ وبحد ٣٢ مجم يوميًا في هذه الحالة، وهذه القاعدة تبقي نظام ٨ مجم مرتين يوميًا فقط.',
  'Egyptian leaflets - Jonda 4 mg/5 mL syrup (EDA 34843) and Danofran tablets (catalogue row 70)',
  'Jonda 4 mg/5 mL syrup (EDA 34843); Danofran 8 mg tablets',
  '4.2 Posology and method of administration - adults',
  'For oral administration: 10 ml (8 mg) taken 1 to 2 hours before chemotherapy or radiation treatment, followed by 10 ml (8 mg) every 12 hours for a maximum of 5 days. / recommended oral dose is 8mg taken 1 to 2 hours before chemotherapy or radiation treatment, followed by 8 mg every 12 hours',
  '2026-12-08',
  'pending', 'Moataz Younes (WhatsApp 2026-12-08 08:35:48 EET)', '2026-12-08T10:53:00+00:00',
  'single', 1, 'per_dose', 2, 2,
  'chemo_cinv', 'Chemotherapy-induced nausea and vomiting, oral liquid', 'الغثيان والقيء من العلاج الكيميائي، شراب',
  'oral_liquid', 3, 'mg');

insert into public.dose_rule_source (rule_id, publisher, product_title, setid, section, quote, dose_summary, agrees, recorded_by) values
 (387, 'Egyptian leaflet - Jonda 4 mg/5 mL syrup (catalogue row 78828)',
  'Jonda 4 mg/5 mL syrup, Egyptian leaflet, EDA 34843, approved 5/11/2025', 'catalogue:78828',
  '4.2 Posology and method of administration - adults, chemotherapy and radiotherapy induced nausea and vomiting',
  'For oral administration: 10 ml (8 mg) taken 1 to 2 hours before chemotherapy or radiation treatment, followed by 10 ml (8 mg) every 12 hours for a maximum of 5 days.',
  '8 mg (10 mL) then 8 mg every 12 hours, up to 5 days', true,
  'agent: ondansetron oral liquid rule 387'),
 (387, 'Egyptian leaflet - Danofran (catalogue row 70)',
  'Danofran 8 mg tablets, Egyptian leaflet', 'catalogue:70',
  '4.2 Posology and method of administration - adults',
  'The recommended oral dose is 8 mg taken 1 to 2 hours before chemotherapy or radiation treatment, followed by 8 mg every 12 hours for a maximum of 5 days.',
  '8 mg then 8 mg every 12 hours', true,
  'agent: ondansetron oral liquid rule 387');

update public.dose_rule set review_status = 'approved' where id = 387;

update public.dose_ingredient_approval set note = note || ' 2026-12-08 12:53 EET: rule 387 added, the oral liquid form, 8 mg twice a day, same numbers as rule 354, from Jonda 4 mg/5 mL syrup (EDA 34843) and the Danofran tablet leaflet.'
 where ingredient_key = 'ondansetron';

select id, ingredient_key, form_filter, fixed_mg_low, interval_hours, max_daily_mg, review_status, rules_version from public.dose_rule where id = 387;
