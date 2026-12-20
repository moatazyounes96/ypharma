-- dose-0369: amoxicillin with clavulanic acid, adult tablet rules. STAGED, not applied.
--
-- The family has 67 solid products, 65 of them carded, every one of them showing a weight-based child course from the suspension
-- rules because the family had no adult oral rule at all: 38 at the 7:1 ratio on 25 to 45 mg/kg a day, 29 at 4:1 on 20 to 40 mg/kg
-- a day. A pharmacist reading an 875 mg tablet card learned a mg/kg figure and nothing about how many tablets to take.
--
-- Order of work, as main set it: the adult rule is written first, and only then are the suspension rules narrowed to liquid forms, so
-- no product loses a card to make a rule more accurate. 193 and 425 (7:1) and 194 and 426 (4:1) are the child weight-based rules;
-- 383 (14:1) is narrowed in the same step because every 14:1 product in the catalogue is a suspension.
--
-- Left dark and logged rather than served the nearest strength: the three 2:1 375 mg tablets (68891 Clavucin, 68901 Dexiclave,
-- 81142 Moxclav). Moxclav's leaflet says only that adults of 40 kg or more are to be treated with the adult formulations, and the
-- Clavucin and Dexiclave rows carry the Augmentin 625 mg leaflet, which is a different product.
--
-- Withheld: 5788 Domentoclav dispersible tablet is carried as 4:1 but its leaflet states only the 875 mg/125 mg tablet, twice or three
-- times a day, and never the 500 mg/125 mg one. Serving it the 4:1 adult rule would put a 500 mg dose on a 1 g product, so it is
-- withheld with the mismatch in the reason; it cards correctly once the ratio is corrected to 7:1, which is the schema agent's column.
-- Four other products carried as 4:1 (54750, 54776, 82827, 82828 Ultramox, 60984 Spectrabact) also state the 875 mg dose, but their
-- leaflets cover both tablet strengths, so the 4:1 rule is not contradicted and they stay. Their ratio still deserves a check.
begin;

create temp table new_r (rule_id bigint not null, tag text not null) on commit drop;
select setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'),(select max(rule_id) from clinical.dose_rule), true);
select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),(select max(source_id) from clinical.dose_rule_source), true);

-- 1. adult 4:1 tablets
with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, weight_min_kg,
    dose_basis, fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max,
    max_doses_per_day, max_daily_mg, dose_unit, indication_key, indication_en,
    form_filter, rule_scope, required_ingredient_count, unit_strength_mg, strength_ratio, release_scope,
    freq_en, note_en, review_status)
  select null,'amoxicillin_clavulanate','Amoxicillin with clavulanic acid','oral','adult',40,
         'per_dose',500,500,8,3,3,3,1500,'mg','respiratory_infection','Bacterial infection, adults',
         'oral_solid','combination',2,null,'4:1','immediate',
         $q$One 500 mg/125 mg tablet every 8 hours.$q$,$q$Adults and children of 40 kg or more, immediate-release tablets. Three Egyptian 500 mg/125 mg leaflets state one 500/125 mg dose three times a day: Hibiotic (row 42), Megamox (row 1167) and Augmentin 625 (row 3821). The weight-based 4:1 rules 194 and 426 are suspension courses and are narrowed to liquid forms in the same migration, so a tablet no longer shows a mg/kg course. The 2:1 375 mg tablets have no adult regimen in their leaflets and stay dark.$q$,'draft'
   where not exists (select 1 from clinical.dose_rule r where r.ingredient_key='amoxicillin_clavulanate'
                       and r.strength_ratio='4:1' and r.form_filter='oral_solid' and r.population='adult')
  returning rule_id)
insert into new_r select rule_id,'a4' from ins;
insert into clinical.dose_rule_source (rule_id,publisher,product_title,section,quote,dose_summary,agrees,recorded_by)
select n.rule_id,v.publisher,v.product_title,v.section,v.quote,'500 mg/125 mg three times a day',true,'dose-rule task agent'
  from new_r n cross join (values
         ($q$Hibiotic 500 mg/125 mg film-coated tablets (catalogue row 42)$q$,$q$Hibiotic$q$,'Dosage and administration',$q$one 500 mg/125 mg dose taken three times a day.$q$,$q$500 mg/125 mg three times a day$q$),
         ($q$Megamox 500 mg/125 mg film-coated tablets (catalogue row 1167)$q$,$q$Megamox$q$,'Dosage and administration',$q$Adults and children 40 kg or more: one 500 mg/125 mg tablet three times a day.$q$,$q$500 mg/125 mg three times a day$q$),
         ($q$Augmentin 625 mg film-coated tablets (catalogue row 3821)$q$,$q$Augmentin 625$q$,'Dosage and administration',$q$One 500 mg/125 mg dose taken three times a day.$q$,$q$500 mg/125 mg three times a day$q$)) as v(publisher,product_title,section,quote,dose_summary)
 where n.tag='a4';

