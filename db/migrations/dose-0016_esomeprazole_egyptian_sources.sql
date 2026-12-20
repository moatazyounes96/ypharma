-- dose-0016: esomeprazole's two rules re-sourced to Egyptian leaflets, each with two different trade
-- names, numbers unchanged and his approval carried.
--
-- 241, 20 mg once daily for symptomatic GERD and maintenance of healed esophagitis: Nexium (catalogue
-- row 2208) and Esmopump (row 3061) both state 20 mg once daily.
-- 242, 40 mg once daily for healing erosive esophagitis and NSAID ulcer risk reduction: Esmorap (row
-- 3125) states 20 or 40 mg once daily for 4 to 8 weeks and the NSAID risk reduction, and Nexium (row
-- 2208) states 40 mg once daily for erosive esophagitis.

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select * from (values
 (241,'Egyptian leaflet - Nexium (catalogue row 2208)','Nexium','Dosage and administration','Symptomatic GERD without esophagitis: 20 mg once daily.','20 mg once daily',true,'not_approved'),
 (241,'Egyptian leaflet - Esmopump (catalogue row 3061)','Esmopump','Dosage and administration','Symptomatic treatment of gastroesophageal reflux disease (GERD): 20 mg once daily in patients without esophagitis.','20 mg once daily',true,'not_approved'),
 (242,'Egyptian leaflet - Esmorap (catalogue row 3125)','Esmorap','Dosage and administration','Healing of EE: 20 mg or 40 mg1 once daily, for 4 to 8 weeks2.','20 or 40 mg once daily for 4 to 8 weeks',true,'not_approved'),
 (242,'Egyptian leaflet - Nexium (catalogue row 2208)','Nexium','Dosage and administration','Erosive reflux esophagitis: 40 mg once daily for 4 weeks.','40 mg once daily for 4 weeks',true,'not_approved')
) v(rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
where not exists (select 1 from public.dose_rule_source s where s.rule_id = v.rule_id and s.publisher = v.publisher);

update public.dose_rule set source_publisher = 'Egyptian leaflet - Nexium (catalogue row 2208)', source_title = 'Nexium',
  source_section = 'Dosage and administration', source_quote = 'Symptomatic GERD without esophagitis: 20 mg once daily.' where id = 241;
update public.dose_rule set source_publisher = 'Egyptian leaflet - Esmorap (catalogue row 3125)', source_title = 'Esmorap',
  source_section = 'Dosage and administration', source_quote = 'Healing of EE: 20 mg or 40 mg1 once daily, for 4 to 8 weeks2.' where id = 242;

update public.dose_rule set review_status = 'approved' where id in (241,242);

-- Verification: dose_approval_public reads esomeprazole 2 and 2.
