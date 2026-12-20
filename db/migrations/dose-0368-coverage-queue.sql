-- dose-0368: the coverage queue from the release-leak pass, as one migration.
--
-- Written while the rule lane was frozen for the schema agent's guard work, and applied only after main released it. Every scope
-- change below sets the column explicitly from the leaflet rather than leaving 'any' to mean "covers everything".
--
-- Leak counts by family, each measured before the change:
--   clarithromycin 3      (2646, 2847, 69427 prolonged-release 500 mg on a 15 mg/kg child course)
--   dapagliflozin with metformin 4   (57359, 58874, 60929, 61348 on "one tablet twice daily with meals")
--   empagliflozin with metformin 7   (58120, 59701, 60327, 61554, 79140, 83131, 83132, same twice-daily text)
--   sitagliptin with metformin 1     (58472, twice daily on a prolonged-release tablet)
--   azithromycin 1        (54550 prolonged-release granules on a 10 mg/kg three-day child course)
--   paracetamol 1         (82159 Panadol Joint ER 500 on the 500 mg four-hourly rule)
--   ketoprofen 2          (384 and 385, whose notes restrict release in words the column did not express)
--
-- Main's decisions of 2026-12-09 22:56: dapagliflozin with metformin takes the morning timing with the evening-meal variant named in
-- the note; Panadol Joint ER 82159 is left dark and logged as a defect, with no prolonged rule written to keep the card alive; the
-- clarithromycin adult rules carry the leaflet's duration line in the note rather than dropping it.
--
-- Not done here on purpose: the five rules whose notes restrict the dosage form rather than the release (193, 194, 383, 208, 257) and
-- 408, which says "capsules only" where form_filter has no capsule value. Flipping those to oral_liquid would take the card away from
-- 66 amoxicillin_clavulanate tablets that currently depend on a suspension weight-based rule, so they belong with the coverage work
-- where each family gets an adult rule of its own first.
begin;

-- 1. scopes, set explicitly from the leaflets
update clinical.dose_rule
   set release_scope = v.scope, reviewed_by = $q$Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); coverage queue directed by Moataz Younes via main 2026-12-09 22:56 EET$q$, reviewed_at=now(), updated_at=now()
  from (values
        (407,'immediate'), (364,'immediate'), (405,'immediate'), (406,'immediate'),
        (196,'immediate'), (197,'immediate'), (198,'immediate'), (199,'immediate'),
        (184,'immediate'), (430,'prolonged'), (431,'prolonged'),
        (384,'immediate'), (385,'prolonged')
       ) as v(rule_id, scope)
 where clinical.dose_rule.rule_id = v.rule_id
   and coalesce(clinical.dose_rule.release_scope,'any') <> v.scope;

create temp table new_r (rule_id bigint not null, tag text not null) on commit drop;

select setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'),
              (select max(rule_id) from clinical.dose_rule), true);
select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),
              (select max(source_id) from clinical.dose_rule_source), true);

-- 2. clarithromycin, adult immediate-release 250 mg
with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months,
    dose_basis, fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max,
    max_doses_per_day, max_daily_mg, dose_unit, indication_key, indication_en,
    form_filter, rule_scope, required_ingredient_count, unit_strength_mg, release_scope,
    freq_en, note_en, review_status)
  select (select ingredient_id from catalog.ingredient where name_key='clarithromycin'), 'clarithromycin','Clarithromycin','oral','adult',144,
         'per_dose',250,250,12,2,2,2,1000,'mg','respiratory_infection','Bacterial infection, adults',
         'oral_solid','single',1,250,'immediate',
         $q$250 mg every 12 hours; in serious infections the dose may be raised to 500 mg every 12 hours. Treatment lasts 5 to 14 days, except for community-acquired pneumonia and sinusitis, which need 6 to 14 days.$q$, $q$Adults and adolescents older than 12 years, immediate-release oral solids. The Egyptian Klacid 500 mg leaflet (catalogue row 1276), section 4.2, states 250 mg every 12 hours raised to 500 mg every 12 hours in serious infection. The duration line is the leaflet's own and is kept here because pneumonia and sinusitis carry the longer 6 to 14 days, which is the part a reader would otherwise get wrong. The child weight-based course in rule 206 is not the adult dose and is scoped to immediate-release forms; this rule is written from the leaflet and derives nothing from it.$q$, 'draft'
   where not exists (select 1 from clinical.dose_rule r where r.ingredient_key='clarithromycin'
                       and r.form_filter='oral_solid' and r.release_scope='immediate'
                       and r.unit_strength_mg=250 and r.population='adult')
  returning rule_id)
