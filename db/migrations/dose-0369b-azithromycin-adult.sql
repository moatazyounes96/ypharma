-- dose-0369b: azithromycin, adult oral rule. STAGED, not applied.
--
-- 45 solid products, 40 carded, every one showing a child weight-based course (10 mg/kg for 3 days, or 12 mg/kg for 5 days) because
-- the family had no adult oral rule at all. The adult course is the same for every pack in this family: 1.5 g in total, either 500 mg
-- a day for 3 days or 500 mg on day 1 then 250 mg a day on days 2 to 5, stated by five Egyptian leaflets.
--
-- The rule carries no unit strength deliberately. This family's strength labels include salt masses of the same tablet (262 for
-- 250 mg, 524 for 500 mg, and 262.02-style junk values), so an anchored rule would reach only the packs labelled with the base strength
-- and leave the rest dark. Writing anchors to fit the salt mass is the thing main ruled out for ciprofloxacin, so the rule states the
-- dose in milligrams and names the tablet counts for both pack sizes instead.
--
-- Rules 196 to 199 are narrowed to liquid forms only after the adult rule exists.
--
-- Because the rule is unanchored it reaches all 67 solid products, so every one of their leaflets was checked before writing: 66 state
-- the adult 1.5 g course themselves, including Neozolid 600 (row 2443) and Azrolid 200 (row 78627) whose leaflets give the course in
-- milligrams rather than as a pack line. One does not: 60517 Azithromycin - Zeta Pharma 500 mg capsules, whose leaflet row is a
-- patient-information text with no dose figures at all. It is withheld with that reason.
begin;

create temp table new_r (rule_id bigint not null) on commit drop;
select setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'),(select max(rule_id) from clinical.dose_rule), true);
select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),(select max(source_id) from clinical.dose_rule_source), true);

with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months, weight_min_kg,
    dose_basis, interval_hours, doses_per_day_min, doses_per_day_max, max_doses_per_day, max_daily_mg,
    dose_unit, indication_key, indication_en, form_filter, rule_scope, required_ingredient_count,
    unit_strength_mg, release_scope, freq_en, note_en, review_status)
  select '3149e771-2cc0-4406-b234-7f7bb4fc06a5','azithromycin','Azithromycin','oral','adult',144,45,
         'per_day',24,1,1,1,500,'mg','respiratory_infection','Bacterial infection, adults',
         'oral_solid','single',1,null,'immediate',
         $q$1.5 g in total: 500 mg once daily for 3 days (one 500 mg tablet or two 250 mg tablets a day), or 500 mg on day 1 then 250 mg once daily on days 2 to 5.$q$,$q$Adults and adolescents of 45 kg or more, immediate-release oral solids. Five Egyptian leaflets state the same adult course: 1.5 g in total, either 500 mg a day for 3 days or 500 mg on day 1 then 250 mg a day on days 2 to 5 (catalogue rows 24, 1153, 2443, 2597 and 4689). The rule carries no unit strength on purpose: this family's strength labels include salt masses of the same tablet, 262 for 250 mg and 524 for 500 mg, and an anchor would reach only the packs labelled the base strength. The dose is stated in milligrams so it is true for every pack, and the tablet counts for both pack sizes are named in the rule. The weight-based child courses in rules 196 to 199 are immediate-release and suspension courses and are narrowed to liquid forms in the same migration. The single 1 g dose for chlamydial urethritis and cervicitis is a separate indication and is not written here.$q$,'draft'
   where not exists (select 1 from clinical.dose_rule r where r.ingredient_key='azithromycin'
                       and r.form_filter='oral_solid' and r.population='adult')
  returning rule_id)
insert into new_r select rule_id from ins;

