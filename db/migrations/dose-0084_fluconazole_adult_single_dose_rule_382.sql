-- dose-0084: rule 382, the adult fluconazole single dose, and the fluconazole approval row re-recorded for the new version.
--
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"), the standing delegation
-- to write and approve in one pass. The ingredient's earlier approval (rule 214, 2026-12-07 15:26 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FEQ0NBNjYzREZDOUZDQkM2ODAA, "تمام اعتمد الجرعات") is kept and named in the
-- re-recorded row; nothing about rule 214 changes.
--
-- Two independent Egyptian documents state the same number:
--   Candurazole (Tabuk Trading, EDA, approved 16/2/2025, catalogue row 68832), adults table:
--     "Genital candidiasis - Acute vaginal: 150 mg, Single dose."
--   Treflucan (EDA 21190, catalogue row 1499), adults table:
--     "Genital candidiasis - Acute vaginal candidiasis 150 mg Single dose"
-- Treflucan also states: "For doses other than 150 mg uses another suitable pharmaceutical product", which is why
-- the rule carries unit_strength_mg 150 and applies to the 150 mg capsule only.
--
-- An adult single dose and a paediatric mg/kg band are two rules, not one rule with two bands: rule 214 stays exactly
-- as it was (child, 6 months and over, 6 mg/kg on day 1 then 3 mg/kg once daily) and this rule sits beside it.
-- Recurrent vaginal candidiasis (four or more episodes a year, 150 mg every third day for three doses then weekly)
-- and every other fluconazole indication are deliberately not covered here.
--
-- 17 products are live 150 mg fluconazole capsules; they now resolve to both rules. The count does not move (3,435),
-- because the switch was already on for them.
insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, per,
  fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg,
  freq_en, freq_ar, note_en, note_ar, source_publisher, source_title, source_section, source_quote, source_retrieved,
  review_status, rule_scope, required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max,
  indication_key, indication_en, indication_ar, form_filter, unit_strength_mg, age_floor_assumed, rules_version, dose_unit)
values (382, 'fluconazole', 'Fluconazole', 'oral', 'adult', 216, 'dose',
  150, 150, null, 1, 150, 150,
  'One 150 mg capsule as a single dose',
  'كبسولة واحدة ١٥٠ مجم جرعة واحدة',
  'Acute vaginal candidiasis: one 150 mg capsule as a single dose. Candurazole (Tabuk Trading, EDA, approved 16/2/2025) states ''Genital candidiasis - Acute vaginal: 150 mg, single dose'' and Treflucan (EDA 21190) states the same row, ''Genital candidiasis - Acute vaginal candidiasis 150 mg Single dose''. Recurrent vaginal candidiasis (four or more episodes a year) is a different regimen, 150 mg every third day for three doses on days 1, 4 and 7 followed by 150 mg once weekly, and is not covered here; nor are oropharyngeal, oesophageal, cryptococcal or dermatophyte infections, which have their own regimens. Treflucan states that for doses other than 150 mg another product should be used, so this rule is for the 150 mg capsule only. The paediatric mg/kg rule (214) is separate and unchanged.',
  'التهاب المهبل بالمبيضات الحاد: كبسولة واحدة ١٥٠ مجم جرعة واحدة. تذكر Candurazole (التابعة لشركة تبوك، هيئة الدواء المصرية، معتمدة ١٦/٢/٢٠٢٥) صف «Genital candidiasis - Acute vaginal: 150 mg, single dose»، وتذكر Treflucan (هيئة الدواء ٢١١٩٠) الصف نفسه: «Genital candidiasis - Acute vaginal candidiasis 150 mg Single dose». الالتهاب المتكرر (أربع مرات أو أكثر في السنة) له نظام مختلف: ١٥٠ مجم كل ثالث يوم لثلاث جرعات في الأيام ١ و٤ و٧ ثم ١٥٠ مجم مرة أسبوعيًا، ولا تشمله هذه القاعدة؛ وكذلك التهاب الفم والمريء وداء المبيضات الجهازي والعدوى الجلدية بالفطريات، ولكل منها نظامها. وتذكر Treflucan أنه لجرعات غير ١٥٠ مجم يُستخدم مستحضر آخر، فهذه القاعدة لكبسولة ١٥٠ مجم فقط. قاعدة الأطفال بالوزن (٢١٤) منفصلة ولم تتغير.',
  'Egyptian leaflet - Candurazole 150 mg hard capsules (catalogue row 68832)',
  'Candurazole (Tabuk Trading), EDA, approved 16/2/2025',
  'Posology and method of administration - Adults, genital candidiasis',
  'Genital candidiasis - Acute vaginal: 150 mg, single dose.', '2026-12-08',
  'pending', 'single_ingredient', 1, 'per_dose', 1, 1,
  'vaginal_candidiasis', 'Acute vaginal candidiasis', 'التهاب المهبل بالمبيضات، الحاد', 'oral_solid', 150, false, 3, 'mg');

insert into public.dose_rule_source (rule_id, publisher, product_title, setid, section, quote, dose_summary, agrees, recorded_by)
values
 (382, 'Egyptian leaflet - Candurazole 150 mg hard capsules (catalogue row 68832)',
  'Candurazole (Tabuk Trading), EDA, approved 16/2/2025', 'catalogue:68832',
  'Posology and method of administration - Adults, genital candidiasis',
  'Genital candidiasis - Acute vaginal: 150 mg, single dose.', '150 mg as a single dose', true,
  'agent: fluconazole adult rule 382'),
 (382, 'Egyptian leaflet - Treflucan (catalogue row 1499)',
  'Treflucan 150 mg hard gelatin capsules, EDA 21190', 'catalogue:1499',
  'Posology and method of administration - Adults, genital candidiasis',
  'Genital candidiasis - Acute vaginal candidiasis 150 mg Single dose', '150 mg as a single dose', true,
  'agent: fluconazole adult rule 382');

update public.dose_rule set review_status='approved' where id=382 and review_status='pending';

update public.dose_ingredient_approval
   set approved_at='2026-12-08T06:35:48+00:00', rules_version=3,
       note='Two approvals for this ingredient, both from the user''s own instructions on his verified number +201010012564. The paediatric mg/kg rule 214 was approved on his WhatsApp from 2026-12-07 15:26 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FEQ0NBNjYzREZDOUZDQkM2ODAA ("تمام اعتمد الجرعات"). The adult single-dose rule 382 was written and approved in one pass under his standing delegation, WhatsApp from 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"). Rule 382: acute vaginal candidiasis, one 150 mg capsule as a single dose, from two independent Egyptian leaflets that state the same number - Candurazole (Tabuk Trading, EDA, approved 16/2/2025) and Treflucan (EDA 21190). Rule 214 is unchanged.'
 where ingredient_key='fluconazole' and rules_version=2;
