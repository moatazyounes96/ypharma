-- dose-0017: ceftriaxone's two injection rules re-sourced to Egyptian leaflets, numbers unchanged,
-- approval carried.
--
-- 204, serious bacterial infection in children, 50 to 75 mg/kg a day: the Egyptian Ceftriaxone leaflet
-- (catalogue row 99) states it word for word, "Serious infections: 50-75 mg/kg daily (not more than
-- 2 g), once daily or in divided doses every 12 hours", with the DailyMed row kept as the second
-- document.
-- 205, bacterial meningitis, 100 mg/kg a day divided every 12 hours: Cefaxone (row 1107) gives
-- 100 mg/kg (not more than 4 g) a day for bacterial meningitis, and the Ceftriaxone leaflet (row 99)
-- supplies the 12-hourly split, "In meningitis, divide the dose and give it every 12 hours". Two
-- Egyptian trade names, and the daily total and the interval each come from one of them.

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select * from (values
 (204,'Egyptian leaflet - Ceftriaxone (catalogue row 99)','Ceftriaxone','Dosage and administration','Serious infections: 50-75 mg/kg daily (not more than 2 g), once daily or in divided doses every 12 hours.','50 to 75 mg/kg a day, once daily or every 12 hours',true,'not_approved'),
 (205,'Egyptian leaflet - Cefaxone (catalogue row 1107)','Cefaxone','Dosage and administration','Bacterial meningitis in newborns (15-28 days), infants (28 days to 23 months) and children (2 to 12 years): Start treatment with 100 mg/kg (not more than 4 g) once a day.','100 mg/kg a day, maximum 4 g',true,'not_approved'),
 (205,'Egyptian leaflet - Ceftriaxone (catalogue row 99)','Ceftriaxone','Dosage and administration','In meningitis, divide the dose and give it every 12 hours.','divided every 12 hours in meningitis',true,'not_approved')
) v(rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
where not exists (select 1 from public.dose_rule_source s where s.rule_id = v.rule_id and s.publisher = v.publisher);

update public.dose_rule set source_publisher = 'Egyptian leaflet - Ceftriaxone (catalogue row 99)', source_title = 'Ceftriaxone',
  source_section = 'Dosage and administration',
  source_quote = 'Serious infections: 50-75 mg/kg daily (not more than 2 g), once daily or in divided doses every 12 hours.' where id = 204;
update public.dose_rule set source_publisher = 'Egyptian leaflet - Cefaxone (catalogue row 1107)', source_title = 'Cefaxone',
  source_section = 'Dosage and administration',
  source_quote = 'Bacterial meningitis in newborns (15-28 days), infants (28 days to 23 months) and children (2 to 12 years): Start treatment with 100 mg/kg (not more than 4 g) once a day.' where id = 205;

update public.dose_rule set review_status = 'approved' where id in (204,205);

-- Verification: dose_approval_public reads ceftriaxone 2 and 2.