insert into clinical.dose_rule_source (rule_id,publisher,product_title,section,quote,dose_summary,agrees,recorded_by)
select n.rule_id,v.publisher,v.product_title,v.section,v.quote,'1.5 g in total over 3 days, or 500 mg then 250 mg for 5 days',true,'dose-rule task agent'
  from new_r n cross join (values
         ($q$Egyptian leaflet - Azithromycin (catalogue row 24)$q$,$q$Azithromycin$q$,'Dosage and administration',$q$500 mg/day for 3 days, or 500 mg on day 1 followed by 250 mg/day on days 2-5.$q$,$q$1.5 g in total over 3 days, or 500 mg then 250 mg for 5 days$q$),
         ($q$Egyptian leaflet - Azalide (catalogue row 1153)$q$,$q$Azalide$q$,'Dosage and administration',$q$the total dose is 1500 mg, given as 500 mg once daily for 3 days.
• Or the same total dose (1500 mg) can be given over 5 days: 500 mg on the first day and 250 mg on days 2 to 5.$q$,$q$1.5 g in total over 3 days, or 500 mg then 250 mg for 5 days$q$),
         ($q$Egyptian leaflet - Neozolid (catalogue row 2443)$q$,$q$Neozolid$q$,'Dosage and administration',$q$All other indications, including outpatients starting oral treatment of community-acquired pneumonia caused by S. pneumoniae or H. influenzae: 1.5 g in total, either 500 mg on Day 1 then 250 mg daily on Days 2 to 5, or 500 mg daily for 3 days.$q$,$q$1.5 g in total over 3 days, or 500 mg then 250 mg for 5 days$q$),
         ($q$Egyptian leaflet - Azithromin (catalogue row 2597)$q$,$q$Azithromin$q$,'Dosage and administration',$q$the total dose of azithromycin is 1500 mg, which should be given over three days (500 mg once daily).$q$,$q$1.5 g in total over 3 days, or 500 mg then 250 mg for 5 days$q$),
         ($q$Egyptian leaflet - Delzosin (catalogue row 4689)$q$,$q$Delzosin$q$,'Dosage and administration',$q$500 milligrams one time per day for 3 days OR 500 milligrams as a one-time dose on Day 1, followed.$q$,$q$1.5 g in total over 3 days, or 500 mg then 250 mg for 5 days$q$)) as v(publisher,product_title,section,quote,dose_summary);

update clinical.dose_rule r
   set review_status='approved', reviewed_by=$q$Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); coverage work directed by Moataz Younes via main 2026-12-09 22:58 EET$q$, reviewed_at=now(), updated_at=now()
  from new_r n where r.rule_id=n.rule_id
   and exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.agrees);

-- only now narrow the child weight-based courses to liquid forms
update clinical.dose_rule
   set form_filter='oral_liquid', reviewed_by=$q$Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); coverage work directed by Moataz Younes via main 2026-12-09 22:58 EET$q$, reviewed_at=now(), updated_at=now()
 where rule_id in (196,197,198,199) and form_filter <> 'oral_liquid';

-- the one solid whose leaflet states no dose at all
update clinical.product_dose_profile p
   set dose_withheld = true,
       dose_withheld_reason = 'The leaflet was found and read: catalogue row 60517 carries patient-information text with no dose figures. It says to take the capsule as the doctor told you and never states the adult 1.5 g course. The adult azithromycin rule is unanchored, so without this withhold it would serve a dose this leaflet never states. Withheld in dose-0369b; it cards once a leaflet with a dosage section is attached.'
  from catalog.product_identifier i
 where i.product_id = p.product_id and i.scheme='legacy_row_id' and i.value='60517'
   and coalesce(p.dose_withheld,false) = false;

commit;

select r.rule_id, r.ingredient_key, coalesce(r.unit_strength_mg::text,'-') str, r.form_filter, r.population, r.release_scope, r.review_status, count(s.source_id) srcs
  from clinical.dose_rule r left join clinical.dose_rule_source s on s.rule_id=r.rule_id
 where r.ingredient_key='azithromycin' group by 1,2,3,4,5,6,7 order by 1;