insert into new_r select rule_id,'clar250' from ins;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select n.rule_id, v.publisher, v.product_title, v.section, v.quote,
       case when v.quote like 'In serious%' then 'raised to 500 mg every 12 hours in serious infection'
            when v.quote like 'Treatment lasts%' then '5 to 14 days, 6 to 14 for pneumonia and sinusitis'
            else '250 mg every 12 hours in adults' end,
       true,'dose-rule task agent'
  from new_r n cross join (values
         ($q$Klacid 500 mg film-coated tablets (catalogue row 1276)$q$,$q$Klacid$q$,'Dosage and administration',$q$The recommended dose of clarithromycin in adults and adolescents older than 12 years is 1 tablet
• of 250 mg every 12 hours.$q$,$q$clar250a$q$),
         ($q$Klacid 500 mg film-coated tablets (catalogue row 1276)$q$,$q$Klacid$q$,'Dosage and administration',$q$In serious infections the dose may be raised up to 500 mg every 12 hours.$q$,$q$clar250b$q$),
         ($q$Klacid 500 mg film-coated tablets (catalogue row 1276)$q$,$q$Klacid$q$,'Dosage and administration',$q$Treatment lasts 5 – 14 days, except for community-acquired
• pneumonia and sinusitis, which need 6 – 14 days.$q$,$q$clardur$q$)) as v(publisher, product_title, section, quote, dose_summary)
 where n.tag='clar250';

-- 3. clarithromycin, adult immediate-release 500 mg
with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months,
    dose_basis, fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max,
    max_doses_per_day, max_daily_mg, dose_unit, indication_key, indication_en,
    form_filter, rule_scope, required_ingredient_count, unit_strength_mg, release_scope,
    freq_en, note_en, review_status)
  select (select ingredient_id from catalog.ingredient where name_key='clarithromycin'), 'clarithromycin','Clarithromycin','oral','adult',144,
         'per_dose',500,500,12,2,2,2,1000,'mg','respiratory_infection','Bacterial infection, adults',
         'oral_solid','single',1,500,'immediate',
         $q$500 mg every 12 hours for serious infection, for mycobacterial infection, and as part of Helicobacter pylori triple therapy. Treatment lasts 5 to 14 days, except for community-acquired pneumonia and sinusitis, which need 6 to 14 days.$q$, $q$Adults and adolescents older than 12 years, immediate-release oral solids. The Egyptian Klacid 500 mg leaflet (catalogue row 1276), section 4.2, states the 500 mg every 12 hours dose as the ceiling for serious infection and as the dose for mycobacterial infection, and the 5 to 14 day duration with 6 to 14 days for pneumonia and sinusitis.$q$, 'draft'
   where not exists (select 1 from clinical.dose_rule r where r.ingredient_key='clarithromycin'
                       and r.form_filter='oral_solid' and r.release_scope='immediate'
                       and r.unit_strength_mg=500 and r.population='adult')
  returning rule_id)
insert into new_r select rule_id,'clar500' from ins;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select n.rule_id, v.publisher, v.product_title, v.section, v.quote,
       case when v.quote like 'In adult patients%' then '500 mg twice a day for mycobacterial infection'
            when v.quote like 'Treatment lasts%' then '5 to 14 days, 6 to 14 for pneumonia and sinusitis'
            else '500 mg every 12 hours, the ceiling for serious infection' end,
       true,'dose-rule task agent'
  from new_r n cross join (values
         ($q$Klacid 500 mg film-coated tablets (catalogue row 1276)$q$,$q$Klacid$q$,'Dosage and administration',$q$In serious infections the dose may be raised up to 500 mg every 12 hours.$q$,$q$clar250b$q$),
         ($q$Klacid 500 mg film-coated tablets (catalogue row 1276)$q$,$q$Klacid$q$,'Dosage and administration',$q$In adult patients with mycobacterial infections, the recommended dose is 500 mg twice a day.$q$,$q$clarmyco$q$),
         ($q$Klacid 500 mg film-coated tablets (catalogue row 1276)$q$,$q$Klacid$q$,'Dosage and administration',$q$Treatment lasts 5 – 14 days, except for community-acquired
• pneumonia and sinusitis, which need 6 – 14 days.$q$,$q$clardur$q$)) as v(publisher, product_title, section, quote, dose_summary)
 where n.tag='clar500';

