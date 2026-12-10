-- dose-0090: the 14:1 amoxicillin/clavulanate dose band (rule 383), and the E-Moxclav 2379 row rename.
--
-- Why this rule exists: the 600 mg/42.9 mg per 5 mL suspension is a 14:1 formulation, and the two
-- ratio rules already in the table (193 = 7:1 at 25-45 mg/kg/day, 194 = 4:1 at 20-40 mg/kg/day) do
-- not describe it. Until now product 60909 (Mediclave 642.9) fell to rule 195, which carries no
-- ratio, so its dose figure was right only by luck of a generic band.
--
-- Two Egyptian leaflets state the same figures independently, which is what the gate requires:
--   Mediclave 642.9 mg/5 mL, Pharma Stars, EDA 37649, section 4.2:
--     "The recommended dose of MEDICLAVE oral suspension is 90 mg/6.4 mg/kg/day, divided into two
--      doses."  Children aged over 3 months, under 40 kg.
--   New-Clav Extra Strength 600/42.9, al andalous, EDA 25251, section 2:
--     "the recommended dose of New-Clav Extra Strength 600 is 90 mg/kg/day divided every 12 hours
--      ... This dose provides 6.4 mg/kg/day of the clavulanic acid component."  3 months to 12
--     years, up to 40 kg, 10 days in acute otitis media.
--
-- Written and approved in one pass under the owner's standing delegation (WhatsApp
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, "اكتب واعتمد مباشرة",
-- 2026-12-08 08:35:48 EET), on main's explicit decision at 11:36 EET. Rules 193 and 194 are
-- untouched; the ingredient approval row moves to rules_version 3 with both instructions named.

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population,
  age_min_months, age_max_months, weight_max_kg, per, mg_per_kg_low, mg_per_kg_high,
  interval_hours, max_doses_per_day, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved,
  review_status, rule_scope, required_ingredient_count, dose_basis, doses_per_day_min,
  doses_per_day_max, indication_key, indication_en, indication_ar, form_filter,
  strength_ratio, rules_version, dose_unit)
values (383, 'amoxicillin_clavulanate', 'Amoxicillin + Clavulanic acid', 'oral', 'child',
  3, 144, 40, 'per_day', 90, 90,
  12, 2,
  '90 mg/kg per day of the amoxicillin component (6.4 mg/kg per day of clavulanic acid), divided every 12 hours',
  '٩٠ مجم/كجم يوميًا من مكوّن الأموكسيسيلين (٦٫٤ مجم/كجم يوميًا من حمض الكلافولانيك)، مقسمة كل ١٢ ساعة',
  'The high-dose regimen for the 14:1 suspensions (600 mg amoxicillin with 42.9 mg clavulanic acid per 5 mL). Two Egyptian leaflets state it independently: Mediclave 642.9 mg/5 mL (EDA 37649) and New-Clav Extra Strength 600/42.9 (al andalous, EDA 25251). Children 3 months to 12 years, up to 40 kg. Doses are of the amoxicillin component. The 7:1 rule (193) and the 4:1 rule (194) are unchanged.',
  'نظام الجرعة العالية لمعلقات ١٤:١ (٦٠٠ مجم أموكسيسيلين مع ٤٢٫٩ مجم حمض كلافولانيك لكل ٥ مل). تذكره نشرتان مصريتان باستقلال: Mediclave 642.9 (هيئة الدواء ٣٧٦٤٩) وNew-Clav Extra Strength 600/42.9 (الاندلس، هيئة الدواء ٢٥٢٥١). للأطفال من ٣ أشهر إلى ١٢ سنة حتى ٤٠ كجم. الجرعات على مكوّن الأموكسيسيلين.',
  'Egyptian leaflets - Mediclave 642.9 mg/5 mL (EDA 37649) and New-Clav Extra Strength 600/42.9 (EDA 25251)',
  'Mediclave 642.9 mg powder for oral suspension (Pharma Stars); New-Clav Extra Strength 600/42.9 (al andalous)',
  'Dosage and method of administration - children',
  '90 mg/6.4 mg/kg/day, divided into two doses', '2026-12-08',
  'approved', 'combination', 2, 'per_day', 2, 2,
  'acute_otitis_media', 'Acute otitis media, high-dose 14:1 formulation', 'التهاب الأذن الوسطى الحاد، تركيبة ١٤:١ عالية الجرعة',
  'oral_any', '14:1', 3, 'mg');

insert into public.dose_rule_source (rule_id, publisher, product_title, setid, section, quote, dose_summary, agrees, recorded_by) values
 (383, 'Egyptian leaflet - Mediclave 642.9 mg/5 mL (catalogue row 60909)',
  'Mediclave 642.9 mg powder for oral suspension, Pharma Stars, EDA 37649', 'catalogue:60909',
  '4.2 Dose and method of administration - Children <40 kg (aged >3 months)',
  'The recommended dose of MEDICLAVE oral suspension is 90 mg/6.4 mg/kg/day, divided into two doses.',
  '90 mg amoxicillin + 6.4 mg clavulanic acid per kg per day, divided every 12 hours', true,
  'agent: amoxicillin_clavulanate 14:1 rule 383'),
 (383, 'Egyptian leaflet - New-Clav Extra Strength 600/42.9 (EDA 25251)',
  'New-Clav Extra Strength 600/42.9 amoxicillin/clavulanic acid powder for oral suspension, al andalous, EDA 25251', 'eda:25251',
  '2. Dosage and administration - paediatric patients 3 months to 12 years, up to 40 kg',
  'the recommended dose of New-Clav Extra Strength 600 is 90 mg/kg/day divided every 12 hours ... This dose provides 6.4 mg/kg/day of the clavulanic acid component',
  '90 mg/kg per day of amoxicillin divided every 12 hours, providing 6.4 mg/kg/day of clavulanic acid', true,
  'agent: amoxicillin_clavulanate 14:1 rule 383');

-- The ingredient approval row moves to rules_version 3 and names both of the owner's instructions.
update public.dose_ingredient_approval
   set approved_by = 'Moataz Younes', approved_at = '2026-12-08T09:37:00+00:00', rules_version = 3,
       note = 'Rules 193 and 194 (7:1 and 4:1 bands) approved on his WhatsApp of 2026-12-07 15:26 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FEQ0NBNjYzREZDOUZDQkM2ODAA. Rule 383 (14:1, 90/6.4 mg/kg/day) written and approved in one pass under his standing delegation, WhatsApp 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, on main''s decision of 2026-12-08 11:36 EET, from two independent Egyptian leaflets: Mediclave 642.9 (EDA 37649) and New-Clav Extra Strength 600/42.9 (EDA 25251).'
 where ingredient_key = 'amoxicillin_clavulanate';

-- Product 2379 E-Moxclav 875/125: the second active was stored with the leaflet's carrier wording
-- ("Clavulanic acid potassium clavulanate with microcrystalline cellulose 125 mg"), which reads like
-- an excipient and would be deleted by the next excipient sweep. Renamed to the active it is.
-- Strength and position unchanged.
update public.product_ingredients
   set ingredient_en = 'Clavulanate potassium'
 where product_id = 2379 and ingredient_en like 'Clavulanic acid potassium clavulanate%';
