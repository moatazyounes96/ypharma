-- dose-0361: stop immediate-release and extended-release levetiracetam rules from serving each other's products,
-- withdraw the 750 mg once-daily rule that no 750 mg tablet can carry, and write the two extended-release rules that
-- the Egyptian extended-release leaflets actually state.
--
-- Why this exists: rules 15, 16 and 17 are immediate-release twice-daily regimens scoped 'any', so they were served to
-- every extended-release levetiracetam product at 250, 500 and 1000 mg (15 products, one of them told to halve a scored
-- tablet the leaflet says to swallow whole). Rule 395 is a once-daily extended-release number scoped 'any', so it was
-- served to every immediate-release 750 mg product (6 products). An immediate-release regimen must never appear on an
-- extended-release product, and the reverse is just as wrong.
--
-- Expected end state at 750 mg: eleven products carry no card. No leaflet states a 750-specific levetiracetam regimen:
-- the extended-release leaflets start at 1000 mg once daily, which no 750 mg tablet can make, and the immediate-release
-- 750 mg leaflets start at 500 mg twice daily, which a 750 mg tablet cannot make either. Those eleven cardless products
-- are the chosen end state, not a defect.
--
-- Nothing here touches product_dose_profile, the ingredient rows, strength_ratio or salt_mass_value.
begin;

create temp table new_lev_xr (strength numeric primary key, rule_id bigint not null) on commit drop;

select setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'),
              (select max(rule_id) from clinical.dose_rule), true);
select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
              (select max(source_id) from clinical.dose_rule_source), true);

-- 1. the three immediate-release rules serve immediate-release products only.
update clinical.dose_rule
   set release_scope = 'immediate',
       reviewed_by = 'Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); release-scope correction directed by Moataz Younes via main 2026-12-09 22:32 EET',
       reviewed_at = now(),
       updated_at = now()
 where rule_id in (15,16,17)
   and coalesce(release_scope,'any') <> 'immediate';

-- 2. withdraw the 750 mg once-daily rule. The row and its source stay for the record.
update clinical.dose_rule
   set review_status = 'draft',
       note_en = coalesce(note_en,'') ||
         ' WITHDRAWN 2026-12-09: this number cannot be made from a 750 mg tablet, so no strength can carry it.'
         || ' 1000 mg once daily is one and a third 750 mg tablets, and no Egyptian 750 mg leaflet states a 750-specific'
         || ' regimen: the extended-release leaflets start at 1000 mg once daily and the immediate-release 750 mg leaflets'
         || ' start at 500 mg twice daily. Withdrawn rather than rescoped, because rescoping would keep the wrong number on'
         || ' the extended-release 750 mg products instead of removing it. The eleven 750 mg products this leaves without a'
         || ' card are the chosen end state, not a defect.',
       reviewed_by = 'Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); release-scope correction directed by Moataz Younes via main 2026-12-09 22:32 EET',
       reviewed_at = now(),
       updated_at = now()
 where rule_id = 395
   and review_status = 'approved';

-- 3. the two extended-release rules, written as draft

with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months,
    dose_basis, fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max,
    max_doses_per_day, max_daily_mg, dose_unit, indication_key, indication_en,
    form_filter, rule_scope, required_ingredient_count, unit_strength_mg, release_scope,
    freq_en, note_en, review_status)
  select '5da4b587-8863-44bf-8afc-f69114a6c6f4', 'levetiracetam', 'Levetiracetam', 'oral', 'adult', 144,
         'per_dose', 1000, 3000, 24, 1, 1,
         1, 3000, 'mg', 'seizures_adult_extended_release', 'Partial-onset seizures, extended-release',
         'oral_solid', 'single', 1, 500, 'prolonged',
         '1000 mg once daily to start, which is two 500 mg extended-release tablets once a day; raise by 1000 mg a day every two weeks as needed, up to a maximum of 3000 mg a day, which is six 500 mg tablets. Swallow the tablets whole; do not chew, break or crush them.', 'Extended-release tablets only: swallow whole, do not chew, break or crush. The tablet counts are this rule''s own arithmetic from the stated daily dose, not leaflet wording. The regimen comes from the extended-release levetiracetam label named in the sources; Kepradil XR''s own leaflet row carries no dosing text, so this rule reaches it by strength and ingredient rather than by agreement with its leaflet. If an Egyptian leaflet states a different extended-release dose, that leaflet wins and this rule is rewritten.', 'draft'
   where not exists (select 1 from clinical.dose_rule r
                      where r.ingredient_key = 'levetiracetam' and r.form_filter = 'oral_solid'
                        and r.release_scope = 'prolonged' and r.unit_strength_mg = 500)
  returning rule_id, unit_strength_mg)
insert into new_lev_xr (strength, rule_id) select unit_strength_mg, rule_id from ins;