-- 4. dapagliflozin with metformin, prolonged release
with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months,
    dose_basis, fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max,
    max_doses_per_day, max_daily_mg, dose_unit, indication_key, indication_en,
    form_filter, rule_scope, required_ingredient_count, unit_strength_mg, release_scope,
    freq_en, note_en, review_status)
  select null,'dapagliflozin_metformin','Dapagliflozin with metformin hydrochloride','oral','adult',null,
         'per_day',5,10,24,1,1,1,10,'mg','type2_diabetes','Type 2 diabetes, prolonged-release',
         'oral_solid','combination',2,null,'prolonged',
         $q$One tablet once daily in the morning with food: dapagliflozin 5 mg with metformin extended-release 500 mg to start, raised to dapagliflozin 10 mg with metformin extended-release up to 2000 mg once daily. The dapagliflozin dose is 10 mg once daily for heart failure and chronic kidney disease.$q$, $q$Prolonged-release only; the twice-daily immediate-release rule 407 is scoped to immediate-release products. The brands differ on when the dose is taken and the difference is kept rather than smoothed over: Diagliflomet states once daily with the evening meal, while Forflozin Plus and the Xigduo XR text carried by Dapablix Met and Dexiglofozin plus state once daily in the morning with food. This rule gives the morning timing, which three of the four state, and names the evening variant here rather than dropping a brand's own statement. Main settled that reading on 2026-12-09.$q$, 'draft'
   where not exists (select 1 from clinical.dose_rule r where r.ingredient_key='dapagliflozin_metformin'
                       and r.form_filter='oral_solid' and r.release_scope='prolonged')
  returning rule_id)
insert into new_r select rule_id,'dapa' from ins;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select n.rule_id, v.publisher, v.product_title, v.section, v.quote,
       case when v.quote like 'Generally%' then 'once daily with the evening meal'
            when v.quote like 'Recommended administration%' then 'once daily in the morning with food'
            when v.quote like 'Take XIGDUO%' then 'once a day in the morning with food'
            when v.quote like 'Maximum%' then 'ceiling 10 mg dapagliflozin with 2000 mg metformin extended-release once daily'
            else 'start 5 mg dapagliflozin with 500 mg metformin extended-release once daily' end,
       true,'dose-rule task agent'
  from new_r n cross join (values
         ($q$Diagliflomet 1000 mg prolonged-release tablets (catalogue row 57359)$q$,$q$Diagliflomet$q$,'Dosage and administration',$q$Generally take Diagliflomet once daily with the evening meal.$q$,$q$dapa1$q$),
         ($q$Forflozin Plus 1000 mg prolonged-release tablets (catalogue row 58874)$q$,$q$Forflozin plus$q$,'Dosage and administration',$q$Recommended administration: take Forflozin Plus once daily in the morning with food.$q$,$q$dapa2$q$),
         ($q$Dexiglofozin plus 1000 mg prolonged-release tablets (catalogue row 61348)$q$,$q$Dexiglofozin plus$q$,'Dosage and administration',$q$Take XIGDUO XR by mouth once a day in the morning with food.$q$,$q$dapa5$q$),
         ($q$Forflozin Plus 1000 mg prolonged-release tablets (catalogue row 58874)$q$,$q$Forflozin plus$q$,'Dosage and administration',$q$the recommended starting dose of dapagliflozin in Forflozin Plus is 5 mg by mouth once daily, and of metformin HCl extended-release is 500 mg by mouth once daily.$q$,$q$dapa3$q$),
         ($q$Diagliflomet 1000 mg prolonged-release tablets (catalogue row 57359)$q$,$q$Diagliflomet$q$,'Dosage and administration',$q$Maximum Diagliflomet dose is dapagliflozin 10 mg and metformin extended-release 2000 mg as two 5 mg/1000 mg tablets once daily.$q$,$q$dapa4$q$)) as v(publisher, product_title, section, quote, dose_summary)
 where n.tag='dapa';