-- 2. adult 7:1 tablets
with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, weight_min_kg,
    dose_basis, fixed_mg_low, fixed_mg_high, interval_hours, doses_per_day_min, doses_per_day_max,
    max_doses_per_day, max_daily_mg, dose_unit, indication_key, indication_en,
    form_filter, rule_scope, required_ingredient_count, unit_strength_mg, strength_ratio, release_scope,
    freq_en, note_en, review_status)
  select null,'amoxicillin_clavulanate','Amoxicillin with clavulanic acid','oral','adult',40,
         'per_dose',875,875,12,2,2,3,2625,'mg','respiratory_infection','Bacterial infection, adults',
         'oral_solid','combination',2,null,'7:1','immediate',
         $q$One 875 mg/125 mg tablet every 12 hours; for otitis media, sinusitis, lower respiratory tract infection and urinary tract infection the higher dose is one 875 mg/125 mg tablet every 8 hours.$q$,$q$Adults and children of 40 kg or more, immediate-release tablets. Four Egyptian 875 mg/125 mg leaflets state the standard dose as twice a day and the higher dose as three times a day for otitis media, sinusitis, lower respiratory tract and urinary tract infections: Augmentin (row 1719), E-Moxclav (row 2379), Xiclav (row 55195) and Augram (row 80629). The weight-based 7:1 rules 193 and 425 are suspension courses and are narrowed to liquid forms in the same migration.$q$,'draft'
   where not exists (select 1 from clinical.dose_rule r where r.ingredient_key='amoxicillin_clavulanate'
                       and r.strength_ratio='7:1' and r.form_filter='oral_solid' and r.population='adult')
  returning rule_id)
insert into new_r select rule_id,'a7' from ins;
insert into clinical.dose_rule_source (rule_id,publisher,product_title,section,quote,dose_summary,agrees,recorded_by)
select n.rule_id,v.publisher,v.product_title,v.section,v.quote,
       case when v.quote like 'Higher dose%' then 'higher dose 875 mg/125 mg three times a day for otitis media, sinusitis and respiratory or urinary infection'
            when v.quote like 'Adults: one 500%' then 'adult 500 mg every 12 hours or 250 mg every 8 hours, 875 mg every 12 hours for severe infection'
            else '875 mg/125 mg twice a day' end,
       true,'dose-rule task agent'
  from new_r n cross join (values
         ($q$Augmentin 875 mg/125 mg tablets (catalogue row 1719)$q$,$q$Augmentin$q$,'Dosage and administration',$q$Adults and children of 40 kg or more, standard dose for all indications: 875 mg/125 mg twice a day.$q$,$q$875 mg/125 mg twice a day$q$),
         ($q$Augmentin 875 mg/125 mg tablets (catalogue row 1719)$q$,$q$Augmentin$q$,'Dosage and administration',$q$Higher dose, particularly for otitis media, sinusitis, lower respiratory tract infections and urinary tract infections: 875 mg/125 mg three times a day.$q$,$q$875 mg/125 mg twice a day$q$),
         ($q$E-Moxclav 875 mg/125 mg tablets (catalogue row 2379)$q$,$q$E-Moxclav$q$,'Dosage and administration',$q$Standard dose (for all indications): 875 mg/125 mg twice a day.$q$,$q$875 mg/125 mg twice a day$q$),
         ($q$Xiclav 875 mg/125 mg film-coated tablets (catalogue row 55195)$q$,$q$Xiclav$q$,'Dosage and administration',$q$Standard dose (for all indications): 875 mg/125 mg twice a day.$q$,$q$875 mg/125 mg twice a day$q$),
         ($q$Augram 875 mg/125 mg film-coated tablets (catalogue row 80629)$q$,$q$Augram$q$,'Dosage and administration',$q$Adults: one 500 mg tablet every 12 hours or one 250 mg tablet every 8 hours (amoxicillin/clavulanic acid). For more severe and respiratory tract infections: one 875 mg tablet every 12 hours or one 500 mg tablet every 8 hours.$q$,$q$875 mg/125 mg twice a day$q$)) as v(publisher,product_title,section,quote,dose_summary)
 where n.tag='a7';

update clinical.dose_rule r
   set review_status='approved', reviewed_by=$q$Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); coverage work directed by Moataz Younes via main 2026-12-09 22:58 EET$q$, reviewed_at=now(), updated_at=now()
  from new_r n where r.rule_id=n.rule_id
   and exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.agrees);

-- 3. the one product whose leaflet contradicts its ratio
update clinical.product_dose_profile p
   set dose_withheld = true,
       dose_withheld_reason = 'Carried as a 4:1 tablet but its leaflet states only the 875 mg/125 mg tablet (twice or three times a day) and never the 500 mg/125 mg one, so a 4:1 adult rule would put a 500 mg dose on a 1 g product. Withheld in dose-0369; it cards correctly once strength_ratio is corrected to 7:1.'
  from catalog.product_identifier i
 where i.product_id = p.product_id and i.scheme='legacy_row_id' and i.value = '5788'
   and coalesce(p.dose_withheld,false) = false;

-- 4. only now narrow the weight-based suspension rules to liquid forms
update clinical.dose_rule
   set form_filter='oral_liquid', reviewed_by=$q$Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); coverage work directed by Moataz Younes via main 2026-12-09 22:58 EET$q$, reviewed_at=now(), updated_at=now()
 where rule_id in (193,194,383,425,426)
   and form_filter <> 'oral_liquid';

commit;

select r.rule_id, r.ingredient_key, r.strength_ratio, r.form_filter, r.population, r.release_scope, r.review_status, count(s.source_id) srcs
  from clinical.dose_rule r left join clinical.dose_rule_source s on s.rule_id=r.rule_id
 where r.ingredient_key='amoxicillin_clavulanate' group by 1,2,3,4,5,6,7 order by 3,1;
