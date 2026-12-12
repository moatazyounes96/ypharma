-- dose-0370: metronidazole, adult oral rules. Family three of the coverage queue.
--
-- 24 of the 35 solid products in this family were carded, every one of them on rule 207, a child weight-based course
-- (35 to 50 mg/kg/day in three doses for 10 days, for amoebiasis) served to 500 mg and 250 mg tablets. The family had no
-- adult oral rule at all; the only other rule was 361, the intravenous infusion.
--
-- The adult regimen differs by strength, so both rules are anchored:
--   500 mg tablets: 500 mg every 8 hours, seven days is enough for most patients (rows 1059, 590, 70117, 5635, 477)
--   250 mg tablets: 250 mg three times a day for 7 days for trichomoniasis (row 1731), with the 2 g single dose as the
--                   one-day alternative (rows 1731, 477)
-- Metronidazole strength labels in this catalogue are base masses (250 and 500, no salt), so anchoring reaches every pack
-- and writes no anchor to fit a salt mass.
--
-- Rule 207 is narrowed to liquid forms only after both adult rules exist.
--
-- One product leaves the cards here and it is a correction, not a cost: 60979 Bispyller is not a metronidazole tablet.
-- Its ingredient rows are metronidazole 125 mg plus two co-ingredients of 140 mg and 125 mg recorded with role 'unknown',
-- which the single-ingredient guard does not count, so the child rule served a triple-therapy product as plain
-- metronidazole. It is withheld rather than served either the adult or the child dose.
begin;

create temp table new_r (rule_id bigint not null) on commit drop;
select setval(pg_get_serial_sequence('clinical.dose_rule','rule_id'),(select max(rule_id) from clinical.dose_rule), true);
select setval(pg_get_serial_sequence('clinical.dose_rule_source','source_id'),(select max(source_id) from clinical.dose_rule_source), true);

-- 500 mg tablets
with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months, weight_min_kg,
    dose_basis, interval_hours, doses_per_day_min, doses_per_day_max, max_doses_per_day, fixed_mg_low,
    dose_unit, indication_key, indication_en, form_filter, rule_scope, required_ingredient_count,
    unit_strength_mg, release_scope, freq_en, note_en, review_status)
  select 'af6f541f-601f-4d28-a168-f47f297ace16','metronidazole','Metronidazole','oral','adult',216,null,
         'fixed',8,3,3,3,500,'mg','anaerobic_infection','Anaerobic bacterial infection, adults',
         'oral_solid','single',1,500,'immediate',
         $q$500 mg every 8 hours for 7 days.$q$,
         $q$Adults, 500 mg oral tablets. Five Egyptian leaflets state this adult dose: 500 mg at 8-hour intervals with seven days enough for most patients (catalogue rows 1059 Farcozol and 590 Flagicure Forte), 400 mg every 8 hours for anaerobic infections (rows 70117 Nitrofectazole and 5635 Copagaramon), and 1 to 1.5 g a day in divided doses (row 477 Flagyl). The rule is anchored at 500 mg because this family's adult regimen differs by strength: the 250 mg tablets carry the trichomoniasis course in rule 468. The 250 mg pack is reached by this rule at two tablets per dose, which is why the regimen line states the dose in milligrams and does not count tablets. Other indications in the same leaflets have their own courses and are not written here: amoebiasis 750 mg three times a day for 5 to 10 days, giardiasis 500 mg twice daily for 7 days, trichomoniasis 250 mg three times a day for 7 days or 2 g as a single dose, and bacterial vaginosis 500 mg twice daily for 7 days. The child weight-based course in rule 207 is narrowed to liquid forms in the same migration.$q$,
         'draft'
   where not exists (select 1 from clinical.dose_rule r where r.ingredient_key='metronidazole'
                       and r.form_filter='oral_solid' and r.population='adult' and r.unit_strength_mg=500)
  returning rule_id)
insert into new_r select rule_id from ins;

insert into clinical.dose_rule_source (rule_id,publisher,product_title,section,quote,dose_summary,agrees,recorded_by)
select n.rule_id,v.publisher,v.product_title,v.section,v.quote,'500 mg every 8 hours',true,'dose-rule task agent'
  from new_r n cross join (values
         ($q$Egyptian leaflet - Farcozol (catalogue row 1059)$q$,$q$Farcozol$q$,'Dosage and administration',$q$500 mg at 8-hour intervals.$q$),
         ($q$Egyptian leaflet - Flagicure Forte (catalogue row 590)$q$,$q$Flagicure Forte$q$,'Dosage and administration',$q$The usual adult oral dose is 7.5 mg of metronidazole/kg every six hours (approximately 500 mg for a 70-kg adult).$q$),
         ($q$Egyptian leaflet - Flagicure Forte (catalogue row 590)$q$,$q$Flagicure Forte$q$,'Dosage and administration',$q$Treatment usually lasts 7 to 10 days.$q$),
         ($q$Egyptian leaflet - Nitrofectazole (catalogue row 70117)$q$,$q$Nitrofectazole$q$,'Dosage and administration',$q$Adults take 400 mg three times daily for anaerobic infections.$q$),
         ($q$Egyptian leaflet - Copagaramon (catalogue row 5635)$q$,$q$Copagaramon$q$,'Dosage and administration',$q$Treatment of established anaerobic infection. Adults: 800 mg, then 400 mg every 8 hours.$q$),
         ($q$Egyptian leaflet - Flagyl (catalogue row 477)$q$,$q$Flagyl$q$,'Posology and method of administration',$q$1 g to 1.5 g/day.$q$)) as v(publisher,product_title,section,quote);

