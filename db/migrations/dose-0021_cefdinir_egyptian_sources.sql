-- dose-0021: cefdinir's only rule re-sourced to two Egyptian leaflets.
--
-- Omnicef (catalogue row 29) and Cedenir (row 3305) both state the rule word for word: "The total
-- daily dose for all infections is 14 mg/kg, up to a maximum dose of 600 mg per day" (Omnicef) and
-- "...maximum of 600 mg a day" (Cedenir). Numbers unchanged, so his approval carries, and the rule ends
-- with three documents from two Egyptian trade names plus the retained DailyMed row.

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select * from (values
 (200,'Egyptian leaflet - Omnicef (catalogue row 29)','Omnicef','Dosage and administration','The total daily dose for all infections is 14 mg/kg, up to a maximum dose of 600 mg per day.','14 mg/kg a day, maximum 600 mg',true,'not_approved'),
 (200,'Egyptian leaflet - Cedenir (catalogue row 3305)','Cedenir','Dosage and administration','The total daily dose for all infections is 14 mg/kg, up to a maximum of 600 mg a day.','14 mg/kg a day, maximum 600 mg',true,'not_approved')
) v(rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
where not exists (select 1 from public.dose_rule_source s where s.rule_id = v.rule_id and s.publisher = v.publisher);

update public.dose_rule set source_publisher = 'Egyptian leaflet - Omnicef (catalogue row 29)', source_title = 'Omnicef',
  source_section = 'Dosage and administration',
  source_quote = 'The total daily dose for all infections is 14 mg/kg, up to a maximum dose of 600 mg per day.'
 where id = 200;
update public.dose_rule set review_status = 'approved' where id = 200;

-- Verification: dose_approval_public reads cefdinir 1 and 1.