-- 5. empagliflozin with metformin, prolonged release
with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months,
    dose_basis, fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max,
    max_doses_per_day, max_daily_mg, dose_unit, indication_key, indication_en,
    form_filter, rule_scope, required_ingredient_count, unit_strength_mg, release_scope,
    freq_en, note_en, review_status)
  select null,'empagliflozin_metformin','Empagliflozin + Metformin','oral','adult',216,
         'per_day',10,25,24,1,1,1,25,'mg','type2_diabetes','Type 2 diabetes, prolonged-release',
         'oral_solid','combination',2,null,'prolonged',
         $q$One tablet once daily with a meal in the morning, swallowed whole and not split, crushed, dissolved or chewed: empagliflozin 10 mg a day with metformin extended-release, the empagliflozin raised to a maximum of 25 mg a day if 10 mg is tolerated and the metformin extended-release to a maximum of 2000 mg a day, increased gradually.$q$, $q$Prolonged-release only; the twice-daily immediate-release rule 364 is scoped to immediate-release products. Every prolonged-release leaflet that states a timing states once daily with a meal in the morning and swallow whole, and the numbers are the leaflet's: empagliflozin 10 mg a day rising to 25 mg, metformin extended-release up to 2000 mg raised gradually.$q$, 'draft'
   where not exists (select 1 from clinical.dose_rule r where r.ingredient_key='empagliflozin_metformin'
                       and r.form_filter='oral_solid' and r.release_scope='prolonged')
  returning rule_id)
insert into new_r select rule_id,'empa' from ins;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select n.rule_id, v.publisher, v.product_title, v.section, v.quote,
       case when v.quote like 'Take SYNJARDY%' then 'once daily with a meal in the morning, swallowed whole'
            when v.quote like 'The advised%' then 'total daily empagliflozin 10 mg'
            when v.quote like 'Take DOWNBETES%' then 'once a day with a meal in the morning'
            else 'once a day with a meal in the morning' end,
       true,'dose-rule task agent'
  from new_r n cross join (values
         ($q$Empacombomet 25 mg prolonged-release tablets (catalogue row 59701)$q$,$q$Empacombomet$q$,'Dosage and administration',$q$Take SYNJARDY XR by mouth once daily with a meal in the morning. Swallow each tablet whole. Do not split, crush, dissolve, or chew.$q$,$q$empa1$q$),
         ($q$Empacombomet 25 mg prolonged-release tablets (catalogue row 59701)$q$,$q$Empacombomet$q$,'Dosage and administration',$q$The advised total daily empagliflozin dose is 10 mg.$q$,$q$empa2$q$),
         ($q$Downbetes 25 mg prolonged-release tablets (catalogue row 61554)$q$,$q$Downbetes$q$,'Dosage and administration',$q$Take DOWNBETES by mouth once a day with a meal in the morning.$q$,$q$empa3$q$),
         ($q$Empagliform XR prolonged-release tablets (catalogue row 83131)$q$,$q$Empagliform Xr$q$,'Dosage and administration',$q$Take Empagliform XR by mouth once a day with a meal in the morning.$q$,$q$empa4$q$)) as v(publisher, product_title, section, quote, dose_summary)
 where n.tag='empa';

-- 6. sitagliptin with metformin, prolonged release, pack ratio 50/1000
with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months,
    dose_basis, fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max,
    max_doses_per_day, max_daily_mg, dose_unit, indication_key, indication_en,
    form_filter, rule_scope, required_ingredient_count, unit_strength_mg, strength_ratio, release_scope,
    freq_en, note_en, review_status)
  select null,'metformin_sitagliptin','Sitagliptin with metformin hydrochloride','oral','adult',null,
         'per_dose',1000,1000,24,1,1,1,2000,'mg','type2_diabetes','Type 2 diabetes, prolonged-release',
         'oral_solid','combination',2,null,'50/1000','prolonged',
         $q$One tablet once daily with a meal: sitagliptin 100 mg with metformin extended-release 1000 mg to start for patients not already taking metformin, raised gradually to a maximum of sitagliptin 100 mg with metformin extended-release 2000 mg once daily.$q$, $q$Prolonged-release only; the twice-daily immediate-release rules 405 and 406 are scoped to immediate-release products. The pack ratio 50/1000 is carried so only this pack shows the rule, the same way the immediate-release pair are bound, because a combination rule carries no unit strength. The starting dose and the gradual rise are the leaflet's, given to reduce the stomach and bowel effects of metformin.$q$, 'draft'
   where not exists (select 1 from clinical.dose_rule r where r.ingredient_key='metformin_sitagliptin'
                       and r.form_filter='oral_solid' and r.release_scope='prolonged')
  returning rule_id)
