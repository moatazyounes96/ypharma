-- dose-0377: ceftriaxone, adult injection rule. Family nine of the coverage queue, and the lidocaine question.
--
-- The family had no adult rule at all. Its only two rules were 204 (50 to 75 mg/kg a day) and 205 (100 mg/kg a day),
-- both child, and 87 products in the family card on those two. Every adult opening a ceftriaxone vial was being told to
-- calculate a weight-based paediatric course. No dose was over the adult ceiling at any body weight, because 50 to
-- 75 mg/kg lands inside the adult range and both rules cap at 4 g, so this was not a safety withhold: it was a wrong
-- instruction that happened to be safe by arithmetic rather than by design.
--
-- Route: the rule carries 'injection', not 'iv'. The two existing rules both say iv, which is wrong for the
-- intramuscular-only packs, including the 11 brands whose solvent is lidocaine. The column takes free text and 25 rules
-- already use 'injection'; the profile only knows route_class 'injection' and cannot tell IM from IV; and the card
-- reports both the rule's route and the product's own route_class, so a general value is the only one this data can
-- honour. Two rules, one iv and one im, would both match every injection pack, because matching is by form_filter and
-- route_class and neither distinguishes them.
--
-- Lidocaine does not change the ceftriaxone dose. Every leaflet that names it states the same milligrams and adds the
-- same two things: the resulting solution must never be given intravenously, and lidocaine's own contraindications
-- apply. Those go in the note, because they are what a pharmacist needs at the point of dispensing and they are not in
-- the milligram.
--
-- Unanchored: the adult dose does not change with the vial strength, and many of the carded products carry no strength.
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
  select (select ingredient_id from catalog.ingredient where name_key='ceftriaxone'),'ceftriaxone','Ceftriaxone','injection','adult',216,null,
         'fixed',24,1,2,2,1000,2000,4000,'mg','bacterial_infection','Bacterial infection, adults (intramuscular or intravenous)',
         'injection','single',1,null,'any',
         $q$1 to 2 g once daily; up to 4 g once daily in severe infection, given as two doses 12 hours apart when more than 2 g a day is needed.$q$,
         $q$Adults, ceftriaxone powder for injection, intramuscular or intravenous. The adult dose does not differ by route, by vial strength or by whether the solvent ampoule holds lidocaine or water for injection, so one rule serves every injection pack. Three Egyptian leaflets state the same range: the usual adult dose is 1 to 2 g once a day, raised to a maximum of 4 g once a day in severe infection or infection with moderately sensitive organisms, and twice-daily dosing may be considered when more than 2 g a day is given (catalogue rows 131 Cefotrix, 59180 Ceftriaxone-API and 58518 Kempoxone). The single-dose schedules the leaflets give are in this note rather than in the line: acute otitis media 1 to 2 g intramuscularly as one dose, uncomplicated gonorrhoea 250 to 500 mg intramuscularly as one dose, and surgical prophylaxis 1 to 2 g 30 to 90 minutes before operation. Doses above 2 g should go by the intravenous route, and no more than 1 g should be injected at one site. Renal impairment needs no reduction unless creatinine clearance is below 10 mL/min, where the daily dose should not exceed 2 g, and combined severe renal and hepatic impairment carries the same 2 g ceiling. Lidocaine: 11 of the brands in this family supply lidocaine 1% as the intramuscular solvent, and it changes what the solution may be used for, never the dose. The leaflets state that a lidocaine-reconstituted solution must never be given intravenously and that ceftriaxone with a lidocaine solvent is for intramuscular injection only, and that lidocaine's own contraindications must be excluded first: hypersensitivity to lidocaine or other amide anaesthetics, complete heart block, and hypovolaemia. Lidocaine in the intramuscular solvent also needs caution in myasthenia gravis, epilepsy, cardiac conduction disorders, congestive heart failure, bradycardia and respiratory depression, and intramuscular lidocaine can raise creatine phosphokinase. The family had no adult rule before this one: 87 products were carding on the child rules 204 and 205, which stay as the paediatric courses.$q$,
         'draft'
   where not exists (select 1 from clinical.dose_rule r where r.ingredient_key='ceftriaxone' and r.population='adult' and r.route='injection')
  returning rule_id)
insert into new_r select rule_id from ins;

