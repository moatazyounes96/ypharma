-- dose-0082: rule 381 ezetimibe_atorvastatin, and the six Atozet/Atoreza products rekeyed onto it.
--
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"), which the standing
-- delegation covers: write and approve in one pass.
--
-- Two independent Egyptian documents state the same dose:
--   Atoreza (Marcyrl, EDA 32211) section 4.2: "The dose range of ATOREZA is 10/10 mg/day through 10/80 mg/day.
--     The typical dose is 10/10 mg once a day. Adjustment of dose should be made at intervals of 4 weeks or more."
--   Atozet (Organon Egypt, EDA 32465): "The recommended dose is one ATOZET tablet by mouth once a day."
-- Ezetimibe is 10 mg in every strength; the atorvastatin figure is 10, 20, 40 or 80 mg and follows the tablet dispensed.
--
-- The pack of each of the six rows comes from dose_product_map.strength_mg_per_unit, which for a combination holds the
-- varying component: 55393 is 40 (the 10/40 pack), and 55413, 80614, 80615, 80612 and 80613 are 10 (the 10/10 pack).
-- That is the same convention the other combinations follow (empagliflozin_linagliptin holds 10 or 25, ezetimibe_rosuvastatin
-- holds 5.2 or 10.4), so no pack had to be guessed.
insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, per,
  fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg,
  freq_en, freq_ar, note_en, note_ar, source_publisher, source_title, source_section, source_quote, source_retrieved,
  review_status, rule_scope, required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max,
  indication_key, indication_en, indication_ar, form_filter, age_floor_assumed, rules_version, dose_unit)
values (381, 'ezetimibe_atorvastatin', 'Ezetimibe + Atorvastatin', 'oral', 'adult', 216, 'day',
  10, 10, 24, 1, 10, 10,
  'One tablet once daily: ezetimibe 10 mg with atorvastatin 10, 20, 40 or 80 mg, whichever strength is dispensed',
  'قرص واحد مرة يوميًا: إيزيتيميب ١٠ مجم مع أتورفاستاتين ١٠ أو ٢٠ أو ٤٠ أو ٨٠ مجم، حسب القوة المصروفة',
  'Ezetimibe with atorvastatin, dosed by the tablet: one tablet once daily of whichever strength is dispensed, at any time of day, with or without food. Atoreza (catalogue rows 80612 and 80613) states the range as 10/10 mg a day through 10/80 mg a day with a typical dose of 10/10 mg once a day, and Atozet (rows 55393, 55413, 80614 and 80615) states one tablet by mouth once a day. Ezetimibe is 10 mg in every strength; atorvastatin is 10, 20, 40 or 80 mg, so the atorvastatin figure follows the tablet dispensed and is not calculated. Atoreza states that dose adjustment is made at intervals of 4 weeks or more, that with elbasvir or grazoprevir the dose must not exceed 10/20 mg a day, that the tablet is taken at least 2 hours before or 4 hours after a bile acid sequestrant, and that in homozygous familial hypercholesterolaemia the dose is 10/10 to 10/80 mg a day. Both leaflets say the combination is for patients already controlled on the same doses of the two medicines taken separately.',
  'إيزيتيميب مع أتورفاستاتين، وتُحسب الجرعة بالقرص: قرص واحد مرة يوميًا من القوة المصروفة، في أي وقت من اليوم، مع الطعام أو بدونه. تذكر Atoreza (الصفوف ٨٠٦١٢ و٨٠٦١٣) أن المدى من ١٠/١٠ مجم يوميًا إلى ١٠/٨٠ مجم يوميًا وأن الجرعة المعتادة ١٠/١٠ مجم مرة يوميًا، وتذكر Atozet (الصفوف ٥٥٣٩٣ و٥٥٤١٣ و٨٠٦١٤ و٨٠٦١٥) قرصًا واحدًا عن طريق الفم مرة يوميًا. الإيزيتيميب ١٠ مجم في كل القوى؛ والأتورفاستاتين ١٠ أو ٢٠ أو ٤٠ أو ٨٠ مجم، فتتبع جرعة الأتورفاستاتين القرص المصروف ولا تُحسب.',
  'Egyptian leaflet - Atoreza (catalogue rows 80612, 80613)', 'Atoreza', '4.2 Posology and method of administration',
  'The dose range of ATOREZA is 10/10 mg/day through 10/80 mg/day. The typical dose is 10/10 mg once a day.',
  '2026-12-08', 'pending', 'combination', 2, 'per_day', 1, 1,
  'hypercholesterolaemia', 'Hypercholesterolaemia, controlled on the same doses of the separate components',
  'ارتفاع الكوليسترول المضبوط على الجرعتين نفسيهما من المكونين المنفصلين', 'oral_solid', false, 2, 'mg');

