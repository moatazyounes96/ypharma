-- dose-0367: clarithromycin release split.
--
-- Leak count for this family: 3 products. Clarikan S.R. (2646), Klacid XL (2847) and Immaculate XL (69427) are prolonged-release 500 mg
-- tablets and were being served rule 206, a 15 mg/kg per day divided every 12 hours paediatric course from an immediate-release/suspension
-- label. Both Egyptian sustained-release leaflets state one 500 mg tablet a day with food, two in severe infection, swallow whole, halve
-- below a creatinine clearance of 30 mL/min.
--
-- Rule 206 is scoped to immediate-release forms. Its note restricts the rule to a paediatric weight-based course and never expressed a
-- release form, which is the class main identified from rule 298: the note carried the restriction, the column did not.
--
-- Immaculate XL carries no strength in its dose profile, so it stays dark rather than being given a 500 mg rule it cannot be shown to match.
begin;

update clinical.dose_rule
   set release_scope='immediate', reviewed_by='Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); coverage outside the top twenty directed by Moataz Younes via main 2026-12-09 22:50 EET', reviewed_at=now(), updated_at=now()
 where rule_id = 206
   and coalesce(release_scope,'any') <> 'immediate';

create temp table new_r (rule_id bigint not null) on commit drop;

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
  select (select ingredient_id from catalog.ingredient where name_key='clarithromycin'), 'clarithromycin', 'Clarithromycin', 'oral', 'adult', 216,
         'per_dose', 500, 500, 24, 1, 1,
         1, 1000, 'mg', 'respiratory_infection', 'Bacterial infection, prolonged-release',
         'oral_solid', 'single_ingredient', 1, 500, 'prolonged',
         $q$One 500 mg prolonged-release tablet once daily with food, swallowed whole and not crushed or chewed; in more severe infections two 500 mg prolonged-release tablets once daily. Halve the dose where creatinine clearance is below 30 mL/min.$q$, $q$Prolonged-release only. Both Egyptian sustained-release leaflets state one 500 mg tablet a day with food, up to two 500 mg tablets a day in more severe infection, a do-not-crush instruction, and a halved dose below a creatinine clearance of 30 mL/min. The immediate-release and suspension rule 206 was serving these products with a 15 mg/kg divided paediatric course, so it is scoped to immediate-release forms. Written from the Egyptian leaflets named in the sources.$q$, 'draft'
   where not exists (select 1 from clinical.dose_rule r
                      where r.ingredient_key='clarithromycin' and r.form_filter='oral_solid'
                        and r.release_scope='prolonged' and r.unit_strength_mg=500)
  returning rule_id)
insert into new_r select rule_id from ins;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select n.rule_id, v.publisher, v.product_title, 'Dosage and administration', v.quote, v.dose_summary, true, 'dose-rule task agent'
  from new_r n cross join (values
         ($q$Clarikan S.R. 500 mg sustained-release tablets (catalogue row 2646)$q$,$q$Clarikan S.R.$q$,$q$Clarikan S.R 500 mg Film Coated Tablets are usually given as one 500mg sustained-release tablet each day, taken with food.$q$,$q$one 500 mg sustained-release tablet a day with food$q$),
         ($q$Clarikan S.R. 500 mg sustained-release tablets (catalogue row 2646)$q$,$q$Clarikan S.R.$q$,$q$In more severe infections, the dose can be raised to two 500mg sustained-release tablets a day.$q$,$q$up to two 500 mg tablets a day in severe infection$q$),
         ($q$Klacid XL 500 mg modified-release tablets (catalogue row 2847)$q$,$q$Klacid XL$q$,$q$Klacid XL 500 mg Tablets are usually given as one 500mg modified-release tablet each day, taken with food.$q$,$q$one 500 mg modified-release tablet a day with food$q$),
         ($q$Klacid XL 500 mg modified-release tablets (catalogue row 2847)$q$,$q$Klacid XL$q$,$q$Klacid XL 500 mg Tablets must not be crushed or chewed.$q$,$q$swallow whole, do not crush or chew$q$),
         ($q$Immaculate XL 500 mg prolonged-release tablets (catalogue row 69427)$q$,$q$Immaculate XL$q$,$q$Prolonged-release 500 mg tablets are taken once daily.$q$,$q$once daily$q$)) as v(publisher, product_title, quote, dose_summary);

update clinical.dose_rule r
   set review_status='approved', reviewed_by='Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); coverage outside the top twenty directed by Moataz Younes via main 2026-12-09 22:50 EET', reviewed_at=now(), updated_at=now()
  from new_r n
 where r.rule_id=n.rule_id
   and exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.agrees);

commit;

select r.rule_id, r.ingredient_key, r.unit_strength_mg, r.release_scope, r.review_status, count(s.source_id) srcs
  from clinical.dose_rule r left join clinical.dose_rule_source s on s.rule_id=r.rule_id
 where r.ingredient_key='clarithromycin' group by 1,2,3,4,5 order by 1;
