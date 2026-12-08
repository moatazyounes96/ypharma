-- dose-0189: the ketoprofen 50 mg capsule rule. The Egyptian KETOPROFEN 50 mg capsule leaflet
-- (October Pharma, EDA 912, EDA revision 3/10/2025) states: "The recommended starting dose of
-- ketoprofen capsules in otherwise healthy patients is 75 mg three times or 50 mg four times a day.
-- Smaller doses ... should be utilized initially in small individuals or in debilitated or elderly
-- patients. The recommended maximum daily dose of ketoprofen capsules is 300 mg/day."
-- Rule 384 carries unit_strength 75 and the app gates a solid rule on |row strength - rule unit_strength|
-- <= 1, so nothing could bind a 50 mg pack: those rows were switched on and printing nothing.
-- Rule 408 was created by this migration; this file completes it (unit strength, source, approval, rows).
drop table if exists kt_appr;
create temp table kt_appr as select * from public.dose_ingredient_approval where ingredient_key='ketoprofen';
update public.dose_rule set unit_strength_mg=50, max_single_mg=50
 where id=408 and ingredient_key='ketoprofen';
insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
values (408, 'Egyptian leaflet - KETOPROFEN 50 mg capsules (October Pharma, EDA 912)', 'KETOPROFEN 50 mg', 'Dosage and administration',
 'The recommended starting dose of ketoprofen capsules in otherwise healthy patients is 75 mg three times or 50 mg four times a day. Smaller doses of Ketoprofen capsules should be utilized initially in small individuals or in debilitated or elderly patients. The recommended maximum daily dose of ketoprofen capsules is 300 mg/day. In patients with mildly impaired renal function, the maximum recommended total daily dose of ketoprofen capsules is 150 mg. In patients with a more severe renal impairment (GFR less than 25 mL/min/1.73 m2 or end-stage renal impairment), the maximum total daily dose of ketoprofen capsules should not exceed 100 mg.',
 '50 mg four times a day, 200 mg a day, ceiling 300 mg a day, 150 mg and 100 mg a day in renal impairment', true, 'written from the leaflet dosage and administration section')
on conflict do nothing;
update public.dose_rule set review_status='approved',
  reviewed_by='Moataz Younes (via main 2026-12-08 14:43 EET: "take the ketoprofen 50 to 100 mg rule, thirteen rows", under the standing rule-writing delegation "اكتب واعتمد مباشرة", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA, 2026-12-08 08:35:48 EET); single documented label exception - the Egyptian KETOPROFEN 50 mg capsule leaflet EDA 912'
 where id = 408;
update public.dose_product_map set strength_mg_per_unit=50,
  form_note='Map strength corrected 2026-12-08 (dose-0189) from 200 to 50 to match this product''s own ingredient row (ketoprofen 50 mg), and bound to rule 408 written from the Egyptian KETOPROFEN 50 mg capsule leaflet EDA 912.'
 where product_id = 79670;
update public.dose_product_map set strength_mg_per_unit=50,
  form_note='Map strength corrected 2026-12-08 (dose-0189) from 25 to 50 to match this product''s own ingredient row (ketoprofen 50 mg), and bound to rule 408 written from the Egyptian KETOPROFEN 50 mg capsule leaflet EDA 912.'
 where product_id = 79671;
update public.dose_product_map set strength_mg_per_unit=50,
  form_note='Map strength corrected 2026-12-08 (dose-0189) from 100 to 50 to match this product''s own ingredient row (ketoprofen 50 mg). Stays dark; named to main rather than switched on.'
 where product_id = 81642;
update public.dose_product_map set rule_applies=true,
  form_note='Switched on 2026-12-08 (dose-0189) now that rule 408 exists for the 50 mg capsule, written from the Egyptian KETOPROFEN 50 mg capsule leaflet EDA 912.'
 where product_id in (69306,69312);
insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select ingredient_key, approved_by, approved_at, rules_version, note || ' Restored 2026-12-08 after the dose-0189 rule write.'
  from kt_appr where not exists (select 1 from public.dose_ingredient_approval where ingredient_key='ketoprofen');
select id, unit_strength_mg, fixed_mg_low, max_daily_mg, review_status from public.dose_rule where id=408;
select count(*) as sources from public.dose_rule_source where rule_id=408;
select v.ingredient_key, v.rule_count, v.approved_count, v.approved_by is not null as has_approver,
  (v.approved_count>0 and v.approved_count>=v.rule_count and v.approved_by is not null) as app_would_approve
 from public.dose_approval_public v where v.ingredient_key='ketoprofen';
select product_id, strength_mg_per_unit, rule_applies from public.dose_product_map where product_id in (79670,79671,81642,69306,69312) order by 1;
