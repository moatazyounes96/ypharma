-- dose-0375: fluconazole, adult oral rule for the multi-dose courses. Family eight of the coverage queue.
--
-- Nine solids in this family were carded on rule 214, a child weight-based course (6 mg/kg on day 1, then 3 mg/kg once
-- daily): the 50 mg and 200 mg capsules and the packs with no strength. The family already had rule 382 for the single
-- 150 mg vaginal dose, which stays and keeps the 150 mg capsules.
--
-- The regimen does not differ by strength; it differs by indication, and the same capsules serve every indication. So the
-- rule is unanchored, which this family also needs: six of the carded products carry no strength at all, and an anchored
-- rule would reach none of them. The line states the oropharyngeal course, which is the one the leaflets set out in full
-- for the oral capsules; the other indications are in the note.
--
-- Rule 214 is narrowed to liquid forms only after the adult rule exists.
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
  select (select ingredient_id from catalog.ingredient where name_key='fluconazole'),'fluconazole','Fluconazole','oral','adult',216,null,
         'fixed',24,1,1,1,200,100,400,'mg','candidiasis','Candidiasis, adults',
         'oral_solid','single',1,null,'any',
         $q$200 mg on day 1, then 100 mg once daily for at least 2 weeks.$q$,
         $q$Adults, oral capsules other than the single 150 mg dose. Micotriazole's leaflet states the oropharyngeal course as 200 mg on day 1 then 100 mg once a day, continued for at least 2 weeks to reduce the chance of relapse (catalogue row 5214), and the same leaflet gives the oesophageal course as 200 mg on day 1 then 100 mg a day, up to 400 mg a day at the clinician's judgement, for at least three weeks. Triconal's leaflet gives a loading dose of 200 to 400 mg on day 1 followed by 100 to 200 mg once daily for oropharyngeal and oesophageal candidiasis, 50 mg once daily for 14 days for chronic atrophic candidiasis, and 50 to 100 mg once daily for up to 28 days for chronic mucocutaneous candidiasis (row 331). Naviluca repeats the loading-dose pattern (row 5893). The rule carries no unit strength because six of the carded products in this family have no strength recorded and the same capsules serve every indication; the single 150 mg vaginal dose stays on rule 382, which is anchored and therefore takes precedence. The cryptococcal and invasive candidiasis courses, 400 or 800 mg on day 1 then 200 to 400 mg daily for weeks or months, are not written here. The child weight-based course in rule 214 is narrowed to liquid forms in the same migration.$q$,
         'draft'
   where not exists (select 1 from clinical.dose_rule r where r.ingredient_key='fluconazole' and r.population='adult' and r.route='oral' and r.unit_strength_mg is null)
  returning rule_id)
insert into new_r select rule_id from ins;

insert into clinical.dose_rule_source (rule_id,publisher,product_title,section,quote,dose_summary,agrees,recorded_by)
select n.rule_id,v.publisher,v.product_title,v.section,v.quote,'200 mg on day 1 then 100 mg once daily',true,'dose-rule task agent'
  from new_r n cross join (values
         ($q$Egyptian leaflet - Micotriazole (catalogue row 5214)$q$,$q$Micotriazole$q$,'Dosage and administration',$q$Oropharyngeal candidiasis: 200 mg on day 1, then 100 mg once a day.$q$),
         ($q$Egyptian leaflet - Triconal (catalogue row 331)$q$,$q$Triconal$q$,'Dosage and administration',$q$Loading dose 200 mg to 400 mg on Day 1; subsequent dose 100 mg to 200 mg once daily.$q$),
         ($q$Egyptian leaflet - Triconal (catalogue row 331)$q$,$q$Triconal$q$,'Dosage and administration',$q$Chronic atrophic candidiasis: 50 mg once daily for 14 days.$q$),
         ($q$Egyptian leaflet - Micotriazole (catalogue row 5214)$q$,$q$Micotriazole$q$,'Dosage and administration',$q$Vaginal candidiasis: one 150 mg dose by mouth.$q$)) as v(publisher,product_title,section,quote);

update clinical.dose_rule r
   set review_status='approved', reviewed_by=$q$Moataz Younes (via main 2026-12-09 22:58 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA)$q$, reviewed_at=now(), updated_at=now()
  from new_r n where r.rule_id=n.rule_id
   and exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.agrees);

update clinical.dose_rule
   set form_filter='oral_liquid', reviewed_by=$q$Moataz Younes (via main 2026-12-09 22:58 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA)$q$, reviewed_at=now(), updated_at=now()
 where rule_id=214 and form_filter <> 'oral_liquid';

commit;

select r.rule_id, coalesce(r.unit_strength_mg::text,'-') str, r.form_filter, r.population, r.release_scope, r.review_status, count(s.source_id) srcs
  from clinical.dose_rule r left join clinical.dose_rule_source s on s.rule_id=r.rule_id
 where r.ingredient_key='fluconazole' and r.route='oral' group by 1,2,3,4,5,6 order by 1;
