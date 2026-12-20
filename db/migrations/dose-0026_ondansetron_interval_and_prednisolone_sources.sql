-- dose-0026: ondansetron's interval corrected to the Egyptian schedule and taken dark; prednisolone
-- re-sourced and kept.
--
-- 217, chemotherapy-induced vomiting in children, 0.15 mg/kg intravenously for 3 doses. The per-dose
-- amount matches the Egyptian leaflets exactly (Zofran row 1054 and Danofran row 70 both say 0.15 mg/kg
-- as a single intravenous dose before chemotherapy), but the schedule does not: the Egyptian weight
-- table gives "up to 3 doses of 0.15 mg/kg intravenously every 4 hours", and the rule printed every
-- 8 hours, a modelling choice that the US quote never stated. The Egyptian schedule wins, so the
-- interval becomes 4 hours and the rule goes dark for his approval. Its approval row is removed with it.
--
-- 209, uncontrolled asthma in children, 1 to 2 mg/kg a day. Predsol Forte (row 2373) states
-- "2 mg/kg/day, maximum 40 mg/day, for 3 days" and gives the general range as 0.1-2 mg/kg/day, which
-- covers the rule's range, so the rule takes the Egyptian leaflet with the DailyMed row as the second
-- document. Numbers unchanged, approval carried.

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select * from (values
 (217,'Egyptian leaflet - Zofran (catalogue row 1054)','Zofran','Dosage and administration','Dosing by body weight: Danofran (AR) / Zofran (EN) should be given immediately before chemotherapy as a single intravenous dose of 0.15 mg/kg.','0.15 mg/kg intravenously, up to 3 doses every 4 hours',true,'not_approved'),
 (217,'Egyptian leaflet - Danofran (catalogue row 70)','Danofran','Dosage and administration','Ondansetron should be given immediately before chemotherapy as a single intravenous dose of 0.15 mg/kg.','0.15 mg/kg intravenously',true,'not_approved'),
 (209,'Egyptian leaflet - Predsol Forte (catalogue row 2373)','Predsol Forte','Dosage and administration','2 mg/kg/day, maximum 40 mg/day, for 3 days.','2 mg/kg a day, maximum 40 mg',true,'not_approved')
) v(rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
where not exists (select 1 from public.dose_rule_source s where s.rule_id = v.rule_id and s.publisher = v.publisher);

update public.dose_rule set interval_hours = 4, review_status = 'pending',
  source_publisher = 'Egyptian leaflet - Zofran (catalogue row 1054)', source_title = 'Zofran',
  source_section = 'Dosage and administration',
  source_quote = 'Dosing by body weight: Danofran (AR) / Zofran (EN) should be given immediately before chemotherapy as a single intravenous dose of 0.15 mg/kg.'
 where id = 217;
delete from public.dose_ingredient_approval where ingredient_key = 'ondansetron';

update public.dose_rule set source_publisher = 'Egyptian leaflet - Predsol Forte (catalogue row 2373)', source_title = 'Predsol Forte',
  source_section = 'Dosage and administration',
  source_quote = '2 mg/kg/day, maximum 40 mg/day, for 3 days.'
 where id = 209;
update public.dose_rule set review_status = 'approved' where id = 209;

-- Verification: ondansetron reads 1 rule and 0 approved, prednisolone 1 and 1.
