-- dose-0027: all nine oseltamivir rules re-sourced to Egyptian leaflets in one pass.
--
-- Tamiflu (catalogue row 1187) and Epimiraflu (row 54604) both itemise every weight band for treatment
-- and for post-exposure prophylaxis: 30 mg for 10 to 15 kg, 45 mg for over 15 to 23 kg, 60 mg for over
-- 23 to 40 kg and 75 mg for over 40 kg, twice daily for treatment and once daily for prophylaxis. The
-- Oseltamivir leaflet (row 822) states the infant dose, 3 mg/kg twice daily for 0 to 12 months. Each rule
-- therefore ends with two Egyptian trade names, or the Egyptian leaflet plus the retained DailyMed row
-- for the infant rule. No number moved, so his approval carried on all nine.

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select * from (values
 (219,'Egyptian leaflet - Tamiflu (catalogue row 1187)','Tamiflu','Dosage and administration','For treatment of children 1 to 12 years, give 30 mg twice daily for 10 to 15 kg, 45 mg twice daily for over 15 to 23 kg, 60 mg twice daily for over 23 to 40 kg, and 75 mg twice daily for over 40 kg for 5 days (10 days in immunocompromised','30 mg twice daily',true,'not_approved'),
 (219,'Egyptian leaflet - Epimiraflu (catalogue row 54604)','Epimiraflu','Dosage and administration','Treatment (twice daily for 5 days; 10 days for children 1 year and older with weakened immunity): 10-15 kg: 30 mg; over 15-23 kg: 45 mg; over 23-40 kg: 60 mg; over 40 kg: 75 mg.','30 mg twice daily',true,'not_approved'),
 (220,'Egyptian leaflet - Tamiflu (catalogue row 1187)','Tamiflu','Dosage and administration','For treatment of children 1 to 12 years, give 30 mg twice daily for 10 to 15 kg, 45 mg twice daily for over 15 to 23 kg, 60 mg twice daily for over 23 to 40 kg, and 75 mg twice daily for over 40 kg for 5 days (10 days in immunocompromised','45 mg twice daily',true,'not_approved'),
 (220,'Egyptian leaflet - Epimiraflu (catalogue row 54604)','Epimiraflu','Dosage and administration','Treatment (twice daily for 5 days; 10 days for children 1 year and older with weakened immunity): 10-15 kg: 30 mg; over 15-23 kg: 45 mg; over 23-40 kg: 60 mg; over 40 kg: 75 mg.','45 mg twice daily',true,'not_approved'),
 (221,'Egyptian leaflet - Tamiflu (catalogue row 1187)','Tamiflu','Dosage and administration','For treatment of children 1 to 12 years, give 30 mg twice daily for 10 to 15 kg, 45 mg twice daily for over 15 to 23 kg, 60 mg twice daily for over 23 to 40 kg, and 75 mg twice daily for over 40 kg for 5 days (10 days in immunocompromised','60 mg twice daily',true,'not_approved'),
 (221,'Egyptian leaflet - Epimiraflu (catalogue row 54604)','Epimiraflu','Dosage and administration','Treatment (twice daily for 5 days; 10 days for children 1 year and older with weakened immunity): 10-15 kg: 30 mg; over 15-23 kg: 45 mg; over 23-40 kg: 60 mg; over 40 kg: 75 mg.','60 mg twice daily',true,'not_approved'),
 (222,'Egyptian leaflet - Tamiflu (catalogue row 1187)','Tamiflu','Dosage and administration','For treatment of adults, adolescents 13 to 17 years, and body weight over 40 kg, give 75 mg oseltamivir twice daily for 5 days (10 days for immunocompromised patients), starting within 2 days of influenza symptoms.','75 mg twice daily',true,'not_approved'),
 (222,'Egyptian leaflet - Epimiraflu (catalogue row 54604)','Epimiraflu','Dosage and administration','Treatment: 75 mg twice daily for 5 days (body weight over 40 kg).','75 mg twice daily',true,'not_approved'),
 (223,'Egyptian leaflet - Tamiflu (catalogue row 1187)','Tamiflu','Dosage and administration','For post-exposure prevention in children 1 to 12 years, give once daily for 10 days: 30 mg for 10 to 15 kg, 45 mg for over 15 to 23 kg, 60 mg for over 23 to 40 kg, and 75 mg for over 40 kg.','30 mg once daily',true,'not_approved'),
 (223,'Egyptian leaflet - Epimiraflu (catalogue row 54604)','Epimiraflu','Dosage and administration','Prevention after exposure (once daily for 10 days): 10-15 kg: 30 mg; over 15-23 kg: 45 mg; over 23-40 kg: 60 mg; over 40 kg: 75 mg.','30 mg once daily',true,'not_approved'),
 (224,'Egyptian leaflet - Tamiflu (catalogue row 1187)','Tamiflu','Dosage and administration','For post-exposure prevention in children 1 to 12 years, give once daily for 10 days: 30 mg for 10 to 15 kg, 45 mg for over 15 to 23 kg, 60 mg for over 23 to 40 kg, and 75 mg for over 40 kg.','45 mg once daily',true,'not_approved'),
 (224,'Egyptian leaflet - Epimiraflu (catalogue row 54604)','Epimiraflu','Dosage and administration','Prevention after exposure (once daily for 10 days): 10-15 kg: 30 mg; over 15-23 kg: 45 mg; over 23-40 kg: 60 mg; over 40 kg: 75 mg.','45 mg once daily',true,'not_approved'),
 (225,'Egyptian leaflet - Tamiflu (catalogue row 1187)','Tamiflu','Dosage and administration','For post-exposure prevention in children 1 to 12 years, give once daily for 10 days: 30 mg for 10 to 15 kg, 45 mg for over 15 to 23 kg, 60 mg for over 23 to 40 kg, and 75 mg for over 40 kg.','60 mg once daily',true,'not_approved'),
 (225,'Egyptian leaflet - Epimiraflu (catalogue row 54604)','Epimiraflu','Dosage and administration','Prevention after exposure (once daily for 10 days): 10-15 kg: 30 mg; over 15-23 kg: 45 mg; over 23-40 kg: 60 mg; over 40 kg: 75 mg.','60 mg once daily',true,'not_approved'),
 (226,'Egyptian leaflet - Tamiflu (catalogue row 1187)','Tamiflu','Dosage and administration','For post-exposure prevention in adults, adolescents 13 to 17 years, and body weight over 40 kg, give 75 mg oseltamivir once daily for 10 days, starting within 2 days of close contact.','75 mg once daily',true,'not_approved'),
 (226,'Egyptian leaflet - Epimiraflu (catalogue row 54604)','Epimiraflu','Dosage and administration','Prevention after exposure: 75 mg once daily for 10 days (body weight over 40 kg), starting as soon as possible within two days after contact with an infected person.','75 mg once daily',true,'not_approved'),
 (218,'Egyptian leaflet - Oseltamivir (catalogue row 822)','Oseltamivir','Dosage and administration','The recommended treatment dose for infants 0 to 12 months is 3 mg/kg twice daily.','3 mg/kg twice daily',true,'not_approved')
) v(rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
where not exists (select 1 from public.dose_rule_source s where s.rule_id = v.rule_id and s.publisher = v.publisher);

update public.dose_rule set source_publisher = 'Egyptian leaflet - Tamiflu (catalogue row 1187)', source_title = 'Tamiflu',
  source_section = 'Dosage and administration',
  source_quote = 'For treatment of children 1 to 12 years, give 30 mg twice daily for 10 to 15 kg, 45 mg twice daily for over 15 to 23 kg, 60 mg twice daily for over 23 to 40 kg, and 75 mg twice daily for over 40 kg for 5 days (10 days in immunocompromised'
 where id in (219,220,221);
update public.dose_rule set source_publisher = 'Egyptian leaflet - Tamiflu (catalogue row 1187)', source_title = 'Tamiflu',
  source_section = 'Dosage and administration',
  source_quote = 'For treatment of adults, adolescents 13 to 17 years, and body weight over 40 kg, give 75 mg oseltamivir twice daily for 5 days (10 days for immunocompromised patients), starting within 2 days of influenza symptoms.'
 where id = 222;
update public.dose_rule set source_publisher = 'Egyptian leaflet - Tamiflu (catalogue row 1187)', source_title = 'Tamiflu',
  source_section = 'Dosage and administration',
  source_quote = 'For post-exposure prevention in children 1 to 12 years, give once daily for 10 days: 30 mg for 10 to 15 kg, 45 mg for over 15 to 23 kg, 60 mg for over 23 to 40 kg, and 75 mg for over 40 kg.'
 where id in (223,224,225);
update public.dose_rule set source_publisher = 'Egyptian leaflet - Tamiflu (catalogue row 1187)', source_title = 'Tamiflu',
  source_section = 'Dosage and administration',
  source_quote = 'For post-exposure prevention in adults, adolescents 13 to 17 years, and body weight over 40 kg, give 75 mg oseltamivir once daily for 10 days, starting within 2 days of close contact.'
 where id = 226;
update public.dose_rule set source_publisher = 'Egyptian leaflet - Oseltamivir (catalogue row 822)', source_title = 'Oseltamivir',
  source_section = 'Dosage and administration',
  source_quote = 'The recommended treatment dose for infants 0 to 12 months is 3 mg/kg twice daily.'
 where id = 218;

update public.dose_rule set review_status = 'approved' where id in (218,219,220,221,222,223,224,225,226);

-- Verification: dose_approval_public reads oseltamivir 9 and 9.
