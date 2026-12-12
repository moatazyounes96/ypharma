-- dose-0371: cephalexin, adult oral rule. Family four of the coverage queue.
--
-- 23 of the 25 solid products in this family were carded, every one on one of three child weight-based rules (202, 203, 228,
-- all oral_any, all from 12 months). The family had no adult oral rule.
--
-- The adult regimen does not differ by strength here: the leaflets give one adult range, 1 to 4 g a day in divided doses, with
-- 250 to 500 mg every 6 hours as the usual schedule. So the rule is unanchored, which is also what the strength labels require:
-- this family records the same tablets as 250/500/1000 and as salt masses 262.9, 525.9, 1051.8, 532 and 526, and an anchor
-- would reach only the packs labelled with the base strength. The regimen line states milligrams and counts no tablets.
--
-- Rules 202, 203 and 228 are narrowed to liquid forms only after the adult rule exists.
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
  select (select ingredient_id from catalog.ingredient where name_key='cephalexin'),'cephalexin','Cephalexin','oral','adult',144,null,
         'fixed',6,4,4,4,250,500,4000,'mg','bacterial_infection','Bacterial infection, adults',
         'oral_solid','single',1,null,'immediate',
         $q$250 to 500 mg every 6 hours, 1 to 4 g a day in divided doses.$q$,
         $q$Adults, oral solids. Five Egyptian leaflets state the adult range: 1 to 4 g a day split into several doses with 250 to 500 mg every 6 hours as the usual schedule (catalogue rows 135 Cephalexin and 1022 Cephalexin), 250 to 500 mg every 6 hours as the usual adult dose (row 69823 Ceflodix), 1 to 4 g a day in divided doses (row 3718 Ceporex), and 1 g twice daily for adults and children over 12 years (row 262 Keflex). The rule carries no unit strength on purpose: this family labels the same tablets both as 250, 500 and 1000 mg and as the monohydrate salt masses 262.9, 525.9, 1051.8, 532 and 526, and the adult regimen does not change with strength, so an anchor would reach only the base-labelled packs. Other schedules the leaflets give are in this note rather than in the line: 500 mg every 8 hours for most infections, 500 mg every 12 hours for skin, throat and mild urinary infections, 1 g twice daily, and up to 1 g three times daily for severe infections. The child weight-based rules 202, 203 and 228 are narrowed to liquid forms in the same migration.$q$,
         'draft'
   where not exists (select 1 from clinical.dose_rule r where r.ingredient_key='cephalexin' and r.population='adult' and r.route='oral')
  returning rule_id)
insert into new_r select rule_id from ins;

insert into clinical.dose_rule_source (rule_id,publisher,product_title,section,quote,dose_summary,agrees,recorded_by)
select n.rule_id,v.publisher,v.product_title,v.section,v.quote,'250 to 500 mg every 6 hours, 1 to 4 g a day',true,'dose-rule task agent'
  from new_r n cross join (values
         ($q$Egyptian leaflet - Cephalexin (catalogue row 135)$q$,$q$Cephalexin$q$,'Dosage and administration',$q$The adult dose is 1-4 g a day, split into several doses.$q$),
         ($q$Egyptian leaflet - Cephalexin (catalogue row 135)$q$,$q$Cephalexin$q$,'Dosage and administration',$q$Most infections will respond to 500 mg every 8 hours.$q$),
         ($q$Egyptian leaflet - Cephalexin (catalogue row 1022)$q$,$q$Cephalexin$q$,'Dosage and administration',$q$For skin and soft tissue infections, streptococcal pharyngitis and mild, uncomplicated urinary tract infections, the usual dose is 250 mg every 6 hours, or 500 mg every 12 hours.$q$),
         ($q$Egyptian leaflet - Ceflodix (catalogue row 69823)$q$,$q$Ceflodix$q$,'Dosage and administration',$q$The usual adult dose is 250 to 500 mg every 6 hours.$q$),
         ($q$Egyptian leaflet - Ceporex (catalogue row 3718)$q$,$q$Ceporex$q$,'Dosage and administration',$q$The adult dose ranges from 1 to 4 g a day, divided into several doses.$q$),
         ($q$Egyptian leaflet - Keflex (catalogue row 262)$q$,$q$Keflex$q$,'Dosage and administration',$q$Adults and children over 12 years: 1 gm two times a day.$q$)) as v(publisher,product_title,section,quote);

update clinical.dose_rule r
   set review_status='approved', reviewed_by=$q$Moataz Younes (via main 2026-12-09 22:58 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA)$q$, reviewed_at=now(), updated_at=now()
  from new_r n where r.rule_id=n.rule_id
   and exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.agrees);

update clinical.dose_rule
   set form_filter='oral_liquid', reviewed_by=$q$Moataz Younes (via main 2026-12-09 22:58 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA)$q$, reviewed_at=now(), updated_at=now()
 where rule_id in (202,203,228) and form_filter <> 'oral_liquid';

commit;

select r.rule_id, coalesce(r.unit_strength_mg::text,'-') str, r.form_filter, r.population, r.release_scope, r.review_status, count(s.source_id) srcs
  from clinical.dose_rule r left join clinical.dose_rule_source s on s.rule_id=r.rule_id
 where r.ingredient_key='cephalexin' group by 1,2,3,4,5,6 order by 1;
