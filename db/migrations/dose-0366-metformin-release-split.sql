-- dose-0366: metformin release split.
--
-- The release-leak check, applied outside the top twenty families. Sixteen prolonged-release metformin products were showing the
-- immediate-release regimen ("start 500 mg once or twice daily with meals, then raise gradually to 1 g three times a day"), and rule
-- 298's own note already claimed it was "immediate-release tablets only" while its release_scope was 'any', so the note and the
-- behaviour disagreed. Rules 298 and 299 are both divided-dose immediate-release regimens and are now scoped to immediate.
--
-- Every prolonged-release metformin leaflet checked states one dose a day with the evening meal, 500 mg steps every 10 to 15 days, a
-- 2000 mg once-daily ceiling, and a 1000 mg twice-daily fallback if the ceiling fails. One general prolonged-release rule carries that.
--
-- Five of the prolonged-release set are not metformin-only products at all: Glaptivia plus (58938) and Glaptivia plus XR (60245) are
-- sitagliptin with metformin, Deploflosin (60185) and Diaflozimet (56875) are dapagliflozin with metformin, Lingalabs plus (59187) is
-- empagliflozin, linagliptin and metformin. All five are keyed as metformin in the dose profile, and each passes the single-ingredient
-- guard only because a junk ingredient row ("salt", "propanediol", the brand name itself) or the other molecule's row happens to carry
-- role='active'. A metformin-only regimen on those cards omits a whole active ingredient, so they are withheld here and logged as
-- catalogue defects for the schema agent.
--
-- One leaflet mapping is wrong and is logged rather than worked around: catalogue row 79440 (Glucophage Xr) carries the immediate-release
-- Glucophage text ("taken 2 or 3 times a day", "3 g a day in 3 divided doses"), not the extended-release text its sibling row 5439 carries.
begin;

-- 1. the immediate-release rules serve immediate-release products only
update clinical.dose_rule
   set release_scope='immediate', reviewed_by='Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); coverage outside the top twenty directed by Moataz Younes via main 2026-12-09 22:50 EET', reviewed_at=now(), updated_at=now()
 where rule_id in (298,299)
   and coalesce(release_scope,'any') <> 'immediate';

-- 2. the prolonged-release rule
create temp table new_xr (rule_id bigint not null) on commit drop;

select setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'),
              (select max(rule_id) from clinical.dose_rule), true);
select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
              (select max(source_id) from clinical.dose_rule_source), true);

with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months,
    dose_basis, fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max,
    max_doses_per_day, max_daily_mg, dose_unit, indication_key, indication_en,
    form_filter, rule_scope, required_ingredient_count, unit_strength_mg, release_scope,
    freq_en, note_en, review_status)
  select '9c02d0ad-8503-4909-abcf-30b5384ab34a', 'metformin', 'Metformin', 'oral', 'adult', 216,
         'per_day', 500, 2000, 24, 1, 1,
         1, 2000, 'mg', 't2dm_adult', 'Type 2 diabetes, extended-release',
         'oral_solid', 'single_ingredient', 1, null, 'prolonged',
         $q$Start with 500 mg once daily with the evening meal and raise the dose in 500 mg steps every 10 to 15 days to a maximum of 2000 mg once daily with the evening meal; if 2000 mg once daily does not control blood glucose, 1000 mg twice daily with food.$q$, $q$Extended-release only. The leaflet states one dose a day with the evening meal, 500 mg steps every 10 to 15 days, a 2000 mg once-daily ceiling and a twice-daily fallback at 1000 mg if the once-daily ceiling fails, so the immediate-release rules 298 and 299 are scoped away from these products and this rule is scoped to prolonged-release products only. Written from the Egyptian leaflets named in the sources.$q$, 'draft'
   where not exists (select 1 from clinical.dose_rule r
                      where r.ingredient_key = 'metformin' and r.form_filter='oral_solid'
                        and r.release_scope='prolonged' and r.unit_strength_mg is null
                        and r.indication_key = 't2dm_adult')
  returning rule_id)
insert into new_xr select rule_id from ins;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select n.rule_id, v.publisher, v.product_title, 'Dosage and administration', v.quote, v.dose_summary, true, 'dose-rule task agent'
  from new_xr n cross join (values
         ($q$Glucophage XR 500 mg prolonged-release tablets (catalogue row 5439)$q$,$q$Glucophage XR$q$,$q$Start with one Glucophage XR 500 mg tablet once daily with the evening meal.$q$,$q$500 mg once daily with the evening meal$q$),
         ($q$Glucophage XR 500 mg prolonged-release tablets (catalogue row 5439)$q$,$q$Glucophage XR$q$,$q$Max dose of Glucophage XR 1000 mg is 2 tablets (2000 mg) once daily with the evening meal.$q$,$q$2000 mg once daily, the ceiling$q$),
         ($q$Kelvamet 500 mg modified-release tablets (catalogue row 60683)$q$,$q$Kelvamet$q$,$q$Make dosage increases in 500 mg increments every 10-15 days, up to a maximum of 2000 mg once daily with the evening meal.$q$,$q$500 mg steps every 10 to 15 days to 2000 mg once daily$q$),
         ($q$Metianormin 500 mg prolonged-release tablets (catalogue row 55850)$q$,$q$Metianormin$q$,$q$If 2000 mg once daily does not control blood glucose, consider Metianormin 1000 mg twice daily, with both doses given with food.$q$,$q$1000 mg twice daily with food if 2000 mg once daily fails$q$),
         ($q$Metformin-Eva XR 500 mg prolonged-release tablets (catalogue row 70437)$q$,$q$Metformin-Eva XR$q$,$q$The dose may be increased every 10 to 15 days, to a maximum of 2 g once daily.$q$,$q$increase every 10 to 15 days, ceiling 2 g once daily$q$)) as v(publisher, product_title, quote, dose_summary);

-- 3. approve it now that it has agreeing sources
update clinical.dose_rule r
   set review_status='approved', reviewed_by='Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); coverage outside the top twenty directed by Moataz Younes via main 2026-12-09 22:50 EET', reviewed_at=now(), updated_at=now()
  from new_xr n
 where r.rule_id = n.rule_id
   and exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.agrees);

-- 4. the four combination products keyed as metformin
update clinical.product_dose_profile p
   set dose_withheld = true,
       dose_withheld_reason = 'Combination product keyed as metformin in the dose profile: the card would show a metformin-only regimen and omit the other active ingredient. Ingredient rows are also incomplete (the second molecule is recorded with role unknown, or a junk row such as salt/propanediol carries role active). Withheld in dose-0366 pending the rule_key and ingredient repair.'
  from catalog.product_identifier i
 where i.product_id = p.product_id and i.scheme='legacy_row_id'
   and i.value in ('58938','60245','60185','59187','56875')
   and coalesce(p.dose_withheld,false) = false;

commit;

select r.rule_id, r.ingredient_key, r.release_scope, r.review_status, count(s.source_id) srcs
  from clinical.dose_rule r left join clinical.dose_rule_source s on s.rule_id=r.rule_id
 where r.ingredient_key='metformin' group by 1,2,3,4 order by 1;