insert into new_r select rule_id,'sita' from ins;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select n.rule_id, v.publisher, v.product_title, v.section, v.quote,
       case when v.quote like 'Take GLIPTOSUGAR%' then 'once a day with a meal'
            when v.quote like 'The maximum%' then 'ceiling 100 mg sitagliptin with 2000 mg metformin extended-release'
            else 'start 100 mg sitagliptin with 1000 mg metformin extended-release once a day' end,
       true,'dose-rule task agent'
  from new_r n cross join (values
         ($q$Gliptosugar 1000 mg prolonged-release tablets (catalogue row 58472)$q$,$q$Gliptosugar$q$,'Dosage and administration',$q$Take GLIPTOSUGAR by mouth once a day with a meal.$q$,$q$sita1$q$),
         ($q$Gliptosugar 1000 mg prolonged-release tablets (catalogue row 58472)$q$,$q$Gliptosugar$q$,'Dosage and administration',$q$The maximum recommended daily dose is 100 mg of sitagliptin and 2000 mg of metformin hydrochloride (HCl) extended-release.$q$,$q$sita2$q$),
         ($q$Gliptosugar 1000 mg prolonged-release tablets (catalogue row 58472)$q$,$q$Gliptosugar$q$,'Dosage and administration',$q$For patients not currently taking metformin, the recommended starting dose is 100 mg sitagliptin and 1000 mg metformin HCl extended-release once a day. Raise the dose gradually to lower the stomach and bowel side effects of metformin.$q$,$q$sita3$q$)) as v(publisher, product_title, section, quote, dose_summary)
 where n.tag='sita';

-- 7. azithromycin, prolonged-release granules
with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months,
    dose_basis, fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max,
    max_doses_per_day, max_single_mg, max_daily_mg, dose_unit, indication_key, indication_en,
    form_filter, rule_scope, required_ingredient_count, unit_strength_mg, release_scope,
    freq_en, note_en, review_status)
  select '3149e771-2cc0-4406-b234-7f7bb4fc06a5','azithromycin','Azithromycin','oral','adult',216,
         'per_dose',2000,2000,24,1,1,1,2000,2000,'mg','respiratory_infection','Bacterial infection, prolonged-release granules',
         'oral_liquid','single',1,null,'prolonged',
         $q$A single 2.0 g dose of prolonged-release granules for oral suspension, taken once. If the patient vomits within 5 minutes of taking it, a second dose may be taken.$q$, $q$Prolonged-release granules only. The weight-based three-day courses in rules 196 to 199 come from immediate-release and suspension labels and are scoped to immediate-release forms; they were serving this product with a child's 10 mg/kg course. The single 2 g dose and the second dose after vomiting within 5 minutes are the leaflet's own.$q$, 'draft'
   where not exists (select 1 from clinical.dose_rule r where r.ingredient_key='azithromycin'
                       and r.form_filter='oral_liquid' and r.release_scope='prolonged')
  returning rule_id)
insert into new_r select rule_id,'azi' from ins;

insert into clinical.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select n.rule_id, v.publisher, v.product_title, v.section, v.quote,
       case when v.quote like 'If a patient%' then 'second dose if vomited within 5 minutes'
            else 'single 2.0 g dose' end,
       true,'dose-rule task agent'
  from new_r n cross join (values
         ($q$Azithrotreat 2 g prolonged-release granules for oral suspension (catalogue row 54550)$q$,$q$Azithrotreat$q$,'Dosage and administration',$q$The adult dose is a single 2.0 g dose of prolonged-release granules for oral suspension.$q$,$q$azi1$q$),
         ($q$Azithrotreat 2 g prolonged-release granules for oral suspension (catalogue row 54550)$q$,$q$Azithrotreat$q$,'Dosage and administration',$q$If a patient vomits within 5 minutes of taking it, a second dose of azithromycin prolonged-release granules should be taken.$q$,$q$azi2$q$)) as v(publisher, product_title, section, quote, dose_summary)
 where n.tag='azi';

-- 8. approve the six new rules now that each has agreeing sources
update clinical.dose_rule r
   set review_status='approved', reviewed_by=$q$Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); coverage queue directed by Moataz Younes via main 2026-12-09 22:56 EET$q$, reviewed_at=now(), updated_at=now()
  from new_r n
 where r.rule_id=n.rule_id
   and exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.agrees);

commit;

select r.rule_id, r.ingredient_key, r.unit_strength_mg, r.strength_ratio, r.form_filter, r.release_scope, r.review_status,
       count(s.source_id) srcs
  from clinical.dose_rule r left join clinical.dose_rule_source s on s.rule_id=r.rule_id
 where r.ingredient_key in ('clarithromycin','dapagliflozin_metformin','empagliflozin_metformin','metformin_sitagliptin','azithromycin','paracetamol','ketoprofen')
 group by 1,2,3,4,5,6,7 order by 2,3 nulls last,1;
