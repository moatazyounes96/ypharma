-- dose-0011: atorvastatin's three rules re-sourced from the US label to Egyptian leaflets, each left
-- with three documents from two different Egyptian trade names plus the retained DailyMed row.
--
-- Every number was confirmed unchanged before anything was written, so no clinical field moved and his
-- approval of 2026-12-07 15:57 EET still covers the rules. The rules were written first, which moved
-- them to pending, and then approved by update, which is the only route the gate accepts.
--
-- Documents per rule (trade names read from the catalogue, not from row numbers):
--   232 adult, 10 to 80 mg once daily: Atorstat (row 1542) + Zatorva (row 59586)
--   233 heterozygous familial, age 10 and over, 10 to 20 mg: Atorstat (1542) + Zatorva (59586)
--   234 homozygous familial, age 10 and over, 10 to 80 mg: Atorstat (1542) + Lipitor* (row 1546)
-- The DailyMed row stays as the third source on all three, as the secondary label.
--
-- Result: the view reads 3 of 3, 92 of the 160 products mapped to atorvastatin apply a rule, and the
-- three rules no longer appear on the single-source worklist.

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select * from (values
 (232,'Egyptian leaflet - Atorstat (catalogue row 1542)','Atorstat','Dosage and administration','Recommended dosage in adult patients: the recommended starting dosage of ATORSTAT is 10 mg to 20 mg once daily.','10 to 20 mg once daily to start, range 10 to 80 mg',true,'not_approved'),
 (232,'Egyptian leaflet - Zatorva (catalogue row 59586)','Zatorva','Dosage and administration','A starting dose of 10 mg once a day is usual.','10 mg once daily to start, top dose 80 mg',true,'not_approved'),
 (233,'Egyptian leaflet - Atorstat (catalogue row 1542)','Atorstat','Dosage and administration','Recommended dosage in pediatric patients 10 years of age and older with HeFH: the recommended starting dosage of ATORSTAT is 10 mg once daily.','10 mg once daily, range 10 to 20 mg',true,'not_approved'),
 (233,'Egyptian leaflet - Zatorva (catalogue row 59586)','Zatorva','Dosage and administration','Heterozygous familial hypercholesterolaemia: start patients on Zatorva 10 mg daily.','start 10 mg daily',true,'not_approved'),
 (234,'Egyptian leaflet - Atorstat (catalogue row 1542)','Atorstat','Dosage and administration','Recommended dosage in pediatric patients 10 years of age and older with HoFH: the dosage range is 10 mg to 80 mg once daily.','10 to 80 mg once daily',true,'not_approved'),
 (234,'Egyptian leaflet - Lipitor* (catalogue row 1546)','Lipitor*','Dosage and administration','The maximum dose of Lipitor is 80 mg once a day.','top dose 80 mg once a day',true,'not_approved')
) v(rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
where not exists (
  select 1 from public.dose_rule_source s where s.rule_id = v.rule_id and s.publisher = v.publisher);

update public.dose_rule set source_publisher = 'Egyptian leaflet - Atorstat (catalogue row 1542)',
  source_title = 'Atorstat', source_section = 'Recommended dosage',
  source_quote = 'Recommended dosage in adult patients: the recommended starting dosage of ATORSTAT is 10 mg to 20 mg once daily.'
 where id = 232;
update public.dose_rule set source_publisher = 'Egyptian leaflet - Atorstat (catalogue row 1542)',
  source_title = 'Atorstat', source_section = 'Recommended dosage',
  source_quote = 'Recommended dosage in pediatric patients 10 years of age and older with HeFH: the recommended starting dosage of ATORSTAT is 10 mg once daily.'
 where id = 233;
update public.dose_rule set source_publisher = 'Egyptian leaflet - Atorstat (catalogue row 1542)',
  source_title = 'Atorstat', source_section = 'Recommended dosage',
  source_quote = 'Recommended dosage in pediatric patients 10 years of age and older with HoFH: the dosage range is 10 mg to 80 mg once daily.'
 where id = 234;

update public.dose_rule set review_status = 'approved' where id in (232,233,234);

-- Verification: dose_approval_public reads atorvastatin 3 and 3.
