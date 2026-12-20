-- dose-0048: metronidazole gets its intravenous rule, and 16 infusions come alive.
--
-- Metroflag (catalogue row 5535) states 100 mL containing 500 mg every eight hours for adults and children over 12
-- years. Metronidazole - United Group Pharma (row 756) states 500 mg every 8 hours after a loading dose, with 1000 to
-- 1500 mg as a single prophylactic dose before surgery. Rule 361 carries 500 mg every 8 hours, 1.5 g a day, and both
-- labels cap the total at 4 g in 24 hours.
--
-- Rows 56798 and 70119 stay refused: neither has a strength in the catalogue's ingredient data.
--
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").

insert into public.dose_rule (id, ingredient_key, ingredient_label, route, population, age_min_months, per, fixed_mg_low,
  fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, freq_en, freq_ar, note_en, note_ar,
  source_publisher, source_title, source_section, source_quote, source_retrieved, review_status, rule_scope,
  required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max, indication_key, indication_en,
  indication_ar, form_filter, rules_version, dose_unit)
values
  (361, 'metronidazole', 'Metronidazole', 'iv', 'adult', 216, 'dose', 500, 500, 8, 3, 500, 1500,
   '500 mg by intravenous infusion every 8 hours, 1.5 g a day',
   '٥٠٠ مجم بالتسريب الوريدي كل ٨ ساعات، ١٫٥ جم يوميًا',
   'Metronidazole 500 mg/100 ml solution for infusion, run in over 20 to 60 minutes at about 5 ml a minute. Metroflag (catalogue row 5535) states 100 ml containing 500 mg every eight hours for adults and children over 12 years; Metronidazole - United Group Pharma (row 756) states the same 500 mg every 8 hours after a loading dose, and gives 1000 to 1500 mg as a single dose 30 to 60 minutes before surgery for prophylaxis, or 500 mg at induction followed by 500 mg every 8 hours. Both labels cap the total at 4 g in 24 hours. Children under 12 are dosed by weight in the same labels, 7.5 mg/kg a dose.',
   'ميترونيدازول ٥٠٠ مجم/١٠٠ مل محلول للتسريب، يُعطى على مدى ٢٠ إلى ٦٠ دقيقة بمعدل ٥ مل في الدقيقة تقريبًا. تذكر Metroflag (صف ٥٥٣٥) ١٠٠ مل تحتوي ٥٠٠ مجم كل ثماني ساعات للبالغين والأطفال فوق ١٢ سنة؛ وتذكر Metronidazole - United Group Pharma (صف ٧٥٦) المقدار نفسه ٥٠٠ مجم كل ٨ ساعات بعد جرعة تحميل، وتعطي ١٠٠٠ إلى ١٥٠٠ مجم جرعة واحدة قبل الجراحة بـ ٣٠ إلى ٦٠ دقيقة للوقاية، أو ٥٠٠ مجم عند بدء التخدير ثم ٥٠٠ مجم كل ٨ ساعات. وتحدد النشرتان الإجمالي بـ ٤ جم في ٢٤ ساعة. ويُعطى الأطفال تحت ١٢ سنة بالوزن ٧٫٥ مجم/كجم للجرعة.',
   'Egyptian leaflet - Metroflag (catalogue row 5535)', 'Metroflag', 'Dosage and administration',
   'Adults and children over 12 years: 100 mL containing 500 mg metronidazole by intravenous infusion every eight hours. Children under 12 years: as for adults, but a single intravenous dose is based on 1.5 mL (7.5 mg metronidazole) / kg body weight.', '2026-12-08', 'pending', 'single_ingredient', 1, 'per_dose', 3, 3,
   'anaerobic_infection_iv',
   'Anaerobic infection and surgical prophylaxis, intravenous',
   'العدوى اللاهوائية والوقاية الجراحية، وريديًا',
   'injection', 2, 'mg')
on conflict (id) do nothing;

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
values
  (361, 'Egyptian leaflet - Metroflag (catalogue row 5535)', 'Metroflag', 'Dosage and administration',
   'Adults and children over 12 years: 100 mL containing 500 mg metronidazole by intravenous infusion every eight hours. Children under 12 years: as for adults, but a single intravenous dose is based on 1.5 mL (7.5 mg metronidazole) / kg body weight.', '500 mg every 8 hours', true, 'written from the leaflet dosage section'),
  (361, 'Egyptian leaflet - Metronidazole - United Group Pharma (catalogue row 756)', 'Metronidazole - United Group Pharma', 'Dosage and administration',
   'Adults: a single intravenous injection of 1000 mg - 1500 mg given 30-60 minutes before the operation, or else 500 mg right before, during or after the operation, followed by 500 mg every 8 hours.', '500 mg every 8 hours', true, 'written from the leaflet dosage section')
on conflict (rule_id, publisher, (coalesce(setid, ''))) do nothing;

update public.dose_rule set review_status = 'approved' where id = 361;

update public.dose_ingredient_approval
set approved_by = 'Moataz Younes',
    approved_at = '2026-12-08T07:14:40+00:00',
    note = note || ' Re-approved 2026-12-08 after rule 361 was added for the intravenous form, on his message of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"): write and approve in the same pass.'
where ingredient_key = 'metronidazole';

-- The form correction: catalogue row 5665 (Flagicure) is a 500 mg vaginal tablet whose map row was classified as an
-- injection. It is moved to the vaginal class and left refused.
update public.dose_product_map set form_class = 'vaginal' where product_id = 5665;


update public.dose_product_map set rule_applies = true
where rule_key = 'metronidazole' and form_class = 'injection' and rule_applies = false and form_note is null
  and product_id in (
    342, 756, 762, 2048, 2272, 5535, 5645, 56360, 56362, 56898,
    56949, 58020, 58129, 58745, 59843, 80748);

-- Verification: dose_approval_public reads metronidazole 3 and 3 approved, and products calculating rises by 16.
