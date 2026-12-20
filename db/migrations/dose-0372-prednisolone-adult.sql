-- dose-0372: prednisolone, adult oral rule. Family five of the coverage queue.
--
-- 19 of the 29 solid products in this family were carded on rule 209, a child weight-based course (1 to 2 mg/kg per day from
-- 24 months). The family had no adult oral rule.
--
-- The adult regimen does not differ by strength: it is a daily milligram range set by the condition. So the rule is unanchored,
-- which this family also requires: it records the same tablets as base strengths (4, 5, 10, 15, 20, 30, 44) and as ester
-- masses (7.86 for 5 mg, 31.44 for 20 mg, 1.572 for 1 mg). An anchor would reach only the base-labelled packs.
--
-- Rule 209 is narrowed to liquid forms only after the adult rule exists.
begin;

create temp table new_r (rule_id bigint not null) on commit drop;
select setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'),(select max(rule_id) from clinical.dose_rule), true);
select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),(select max(source_id) from clinical.dose_rule_source), true);

with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months, weight_min_kg,
    dose_basis, interval_hours, doses_per_day_min, doses_per_day_max, max_doses_per_day, fixed_mg_low, fixed_mg_high,
    max_daily_mg, dose_unit, indication_key, indication_en, form_filter, rule_scope, required_ingredient_count,
    unit_strength_mg, release_scope, freq_en, note_en, review_status)
  select (select ingredient_id from catalog.ingredient where name_key='prednisolone'),'prednisolone','Prednisolone','oral','adult',216,null,
         'fixed',24,1,1,1,5,60,60,'mg','inflammatory_condition','Inflammatory conditions, adults',
         'oral_solid','single',1,null,'immediate',
         $q$5 to 60 mg once daily in the morning, depending on the condition.$q$,
         $q$Adults, oral tablets. Three Egyptian leaflets state the same adult range: for most inflammatory conditions the usual adult dose is 5 to 60 mg daily as a single dose in the morning (catalogue rows 69029 Deltacortril, 69040 Hostacortin H and 69116 Unipricort), and a fourth gives a starting dose of 20 to 40 mg daily, raised to 60 to 80 mg daily if needed, with a maintenance dose of 5 to 20 mg (row 271 Prednisolone). The rule carries no unit strength on purpose: this family labels tablets both as base strengths (4, 5, 10, 15, 20, 30, 44 mg) and as ester masses (7.86 mg for 5 mg, 31.44 mg for 20 mg, 1.572 mg for 1 mg), and the adult dose does not change with strength. The starting-dose range and the divided-dose and alternate-day schedules are in this note rather than in the line; the line states the single morning dose the leaflets call usual. Long-term use above 40 mg a day is the exception the leaflets warn against, and withdrawal above a physiological dose must be tapered, as the leaflets state. The child weight-based rule 209 is narrowed to liquid forms in the same migration.$q$,
         'draft'
   where not exists (select 1 from clinical.dose_rule r where r.ingredient_key='prednisolone' and r.population='adult' and r.route='oral')
  returning rule_id)
insert into new_r select rule_id from ins;

insert into clinical.dose_rule_source (rule_id,publisher,product_title,section,quote,dose_summary,agrees,recorded_by)
select n.rule_id,v.publisher,v.product_title,v.section,v.quote,'5 to 60 mg once daily',true,'dose-rule task agent'
  from new_r n cross join (values
         ($q$Egyptian leaflet - Deltacortril (catalogue row 69029)$q$,$q$Deltacortril$q$,'Dosage and administration',$q$For most inflammatory conditions the usual adult dose is 5 mg to 60 mg daily, taken as a single dose in the morning.$q$),
         ($q$Egyptian leaflet - Hostacortin H (catalogue row 69040)$q$,$q$Hostacortin H$q$,'Dosage and administration',$q$For most inflammatory conditions the usual adult dose is 5 mg to 60 mg daily, taken as a single dose in the morning.$q$),
         ($q$Egyptian leaflet - Unipricort (catalogue row 69116)$q$,$q$Unipricort$q$,'Dosage and administration',$q$For most inflammatory conditions the usual adult dose is 5 mg to 60 mg daily, taken as a single dose in the morning.$q$),
         ($q$Egyptian leaflet - Prednisolone (catalogue row 271)$q$,$q$Prednisolone$q$,'Dosage and administration',$q$Adults: the starting dose can range from 20 to 40 mg daily, and 60 to 80 mg daily if needed, depending on the disease treated.$q$),
         ($q$Egyptian leaflet - Prednisolone (catalogue row 271)$q$,$q$Prednisolone$q$,'Dosage and administration',$q$It is usually given in 2 to 4 divided doses, or as a single daily dose after breakfast, or on alternate days.$q$)) as v(publisher,product_title,section,quote);

update clinical.dose_rule r
   set review_status='approved', reviewed_by=$q$Moataz Younes (via main 2026-12-09 22:58 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA)$q$, reviewed_at=now(), updated_at=now()
  from new_r n where r.rule_id=n.rule_id
   and exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.agrees);

update clinical.dose_rule
   set form_filter='oral_liquid', reviewed_by=$q$Moataz Younes (via main 2026-12-09 22:58 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA)$q$, reviewed_at=now(), updated_at=now()
 where rule_id=209 and form_filter <> 'oral_liquid';

commit;

select r.rule_id, coalesce(r.unit_strength_mg::text,'-') str, r.form_filter, r.population, r.release_scope, r.review_status, count(s.source_id) srcs
  from clinical.dose_rule r left join clinical.dose_rule_source s on s.rule_id=r.rule_id
 where r.ingredient_key='prednisolone' group by 1,2,3,4,5,6 order by 1;