with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months,
    dose_basis, fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max,
    max_doses_per_day, max_daily_mg, dose_unit, indication_key, indication_en,
    form_filter, rule_scope, required_ingredient_count, unit_strength_mg, release_scope,
    freq_en, note_en, review_status)
  select '5da4b587-8863-44bf-8afc-f69114a6c6f4', 'levetiracetam', 'Levetiracetam', 'oral', 'adult', 144,
         'per_dose', 1000, 3000, 24, 1, 1,
         1, 3000, 'mg', 'seizures_adult_extended_release', 'Partial-onset seizures, extended-release',
         'oral_solid', 'single', 1, 1000, 'prolonged',
         '1000 mg once daily to start, which is one 1000 mg extended-release tablet once a day; raise by 1000 mg a day every two weeks as needed, up to a maximum of 3000 mg a day, which is three tablets. Swallow the tablets whole; do not chew, break or crush them.', 'Extended-release tablets only: swallow whole, do not chew, break or crush. The tablet count is this rule''s own arithmetic from the stated daily dose, not leaflet wording. The regimen comes from the levetiracetam extended-release 1000 mg label named in the sources, not from Kepradil''s own leaflet, which carries no dosing text; the rule reaches Kepradil XR 1000 by strength and ingredient. If Kepradil''s leaflet later states something different, the Egyptian text wins and this rule is rewritten rather than defended.', 'draft'
   where not exists (select 1 from clinical.dose_rule r
                      where r.ingredient_key = 'levetiracetam' and r.form_filter = 'oral_solid'
                        and r.release_scope = 'prolonged' and r.unit_strength_mg = 1000)
  returning rule_id, unit_strength_mg)
insert into new_lev_xr (strength, rule_id) select unit_strength_mg, rule_id from ins;

-- 4. sources, one strength at a time so no quote can be attributed to the other rule

insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select n.rule_id, v.publisher, v.product_title, v.section, v.quote, v.dose_summary, true, 'dose-rule task agent'
  from new_lev_xr n
  cross join (values
         ('Egyptian leaflet - Kepilepsy XR 500 mg film-coated tablets (catalogue row 57046)','Kepilepsy XR','Dosage and administration','Adults and adolescents aged 12 years and older who weigh 50 kg or more: start at 1000 mg once daily.','1000 mg once daily start'),
         ('Egyptian leaflet - Kepilepsy XR 500 mg film-coated tablets (catalogue row 57046)','Kepilepsy XR','Dosage and administration','The once-daily dose can be raised by 1000 mg every two weeks, up to a maximum of 3000 mg/day.','titration to 3000 mg/day'),
         ('Egyptian leaflet - Kepilepsy XR 500 mg film-coated tablets (catalogue row 57046)','Kepilepsy XR','Dosage and administration','Do not chew, break or crush the tablets.','swallow whole'),
         ('Egyptian leaflet - Liptitam Xr 500 mg film-coated tablets (catalogue row 81728)','Liptitam Xr','Dosage and administration','start with 1000 mg once daily, then raise the dose by 1000 mg every 2 weeks up to a maximum of 3000 mg once daily.','1000 mg once daily, titrated to 3000'),
         ('Egyptian leaflet - Liptitam Xr 500 mg film-coated tablets (catalogue row 81728)','Liptitam Xr','Dosage and administration','How to take it: once a day; swallow the tablet whole and do not chew, break or crush it.','once a day, swallow whole'),
         ('Egyptian leaflet - Kepradil XR 500 mg film-coated tablets (catalogue row 54765)','Kepradil XR','Recommended dosing','KEPRADIL XR is given one time each day.','once daily')) as v(publisher, product_title, section, quote, dose_summary)
 where n.strength = 500;


insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select n.rule_id, v.publisher, v.product_title, v.section, v.quote, v.dose_summary, true, 'dose-rule task agent'
  from new_lev_xr n
  cross join (values
         ('Egyptian leaflet - Kepilepsy XR 1000 mg film-coated tablets (catalogue row 57044)','Kepilepsy XR','Dosage and administration','Start at 1000 mg once daily.','1000 mg once daily start'),
         ('Egyptian leaflet - Kepilepsy XR 1000 mg film-coated tablets (catalogue row 57044)','Kepilepsy XR','Dosage and administration','The once-daily dose can be raised by 1000 mg every two weeks, up to a maximum of 3000 mg/day.','titration to 3000 mg/day'),
         ('Egyptian leaflet - Kepilepsy XR 1000 mg film-coated tablets (catalogue row 57044)','Kepilepsy XR','Dosage and administration','Do not split or cut the tablets.','swallow whole')) as v(publisher, product_title, section, quote, dose_summary)
 where n.strength = 1000;


-- 5. approve the new rules now that each has an agreeing source
update clinical.dose_rule r
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); built from the Egyptian extended-release leaflets named in the sources',
       reviewed_at = now(),
       updated_at = now()
  from new_lev_xr n
 where r.rule_id = n.rule_id
   and exists (select 1 from clinical.dose_rule_source s where s.rule_id = r.rule_id and s.agrees);

set constraints all immediate;
commit;

select r.rule_id, r.unit_strength_mg, r.release_scope, r.review_status, count(s.source_id) srcs,
       string_agg(distinct split_part(s.publisher,' (',1), ' | ') publishers
  from clinical.dose_rule r left join clinical.dose_rule_source s on s.rule_id = r.rule_id
 where r.ingredient_key='levetiracetam'
 group by 1,2,3,4 order by r.release_scope, r.unit_strength_mg;
