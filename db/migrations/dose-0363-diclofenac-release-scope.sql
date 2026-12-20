-- dose-0363: diclofenac release scope, the three extended-release rules its leaflets state, and the withdrawal of
-- the ratio-less amoxicillin/clavulanate rule 195.
--
-- Why: all five diclofenac rules were scoped 'any', so the prolonged-release products were shown an immediate-release
-- regimen three times a day, and the enteric-coated 25 and 50 mg products shared the same rules. This is the same defect
-- class as dose-0361 on levetiracetam. The immediate-release rules now serve immediate-release products only, and each
-- strength gets an extended-release rule only where its own Egyptian leaflet states a once-daily regimen.
--
-- Expected end state: the two 100 mg prolonged-release products (Fenaclomex 100, Voltaren SR 100) carry no card, because
-- neither leaflet states a once-daily regimen: Voltaren SR's row gives a divided 100 to 150 mg regimen and Fenaclomex's
-- gives "100 to 150 mg as 1 tablet" without saying once daily. Those cardless products are the chosen end state.
--
-- Rule 195 (amoxicillin/clavulanate, 30 mg/kg a day in two doses) is withdrawn to draft with its row and its US DailyMed
-- source kept. It carries no strength ratio, so it landed on every one of the 177 cards in that family, and its number
-- duplicates the Egyptian 7:1 regimen already in rule 193 at 25 to 45 mg/kg. The Egyptian text wins.
begin;

create temp table new_diclo (strength numeric primary key, rule_id bigint not null) on commit drop;

select setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'),
              (select max(rule_id) from clinical.dose_rule), true);
select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
              (select max(source_id) from clinical.dose_rule_source), true);

-- 1. the immediate-release diclofenac rules serve immediate-release products only.
-- 351 and 360 are already restricted by form_filter (injection, rectal); 'injection' and 'rectal' are not release types,
-- so their scope is set to 'immediate' to match the release type those profiles carry.
update clinical.dose_rule
   set release_scope = 'immediate', reviewed_by = 'Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); release-scope work directed by Moataz Younes via main 2026-12-09 22:45 EET', reviewed_at = now(), updated_at = now()
 where rule_id in (238,239,240,351,360)
   and coalesce(release_scope,'any') <> 'immediate';

-- 2. withdraw rule 195
update clinical.dose_rule
   set review_status = 'draft',
       note_en = coalesce(note_en,'') ||
         ' WITHDRAWN 2026-12-09: carries no strength ratio, so it landed on all 177 amoxicillin/clavulanate cards, and its'
         || ' number duplicates the Egyptian 7:1 regimen already in rule 193 at 25 to 45 mg/kg a day. The Egyptian text wins.',
       reviewed_by = 'Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); release-scope work directed by Moataz Younes via main 2026-12-09 22:45 EET', reviewed_at = now(), updated_at = now()
 where rule_id = 195 and review_status = 'approved';

-- 3. extended-release rules, one per strength whose own leaflet states the once-daily regimen

with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months,
    dose_basis, fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max,
    max_doses_per_day, max_daily_mg, dose_unit, indication_key, indication_en,
    form_filter, rule_scope, required_ingredient_count, unit_strength_mg, release_scope,
    freq_en, note_en, review_status)
  select '60d2b1e2-8256-4dbf-9fa2-616d7eb53168', 'diclofenac', 'Diclofenac', 'oral', 'adult', 204,
         'per_day', 50, 150, 24, 1, 1,
         1, 150, 'mg', 'pain', 'Pain or primary dysmenorrhea',
         'oral_solid', 'single_ingredient', 1, 50, 'prolonged',
         'One 50 mg extended-release capsule once daily; if needed the daily dose can be raised to 150 mg a day.', 'Extended-release only: swallow whole, do not divide or chew. The tablet counts are this rule''s own arithmetic from the stated daily dose, not leaflet wording. Written from the Egyptian leaflet for Adwiflam 50 ER (catalogue row 1894), which states the once-daily extended-release regimen for this strength. The 100 mg prolonged-release products have no once-daily statement in their own leaflets and stay without a rule.', 'draft'
   where not exists (select 1 from clinical.dose_rule r
                      where r.ingredient_key='diclofenac' and r.form_filter='oral_solid'
                        and r.release_scope='prolonged' and r.unit_strength_mg=50)
  returning rule_id, unit_strength_mg)
insert into new_diclo (strength, rule_id) select unit_strength_mg, rule_id from ins;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select n.rule_id, v.publisher, v.product_title, v.section, v.quote, v.dose_summary, true, 'dose-rule task agent'
  from new_diclo n cross join (values
         ('Egyptian leaflet - Adwiflam 50 ER 50 mg prolonged-release capsules (catalogue row 1894)','Adwiflam 50 ER','Dosage and administration','Adults: one Adwiflam 50 ER hard gelatin extended-release capsule daily.','extended-release once daily'),
         ('Egyptian leaflet - Adwiflam 50 ER 50 mg prolonged-release capsules (catalogue row 1894)','Adwiflam 50 ER','Dosage and administration','If needed, the daily dose can be raised to 150 mg.','extended-release once daily')) as v(publisher, product_title, section, quote, dose_summary)
 where n.strength = 50;

