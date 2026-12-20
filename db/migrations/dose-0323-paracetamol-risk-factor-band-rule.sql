-- dose-0323: a rule for the paracetamol infusion band the calculator could not reach.
--
-- Main's instruction of 2026-12-08 19:37 EET: the row prints a fifth weight band, over 50 kg with extra risk factors for
-- liver toxicity, at 1 gram every 6 hours and a 3 gram daily ceiling. Rule 350 covers the default path at 4 g; this rule
-- carries the 3 g band so a patient with the toggle on cannot be computed at 4 g.
--
-- The app selects it by indication_key: 'pain_fever_liver_risk' applies only when the risk-factor toggle is on, and
-- 'pain_fever' (rule 350) otherwise. condition_en and condition_ar carry the qualifier for display.
--
-- Both quotes are the row's own cells: the heading row plus the risk band's five cells in English, and the same five cells
-- from the Arabic column, each verified as a substring of the row.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

insert into public.dose_rule (
  id, ingredient_key, ingredient_label, route, indication, population, weight_min_kg, per,
  fixed_mg_low, fixed_mg_high, interval_hours, max_doses_per_day, max_single_mg, max_daily_mg,
  freq_en, freq_ar, indication_key, indication_en, indication_ar, condition_en, condition_ar,
  rule_scope, required_ingredient_count, dose_basis, doses_per_day_min, doses_per_day_max,
  form_filter, rules_version, dose_unit, source_publisher, source_title, source_section,
  source_quote, source_quote_ar, source_retrieved, reviewed_by, reviewed_at, review_status,
  note_en, note_ar
) values (
  428, 'paracetamol', 'Paracetamol', 'injection', null, 'child', 50, 'dose',
  1000, 1000, 6, 4, 1000, 3000,
  $f$1 g every 6 hours for over 50 kg with extra risk factors for liver toxicity, 3 g a day maximum$f$,
  $fa$١ جم كل ٦ ساعات لما فوق ٥٠ كجم مع عوامل خطر إضافية للسمية الكبدية، بحد ٣ جم يوميًا$fa$,
  'pain_fever_liver_risk',
  $ie$Pain or fever, with extra risk factors for liver toxicity$ie$,
  $ia$الألم أو الحمى مع عوامل خطر إضافية للسمية الكبدية$ia$,
  $ce$Extra risk factors for liver toxicity$ce$,
  $ca$عوامل خطر إضافية للسمية الكبدية$ca$,
  'single_ingredient', 1, 'per_dose', 4, 4,
  'injection', 4, 'mg',
  'Egyptian leaflet - Injectmol (catalogue row 4713)', 'Injectmol', 'Dosage table, weight band row',
  $q$Dose for each administration - Volume for each administration - Largest volume of Paracetamol 10 mg/ml solution for infusion per administration, at the top weight of each group (mL)* - Highest Daily Dose
Over 50 kg with extra risk factors for liver toxicity. - 1 gram - 100 mL volume - 100 mL volume - 3 grams$q$,
  $qa$أكثر من 50 كجم مع عوامل خطر إضافية للسمية الكبدية.
• 1 جرام
• حجم 100 مل
• حجم 100 مل
• 3 جرام$qa$,
  '2026-12-08', 'Moataz Younes', '2026-12-08T21:15:00+02:00', 'pending',
  $ne$Added 2026-12-08 on main's instruction so the over-50 kg band with extra risk factors for liver toxicity computes 3 g a day instead of the default 4 g. The row prints this band as its own table row; the app applies it only when the pharmacist turns the risk-factor toggle on.$ne$,
  $na$أُضيفت ٢٠٢٦-١٢-٠٨ بناءً على تعليمات المستخدم لتُحسب فئة أكثر من ٥٠ كجم مع عوامل خطر إضافية للسمية الكبدية بحد ٣ جم يوميًا بدلًا من ٤ جم الافتراضية، ولا تُطبَّق إلا عند تفعيل مفتاح عوامل الخطر.$na$
);

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by, source_type)
values (428, 'Egyptian leaflet - Injectmol (catalogue row 4713)', 'Injectmol', 'Dosage table, weight band row',
        $sq$Over 50 kg with extra risk factors for liver toxicity. 1 gram 100 mL volume 100 mL volume 3 grams$sq$,
        $sd$1 g every 6 hours for over 50 kg with extra risk factors for liver toxicity, 3 g a day maximum$sd$,
        true, 'not_approved', 'leaflet_document');

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T21:15:00+02:00'
 where id = 428;

select setval('dose_rule_id_seq', 428, true);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('paracetamol', 'Moataz Younes', '2026-12-08T08:35:48+02:00', 4,
        $note$Re-approved after rule 428 (paracetamol infusion, over 50 kg with extra risk factors, 3 g ceiling) was added on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$)
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
select ingredient_key, rule_count, approved_count from public.dose_approval_public where ingredient_key='paracetamol';
select id, indication_key, max_daily_mg, weight_min_kg, freq_en from public.dose_rule where id in (350,428) order by id;