insert into clinical.dose_rule_source (rule_id,publisher,product_title,section,quote,dose_summary,agrees,recorded_by)
select n.rule_id,v.publisher,v.product_title,v.section,v.quote,v.summary,true,'dose-rule task agent'
  from new_r n cross join (values
         ($q$Egyptian leaflet - Cefotrix (catalogue row 131)$q$,$q$Cefotrix$q$,'Dosage and administration',$q$The usual dose is 1-2 g of Ceftriaxone given once a day (every 24 hours).$q$,$q$1-2 g once daily for adults$q$),
         ($q$Egyptian leaflet - Cefotrix (catalogue row 131)$q$,$q$Cefotrix$q$,'Dosage and administration',$q$When the case is severe or the infection is caused by moderately sensitive micro-organisms, the dose may be raised to a maximum of 4 g once a day.$q$,$q$maximum 4 g once daily in severe infection$q$),
         ($q$Egyptian leaflet - Ceftriaxone –API (catalogue row 59180)$q$,$q$Ceftriaxone –API$q$,'Dosage and administration',$q$The recommended adult daily dose is 1 to 2 g, given once daily or in two equally divided doses, depending on the type and severity of the infection.$q$,$q$1-2 g once daily or in two equally divided doses$q$),
         ($q$Egyptian leaflet - Kempoxone (catalogue row 58518)$q$,$q$Kempoxone$q$,'Dosage and administration',$q$Twice-daily (12-hourly) dosing can be considered when more than 2 g a day is given.$q$,$q$twice-daily dosing when more than 2 g a day is given$q$),
         ($q$Egyptian leaflet - Cefotrix (catalogue row 131)$q$,$q$Cefotrix$q$,'Dosage and administration',$q$When the dose is greater than 2 g, intravenous administration should be used instead.$q$,$q$above 2 g use the intravenous route$q$),
         ($q$Egyptian leaflet - Cefotrix (catalogue row 131)$q$,$q$Cefotrix$q$,'Dosage and administration',$q$It is recommended that no more than 1 g be injected at the same site.$q$,$q$no more than 1 g injected at one site$q$),
         ($q$Egyptian leaflet - Kempoxone (catalogue row 58518)$q$,$q$Kempoxone$q$,'Dosage and administration',$q$Since the solvent is lidocaine, the resulting solution must never be given intravenously (see the contraindications section).$q$,$q$a lidocaine-reconstituted solution must never be given intravenously$q$),
         ($q$Egyptian leaflet - Kempoxone (catalogue row 58518)$q$,$q$Kempoxone$q$,'Dosage and administration',$q$Lidocaine use: if a lidocaine solution is the solvent, ceftriaxone solutions must be used for intramuscular injection only.$q$,$q$intramuscular injection only when the solvent is lidocaine$q$),
         ($q$Egyptian leaflet - Nercefaxon (catalogue row 6397)$q$,$q$Nercefaxon$q$,'Dosage and administration',$q$Lidocaine (NERCEFAXON 500 mg IM, 1000 mg IM): contraindications to lidocaine must be excluded before intramuscular injection when lidocaine solution is the solvent (see section 4.4): known hypersensitivity to lidocaine or other amide anaesthetics, complete heart block, hypovolaemia.$q$,$q$exclude lidocaine contraindications before intramuscular injection$q$),
         ($q$Egyptian leaflet - Kempoxone (catalogue row 3508)$q$,$q$Kempoxone$q$,'Dosage and administration',$q$Lidocaine: the lidocaine in the intramuscular solvent should be used with caution in myasthenia gravis, epilepsy, cardiac conduction disorders, congestive heart failure, bradycardia or respiratory depression.$q$,$q$lidocaine caution in myasthenia gravis, epilepsy, conduction disorders, heart failure, bradycardia and respiratory depression$q$)
        ) as v(publisher,product_title,section,quote,summary);

update clinical.dose_rule r
   set review_status='approved', reviewed_by=$q$Moataz Younes (via main 2026-12-09 23:35 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA)$q$, reviewed_at=now(), updated_at=now()
  from new_r n where r.rule_id=n.rule_id
   and exists (select 1 from clinical.dose_rule_source s where s.rule_id=r.rule_id and s.agrees);

commit;

select r.rule_id, coalesce(r.unit_strength_mg::text,'-') str, r.route, r.form_filter, r.population, r.release_scope, r.review_status,
       count(s.source_id) srcs
  from clinical.dose_rule r left join clinical.dose_rule_source s on s.rule_id=r.rule_id
 where r.ingredient_key='ceftriaxone' group by 1,2,3,4,5,6,7 order by 1;
