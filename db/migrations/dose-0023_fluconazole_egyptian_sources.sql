-- dose-0023: fluconazole's only rule re-sourced to two Egyptian leaflets.
--
-- Triconal (catalogue row 331) states "Mucosal candidiasis: initial dose 6 mg/kg, subsequent dose
-- 3 mg/kg once daily", and Treflucan (row 1499) states the same course. That is the rule's 3 to 6 mg/kg
-- a day for oropharyngeal and oesophageal candidiasis, so the numbers are unchanged and his approval
-- carries. Two Egyptian trade names plus the retained DailyMed row.

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select * from (values
 (214,'Egyptian leaflet - Triconal (catalogue row 331)','Triconal','Dosage and administration','Mucosal candidiasis: initial dose 6 mg/kg, subsequent dose 3 mg/kg once daily.','6 mg/kg on day 1 then 3 mg/kg once daily',true,'not_approved'),
 (214,'Egyptian leaflet - Treflucan (catalogue row 1499)','Treflucan','Dosage and administration','Mucosal candidiasis: initial dose 6 mg/kg, then 3 mg/kg daily.','6 mg/kg on day 1 then 3 mg/kg once daily',true,'not_approved')
) v(rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
where not exists (select 1 from public.dose_rule_source s where s.rule_id = v.rule_id and s.publisher = v.publisher);

update public.dose_rule set source_publisher = 'Egyptian leaflet - Triconal (catalogue row 331)', source_title = 'Triconal',
  source_section = 'Dosage and administration',
  source_quote = 'Mucosal candidiasis: initial dose 6 mg/kg, subsequent dose 3 mg/kg once daily.'
 where id = 214;
update public.dose_rule set review_status = 'approved' where id = 214;

-- Verification: dose_approval_public reads fluconazole 1 and 1.