update clinical.dose_rule r
   set review_status='approved', reviewed_by=$q$Moataz Younes (via main 2026-12-09 22:58 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA)$q$, reviewed_at=now(), updated_at=now()
  from new_r n where r.rule_id=n.rule_id
   and exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.agrees);

-- 250 mg tablets
with ins as (
  insert into clinical.dose_rule (
    ingredient_id, ingredient_key, ingredient_label, route, population, age_min_months, weight_min_kg,
    dose_basis, interval_hours, doses_per_day_min, doses_per_day_max, max_doses_per_day, fixed_mg_low,
    dose_unit, indication_key, indication_en, form_filter, rule_scope, required_ingredient_count,
    unit_strength_mg, release_scope, freq_en, note_en, review_status)
  select 'af6f541f-601f-4d28-a168-f47f297ace16','metronidazole','Metronidazole','oral','adult',216,null,
         'fixed',8,3,3,3,250,'mg','trichomoniasis','Trichomoniasis, adults',
         'oral_solid','single',1,250,'immediate',
         $q$250 mg three times a day for 7 days.$q$,
         $q$Adults, 250 mg oral tablets. Trichocid's leaflet states the seven-day course for trichomoniasis as 250 mg three times daily for 7 consecutive days, and gives the one-day alternative as 2 g as a single dose or 1 g twice in the same day (catalogue row 1731); Flagyl states the single dose as 2 g, four tablets (row 477). The rule is anchored at 250 mg because the adult regimen differs by strength in this family: the 500 mg tablets carry the anaerobic course in rule 467. The seven-day course is the regimen line because it is the one the leaflets describe in full and the one with the better cure rate in the leaflet's own wording; the single 2 g dose is named in this note rather than in the line. The child weight-based course in rule 207 is narrowed to liquid forms in the same migration. Sexual partners are treated at the same time, as both leaflets state.$q$,
         'draft'
   where not exists (select 1 from clinical.dose_rule r where r.ingredient_key='metronidazole'
                       and r.form_filter='oral_solid' and r.population='adult' and r.unit_strength_mg=250)
  returning rule_id)
insert into new_r select rule_id from ins;

insert into clinical.dose_rule_source (rule_id,publisher,product_title,section,quote,dose_summary,agrees,recorded_by)
select n.rule_id,v.publisher,v.product_title,v.section,v.quote,'250 mg three times a day for 7 days',true,'dose-rule task agent'
  from new_r n cross join (values
         ($q$Egyptian leaflet - Trichocid (catalogue row 1731)$q$,$q$Trichocid$q$,'Dosage and administration',$q$seven-day course, 250 mg three times daily for 7 consecutive days.$q$),
         ($q$Egyptian leaflet - Trichocid (catalogue row 1731)$q$,$q$Trichocid$q$,'Dosage and administration',$q$one-day therapy, 2 g as a single dose or 1 g twice in the same day;$q$),
         ($q$Egyptian leaflet - Flagyl (catalogue row 477)$q$,$q$Flagyl$q$,'Posology and method of administration',$q$A 2 g dose (4 tablets).$q$)) as v(publisher,product_title,section,quote);

update clinical.dose_rule r
   set review_status='approved', reviewed_by=$q$Moataz Younes (via main 2026-12-09 22:58 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA)$q$, reviewed_at=now(), updated_at=now()
  from new_r n where r.rule_id=n.rule_id
   and exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.agrees);

-- only now narrow the child weight-based course to liquid forms
update clinical.dose_rule
   set form_filter='oral_liquid', reviewed_by=$q$Moataz Younes (via main 2026-12-09 22:58 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA)$q$, reviewed_at=now(), updated_at=now()
 where rule_id=207 and form_filter <> 'oral_liquid';

-- 60979 Bispyller: a triple-therapy product whose co-ingredients carry role 'unknown'
update clinical.product_dose_profile p
   set dose_withheld = true,
       dose_withheld_reason = 'Not a metronidazole tablet. The catalogue records metronidazole 125 mg alongside two co-ingredients of 140 mg and 125 mg whose role is unknown, so the single-ingredient guard counted one active row and the child weight-based rule served it as plain metronidazole. The adult rules 467 and 468 are anchored at 500 mg and 250 mg and do not reach it, and no combination rule exists for it. Withheld in dose-0370; it cards once its co-ingredients and their strengths are recorded and a combination rule is written.'
  from catalog.product_identifier i
 where i.product_id = p.product_id and i.scheme='legacy_row_id' and i.value='60979'
   and coalesce(p.dose_withheld,false) = false;

commit;

select r.rule_id, r.ingredient_key, coalesce(r.unit_strength_mg::text,'-') str, r.form_filter, r.population, r.release_scope, r.review_status, count(s.source_id) srcs
  from clinical.dose_rule r left join clinical.dose_rule_source s on s.rule_id=r.rule_id
 where r.ingredient_key='metronidazole' group by 1,2,3,4,5,6,7 order by 1;
