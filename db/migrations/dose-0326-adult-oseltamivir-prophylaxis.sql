-- dose-0326: the adult oseltamivir prophylaxis rule, and the display text on the liver-risk qualifier.
--
-- Main's instruction of 2026-12-08 19:42 EET. Adult prophylaxis computed nothing: 223 to 226 are all child bands, so an
-- adult needing post-exposure prevention got no rule at all. The Egyptian Tamiflu leaflet in the catalogue states it in its
-- own words, so the rule is written from that row rather than from a non-Egyptian label.
--
-- Also here: rule 428's condition text becomes a phrase a pharmacist reads on a card instead of the row's cell fragment.
-- The cell text stays in the source quote.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

insert into public.dose_rule (
  id, ingredient_key, ingredient_label, route, population, age_min_months, weight_min_kg, per,
  fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg,
  freq_en, freq_ar, indication_key, indication_en, indication_ar,
  rule_scope, required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max,
  form_filter, rules_version, dose_unit, source_publisher, source_title, source_section,
  source_quote, source_retrieved, reviewed_by, reviewed_at, review_status, note_en, note_ar
) values (
  429, 'oseltamivir', 'Oseltamivir', 'oral', 'adult', 156, 40.1, 'day',
  75, 75, 24, 1, 75, 75,
  $f$75 mg once daily for 10 days$f$,
  $fa$٧٥ مجم مرة واحدة يوميًا لمدة ١٠ أيام$fa$,
  'influenza_prophylaxis',
  $ie$Influenza prophylaxis, 13 years and over, over 40 kg$ie$,
  $ia$وقاية من الإنفلونزا، ١٣ سنة وأكثر، أكثر من ٤٠ كجم$ia$,
  'single', 1, 'per_day', 1, 1,
  'oral_any', 8, 'mg',
  'Package leaflet dosage text carried in the Egyptian catalogue, row 1187', 'Tamiflu', 'Dosage and administration',
  $q$For post-exposure prevention in adults, adolescents 13 to 17 years, and body weight over 40 kg, give 75 mg oseltamivir once daily for 10 days, starting within 2 days of close contact.$q$,
  '2026-12-08', 'Moataz Younes', '2026-12-08T21:30:00+02:00', 'pending',
  $ne$Added 2026-12-08 on main's instruction: adult post-exposure prophylaxis had no rule, because the prophylaxis rules were all paediatric weight bands. The Egyptian Tamiflu leaflet in the catalogue states the adult regimen in its own words and that row is the source.$ne$,
  $na$أُضيفت ٢٠٢٦-١٢-٠٨ بناءً على تعليمات المستخدم: لم تكن هناك قاعدة للوقاية بعد التعرض للبالغين، فكل قواعد الوقاية كانت فئات وزن للأطفال. المصدر هو نص نشرة تاميفلو المصرية في الكتالوج.$na$
);

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by, source_type)
values (429, 'Package leaflet dosage text carried in the Egyptian catalogue, row 1187', 'Tamiflu', 'Dosage and administration',
        $sq$For post-exposure prevention in adults, adolescents 13 to 17 years, and body weight over 40 kg, give 75 mg oseltamivir once daily for 10 days, starting within 2 days of close contact.$sq$, $sd$75 mg once daily for 10 days, adults and adolescents 13 years and over$sd$, true, 'not_approved', 'catalogue_row_dosage_text');

update public.dose_rule
   set condition_en = 'Patient has extra risk factors for liver toxicity',
       condition_ar = 'لديه عوامل خطر إضافية لسمية الكبد',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T21:30:00+02:00'
 where id = 428;

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T21:30:00+02:00'
 where id in (428, 429);

select setval('dose_rule_id_seq', 429, true);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after dose-0326 on 2026-12-08 (adult oseltamivir prophylaxis rule 429; liver-risk qualifier text on rule 428). Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where id in (428, 429) group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
select ingredient_key, rule_count, approved_count from public.dose_approval_public where ingredient_key in ('oseltamivir','paracetamol');
select id, population, indication_key, fixed_mg_low, interval_hours, condition_ar from public.dose_rule where id in (428,429) order by id;