insert into public.dose_rule_source (rule_id, publisher, product_title, setid, section, quote, dose_summary, agrees, recorded_by)
values
 (381, 'Egyptian leaflet - Atoreza (catalogue rows 80612, 80613)', 'Atoreza (Marcyrl), EDA 32211', 'catalogue:80612',
  '4.2 Posology and method of administration',
  'The dose range of ATOREZA is 10/10 mg/day through 10/80 mg/day. The typical dose is 10/10 mg once a day. Adjustment of dose should be made at intervals of 4 weeks or more.',
  '10/10 to 10/80 mg once a day, typical 10/10', true, 'agent: ezetimibe+atorvastatin rule 381'),
 (381, 'Egyptian leaflet - Atozet (catalogue rows 55393, 55413, 80614, 80615)', 'Atozet (Organon Egypt), EDA 32465', 'catalogue:55393',
  'Dosage and administration', 'The recommended dose is one ATOZET tablet by mouth once a day.',
  'One tablet once a day', true, 'agent: ezetimibe+atorvastatin rule 381');

update public.dose_rule set review_status='approved' where id=381 and review_status='pending';

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('ezetimibe_atorvastatin', 'Moataz Younes', '2026-12-08T06:35:48+00:00', 2,
 'Adult-only. Approval for the ezetimibe + atorvastatin combination, written and approved in one pass under his own instruction: WhatsApp from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"). Dose from two independent Egyptian leaflets: Atoreza (Marcyrl, EDA 32211) section 4.2 states the range 10/10 to 10/80 mg a day with a typical dose of 10/10 mg once a day and adjustment at 4-week intervals; Atozet (Organon Egypt, EDA 32465) states one tablet by mouth once a day. Ezetimibe is 10 mg in every strength; the atorvastatin figure follows the tablet.');

insert into public.product_ingredients (product_id, position, ingredient_en, strength_value, strength_unit, per_amount, origin)
select v.pid, v.pos, v.ing, v.sv, 'mg', 'film-coated tablet', 'leaflet composition line'
from (values
  (55393,1,'Ezetimibe','10'), (55393,2,'Atorvastatin','40'),
  (55413,1,'Ezetimibe','10'), (55413,2,'Atorvastatin','10'),
  (80614,1,'Ezetimibe','10'), (80614,2,'Atorvastatin','10'),
  (80615,1,'Ezetimibe','10'), (80615,2,'Atorvastatin','10'),
  (80612,1,'Ezetimibe','10'), (80612,2,'Atorvastatin','10'),
  (80613,1,'Ezetimibe','10'), (80613,2,'Atorvastatin','10')
) as v(pid,pos,ing,sv)
where not exists (select 1 from public.product_ingredients p where p.product_id = v.pid);

update public.dose_product_map set rule_key='ezetimibe_atorvastatin', form_class='solid',
       per_amount_text='film-coated tablet', rule_applies=true, is_combo=true, ingredient_count=2
 where product_id in (55393,55413,80614,80615,80612,80613) and rule_key='atorvastatin';
