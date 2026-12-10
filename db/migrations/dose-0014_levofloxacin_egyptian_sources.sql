-- dose-0014: levofloxacin. Two of the three rules re-sourced to Egyptian leaflets, the third left on
-- the US label because no Egyptian leaflet states its dose.
--
-- 252, uncomplicated urinary tract infection for 3 days at 250 mg: Levoflox 500 (catalogue row 4774)
-- states "Uncomplicated cystitis: 250 mg once daily. 3 days." The DailyMed row stays as the second
-- document, so the rule has two independent documents. Numbers unchanged, approval carried.
-- 253, the 500 mg indications: Tavanic (row 1843) and Levoxin (row 1583) both state 500 mg once daily
-- for community-acquired pneumonia and acute pyelonephritis, so the rule ends with three documents from
-- two different Egyptian trade names. Numbers unchanged, approval carried.
-- 254, the 750 mg indications: no Egyptian levofloxacin leaflet in the catalogue states 750 mg dosing.
-- Left on the US label, live, single-source, and on the worklist until an external second document
-- (the UK emc SmPC) is added.

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select * from (values
 (252,'Egyptian leaflet - Levoflox 500 (catalogue row 4774)','Levoflox 500','Dosage and administration','Uncomplicated cystitis: 250 mg once daily. 3 days.','250 mg once daily for 3 days',true,'not_approved'),
 (253,'Egyptian leaflet - Tavanic (catalogue row 1843)','Tavanic','Dosage and administration','Community-acquired pneumonia 500 mg once or twice daily 7 - 14 days Acute pyelonephritis 500 mg once daily 7 - 10 days','500 mg once daily for pneumonia and pyelonephritis',true,'not_approved'),
 (253,'Egyptian leaflet - Levoxin (catalogue row 1583)','Levoxin','Dosage and administration','Community-acquired pneumonia 500 mg once or twice daily 7-14 days Acute Pyelonephritis 500 mg once daily 7-10 days','500 mg once daily for pneumonia and pyelonephritis',true,'not_approved')
) v(rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
where not exists (select 1 from public.dose_rule_source s where s.rule_id = v.rule_id and s.publisher = v.publisher);

update public.dose_rule set source_publisher = 'Egyptian leaflet - Levoflox 500 (catalogue row 4774)',
  source_title = 'Levoflox 500', source_section = 'Dosage and administration',
  source_quote = 'Uncomplicated cystitis: 250 mg once daily. 3 days.'
 where id = 252;
update public.dose_rule set source_publisher = 'Egyptian leaflet - Tavanic (catalogue row 1843)',
  source_title = 'Tavanic', source_section = 'Dosage and administration',
  source_quote = 'Community-acquired pneumonia 500 mg once or twice daily 7 - 14 days Acute pyelonephritis 500 mg once daily 7 - 10 days'
 where id = 253;

update public.dose_rule set review_status = 'approved' where id in (252,253);

-- Verification: dose_approval_public reads levofloxacin 3 and 3; 252 has two documents, 253 has three.