with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months,
    dose_basis, fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max,
    max_doses_per_day, max_daily_mg, dose_unit, indication_key, indication_en,
    form_filter, rule_scope, required_ingredient_count, unit_strength_mg, release_scope,
    freq_en, note_en, review_status)
  select '60d2b1e2-8256-4dbf-9fa2-616d7eb53168', 'diclofenac', 'Diclofenac', 'oral', 'adult', 204,
         'per_day', 75, 150, 24, 1, 2,
         2, 150, 'mg', 'pain', 'Pain or primary dysmenorrhea',
         'oral_solid', 'single_ingredient', 1, 75, 'prolonged',
         'One 75 mg prolonged-release tablet once daily; up to two tablets, 150 mg, may be given divided over the day.', 'Extended-release only: swallow whole, do not divide or chew. The tablet counts are this rule''s own arithmetic from the stated daily dose, not leaflet wording. Written from the Egyptian leaflet for Diclac 75 ID (catalogue row 2599), which states the once-daily extended-release regimen for this strength. The 100 mg prolonged-release products have no once-daily statement in their own leaflets and stay without a rule.', 'draft'
   where not exists (select 1 from clinical.dose_rule r
                      where r.ingredient_key='diclofenac' and r.form_filter='oral_solid'
                        and r.release_scope='prolonged' and r.unit_strength_mg=75)
  returning rule_id, unit_strength_mg)
insert into new_diclo (strength, rule_id) select unit_strength_mg, rule_id from ins;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select n.rule_id, v.publisher, v.product_title, v.section, v.quote, v.dose_summary, true, 'dose-rule task agent'
  from new_diclo n cross join (values
         ('Egyptian leaflet - Diclac 75 ID 75 mg prolonged-release tablets (catalogue row 2599)','Diclac 75 ID','Dosage and administration','Diclac 75 mg ID. Adults receive 1 prolonged-release
• tablet (equivalent to 75 mg diclofenac sodium).','extended-release once daily'),
         ('Egyptian leaflet - Diclac 75 ID 75 mg prolonged-release tablets (catalogue row 2599)','Diclac 75 ID','Dosage and administration','A total of 2 modified-release tablets (Equivalent to 150
• mg diclofenac sodium) may be administered divided over day.','extended-release once daily')) as v(publisher, product_title, section, quote, dose_summary)
 where n.strength = 75;

with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months,
    dose_basis, fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max,
    max_doses_per_day, max_daily_mg, dose_unit, indication_key, indication_en,
    form_filter, rule_scope, required_ingredient_count, unit_strength_mg, release_scope,
    freq_en, note_en, review_status)
  select '60d2b1e2-8256-4dbf-9fa2-616d7eb53168', 'diclofenac', 'Diclofenac', 'oral', 'adult', 204,
         'per_day', 150, 150, 24, 1, 1,
         1, 150, 'mg', 'pain', 'Pain or primary dysmenorrhea',
         'oral_solid', 'single_ingredient', 1, 150, 'prolonged',
         'One 150 mg prolonged-release tablet once daily, which is the maximum daily dose and must not be exceeded.', 'Extended-release only: swallow whole, do not divide or chew. The tablet counts are this rule''s own arithmetic from the stated daily dose, not leaflet wording. Written from the Egyptian leaflet for Diclac 150 ID (catalogue row 2601), which states the once-daily extended-release regimen for this strength. The 100 mg prolonged-release products have no once-daily statement in their own leaflets and stay without a rule.', 'draft'
   where not exists (select 1 from clinical.dose_rule r
                      where r.ingredient_key='diclofenac' and r.form_filter='oral_solid'
                        and r.release_scope='prolonged' and r.unit_strength_mg=150)
  returning rule_id, unit_strength_mg)
insert into new_diclo (strength, rule_id) select unit_strength_mg, rule_id from ins;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select n.rule_id, v.publisher, v.product_title, v.section, v.quote, v.dose_summary, true, 'dose-rule task agent'
  from new_diclo n cross join (values
         ('Egyptian leaflet - Diclac 150 ID 150 mg prolonged-release tablets (catalogue row 2601)','Diclac 150 ID','Dosage and administration','Adults receive 1 prolonged-release tablet (equivalent to 150mg diclofenac sodium).','extended-release once daily'),
         ('Egyptian leaflet - Diclac 150 ID 150 mg prolonged-release tablets (catalogue row 2601)','Diclac 150 ID','Dosage and administration','recommended dose is maximum daily dose & should not be exceeded.','extended-release once daily')) as v(publisher, product_title, section, quote, dose_summary)
 where n.strength = 150;

-- 4. approve them now that each has an agreeing source
update clinical.dose_rule r
   set review_status = 'approved', reviewed_by = 'Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); release-scope work directed by Moataz Younes via main 2026-12-09 22:45 EET', reviewed_at = now(), updated_at = now()
  from new_diclo n
 where r.rule_id = n.rule_id
   and exists (select 1 from clinical.dose_rule_source s where s.rule_id = r.rule_id and s.agrees);

set constraints all immediate;
commit;

select r.rule_id, r.unit_strength_mg, r.release_scope, r.review_status, count(s.source_id) srcs
  from clinical.dose_rule r left join clinical.dose_rule_source s on s.rule_id=r.rule_id
 where r.ingredient_key='diclofenac' group by 1,2,3,4 order by r.release_scope, r.unit_strength_mg;
