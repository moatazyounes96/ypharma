-- dose-0373: cefdinir, adult oral rule. Family six of the coverage queue.
--
-- 13 of the 14 solid products in this family were carded on rule 200, a child weight-based course (14 mg/kg per day from
-- 6 months). The family had no adult oral rule.
--
-- The adult regimen does not differ by strength: every solid pack in this family is 300 mg, and the leaflets give one adult
-- course, 300 mg twice daily or 600 mg once daily. The rule is anchored at 300 because that is the only solid strength and
-- the anchor is a real amoxicillin-free base mass, not a display total or a salt mass.
--
-- Rule 200 is narrowed to liquid forms only after the adult rule exists.
begin;

create temp table new_r (rule_id bigint not null) on commit drop;
select setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'),(select max(rule_id) from clinical.dose_rule), true);
select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),(select max(source_id) from clinical.dose_rule_source), true);

with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months, weight_min_kg,
    dose_basis, interval_hours, doses_per_day_min, doses_per_day_max, max_doses_per_day, fixed_mg_low,
    max_daily_mg, dose_unit, indication_key, indication_en, form_filter, rule_scope, required_ingredient_count,
    unit_strength_mg, release_scope, freq_en, note_en, review_status)
  select (select ingredient_id from catalog.ingredient where name_key='cefdinir'),'cefdinir','Cefdinir','oral','adult',216,null,
         'fixed',12,2,2,2,300,600,'mg','bacterial_infection','Bacterial infection, adults',
         'oral_solid','single',1,300,'immediate',
         $q$300 mg every 12 hours for 5 to 10 days.$q$,
         $q$Adults and adolescents, 300 mg capsules. Three Egyptian leaflets state the adult course as 300 mg twice daily or 600 mg once daily, continued for 5 to 10 days (catalogue rows 69875, 69934 and 69819), and several others state the total daily dose for every infection as 600 mg, given twice a day (rows 6626, 3823, 4212 and 4680). The rule is anchored at 300 because every solid pack in this family is 300 mg; the once-daily 600 mg alternative is in this note rather than in the line. Doses are reduced in severe renal impairment, as the leaflets state, and that adjustment is not written here. The child weight-based course in rule 200 is narrowed to liquid forms in the same migration.$q$,
         'draft'
   where not exists (select 1 from clinical.dose_rule r where r.ingredient_key='cefdinir' and r.population='adult' and r.route='oral')
  returning rule_id)
insert into new_r select rule_id from ins;

insert into clinical.dose_rule_source (rule_id,publisher,product_title,section,quote,dose_summary,agrees,recorded_by)
select n.rule_id,v.publisher,v.product_title,v.section,v.quote,'300 mg every 12 hours for 5 to 10 days',true,'dose-rule task agent'
  from new_r n cross join (values
         ($q$Egyptian leaflet - Cefdinir (catalogue row 69875)$q$,$q$Cefdinir$q$,'Dosage and administration',$q$The usual dose is 300 mg twice daily or 600 mg once daily.$q$),
         ($q$Egyptian leaflet - Cefdinir (catalogue row 69875)$q$,$q$Cefdinir$q$,'Dosage and administration',$q$Treatment should usually continue for 5 to 10 days, depending on the infection.$q$),
         ($q$Egyptian leaflet - Maxdinir (catalogue row 6626)$q$,$q$Maxdinir$q$,'Dosage and administration',$q$The total daily dose for all infections is 600 mg.$q$),
         ($q$Egyptian leaflet - Dinar (catalogue row 3823)$q$,$q$Dinar$q$,'Dosage and administration',$q$The total daily dose for every infection is 600 mg.$q$),
         ($q$Egyptian leaflet - Cefdinogram (catalogue row 4212)$q$,$q$Cefdinogram$q$,'Dosage and administration',$q$The total daily dose for every infection is 600 mg.$q$)) as v(publisher,product_title,section,quote);

update clinical.dose_rule r
   set review_status='approved', reviewed_by=$q$Moataz Younes (via main 2026-12-09 22:58 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA)$q$, reviewed_at=now(), updated_at=now()
  from new_r n where r.rule_id=n.rule_id
   and exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.agrees);

update clinical.dose_rule
   set form_filter='oral_liquid', reviewed_by=$q$Moataz Younes (via main 2026-12-09 22:58 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA)$q$, reviewed_at=now(), updated_at=now()
 where rule_id=200 and form_filter <> 'oral_liquid';

commit;

select r.rule_id, coalesce(r.unit_strength_mg::text,'-') str, r.form_filter, r.population, r.release_scope, r.review_status, count(s.source_id) srcs
  from clinical.dose_rule r left join clinical.dose_rule_source s on s.rule_id=r.rule_id
 where r.ingredient_key='cefdinir' group by 1,2,3,4,5,6 order by 1;
