-- dose-0374: co-trimoxazole, adult oral rule. Family seven of the coverage queue.
--
-- All 13 solid products in this family were carded on rule 208, a child weight-based course (8 mg/kg trimethoprim per day
-- from 2 months). The family had no adult oral rule.
--
-- The adult regimen does not differ by strength: the leaflets give the same adult dose for both presentations, 2 standard
-- tablets of 80/400 or 1 double-strength tablet of 160/800, which is the same 160 mg trimethoprim with 800 mg
-- sulfamethoxazole every 12 hours. So the rule is unanchored, which this family also requires: the strength is not recorded
-- on these products at all, so an anchored rule would reach none of them.
--
-- Rule 208 is narrowed to liquid forms only after the adult rule exists.
begin;

create temp table new_r (rule_id bigint not null) on commit drop;
select setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'),(select max(rule_id) from clinical.dose_rule), true);
select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),(select max(source_id) from clinical.dose_rule_source), true);

with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months, weight_min_kg,
    dose_basis, interval_hours, doses_per_day_min, doses_per_day_max, max_doses_per_day, fixed_mg_low,
    dose_unit, indication_key, indication_en, form_filter, rule_scope, required_ingredient_count,
    unit_strength_mg, release_scope, freq_en, note_en, review_status)
  select (select ingredient_id from catalog.ingredient where name_key='cotrimoxazole'),'cotrimoxazole','Co-trimoxazole','oral','adult',216,null,
         'fixed',12,2,2,2,960,'mg','bacterial_infection','Bacterial infection, adults',
         'oral_solid','single',1,null,'immediate',
         $q$160 mg trimethoprim with 800 mg sulfamethoxazole every 12 hours, 960 mg in total.$q$,
         $q$Adults and children over 12 years, oral tablets. Sutaprim's leaflet states the adult dose in both presentations at once: two standard tablets of 80 mg trimethoprim with 400 mg sulfamethoxazole every 12 hours, or one double-strength tablet of 160 mg with 800 mg every 12 hours (catalogue row 68521). Sutrim Forte and Septazole Forte state one Forte tablet every 12 hours (rows 396 and 1465), and Septazole, Co-Trimoxazole and Sutaprim state two standard tablets every 12 hours (rows 2107, 6058 and 68521). The rule carries no unit strength because none of these products has a strength recorded, and the adult dose is the same for both presentations, so the line states the two masses in milligrams and counts no tablets. Courses differ by indication and are in this note rather than in the line: three days for uncomplicated urinary infection, seven days for most other infections, and the higher Pneumocystis dose is not written here. The child weight-based course in rule 208 is narrowed to liquid forms in the same migration.$q$,
         'draft'
   where not exists (select 1 from clinical.dose_rule r where r.ingredient_key='cotrimoxazole' and r.population='adult' and r.route='oral')
  returning rule_id)
insert into new_r select rule_id from ins;

insert into clinical.dose_rule_source (rule_id,publisher,product_title,section,quote,dose_summary,agrees,recorded_by)
select n.rule_id,v.publisher,v.product_title,v.section,v.quote,'160 mg trimethoprim with 800 mg sulfamethoxazole every 12 hours',true,'dose-rule task agent'
  from new_r n cross join (values
         ($q$Egyptian leaflet - Sutaprim (catalogue row 68521)$q$,$q$Sutaprim$q$,'Dosage and administration',$q$Adults and children over 12 years: 2 standard tablets (80 mg trimethoprim and 400 mg sulfamethoxazole) every 12 hours, or 1 double-strength tablet (160 mg and 800 mg) every 12 hours.$q$),
         ($q$Egyptian leaflet - Sutrim Forte (catalogue row 396)$q$,$q$Sutrim Forte$q$,'Dosage and administration',$q$Adults over 18 years old: 1 Forte tablet every 12 hours.$q$),
         ($q$Egyptian leaflet - Septazole (catalogue row 2107)$q$,$q$Septazole$q$,'Dosage and administration',$q$2 tablets every 12 hours.$q$),
         ($q$Egyptian leaflet - Co-Trimoxazole Tablets (catalogue row 6058)$q$,$q$Co-Trimoxazole Tablets$q$,'Dosage and administration',$q$Adults (over 18 years): 2 tablets every 12 hours.$q$)) as v(publisher,product_title,section,quote);

update clinical.dose_rule r
   set review_status='approved', reviewed_by=$q$Moataz Younes (via main 2026-12-09 22:58 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA)$q$, reviewed_at=now(), updated_at=now()
  from new_r n where r.rule_id=n.rule_id
   and exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.agrees);

update clinical.dose_rule
   set form_filter='oral_liquid', reviewed_by=$q$Moataz Younes (via main 2026-12-09 22:58 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA)$q$, reviewed_at=now(), updated_at=now()
 where rule_id=208 and form_filter <> 'oral_liquid';

commit;

select r.rule_id, coalesce(r.unit_strength_mg::text,'-') str, r.form_filter, r.population, r.release_scope, r.review_status, count(s.source_id) srcs
  from clinical.dose_rule r left join clinical.dose_rule_source s on s.rule_id=r.rule_id
 where r.ingredient_key='cotrimoxazole' group by 1,2,3,4,5,6 order by 1;
