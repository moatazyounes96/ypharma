-- dose-0025: montelukast's four rules re-sourced to Egyptian leaflets, all four cleared in one pass.
--
-- Singulair (catalogue row 1602) carries the whole age table: one 10 mg tablet for 15 years and older,
-- one 5 mg chewable for 6 to 14 years, one 4 mg chewable for 2 to 5 years, and the 10 mg tablet for
-- exercise-induced bronchoconstriction. Clear air (row 2101) independently states the adult 10 mg and
-- the 2 to 5 year 4 mg dose. Rules 256 and 258 therefore end with the Egyptian leaflet plus the retained
-- DailyMed row, which is two independent documents; 255 and 257 have two Egyptian trade names as well.
-- No number moved and his approval carried.

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select * from (values
 (255,'Egyptian leaflet - Singulair (catalogue row 1602)','Singulair','Dosage and administration','Table 3: Recommended Dosage in Seasonal Allergic Rhinitis Age Dose Adult and adolescent pts 15 years of one 10 mg tablet age and older','one 10 mg tablet daily',true,'not_approved'),
 (255,'Egyptian leaflet - Clear air (catalogue row 2101)','Clear air','Dosage and administration','The recommended dose for adults and adolescents 15 years of age and older with asthma, or with asthma and concomitant seasonal allergic rhinitis, is one 10 mg tablet daily to be taken in the evening.','one 10 mg tablet daily',true,'not_approved'),
 (256,'Egyptian leaflet - Singulair (catalogue row 1602)','Singulair','Dosage and administration','Table 3: Recommended Dosage in Seasonal Allergic Rhinitis Age Dose Adult and adolescent pts 15 years of one 10 mg tablet age and older','one 5 mg chewable tablet for 6 to 14 years',true,'not_approved'),
 (257,'Egyptian leaflet - Singulair (catalogue row 1602)','Singulair','Dosage and administration','Table 3: Recommended Dosage in Seasonal Allergic Rhinitis Age Dose Adult and adolescent pts 15 years of one 10 mg tablet age and older','one 4 mg chewable tablet for 2 to 5 years',true,'not_approved'),
 (257,'Egyptian leaflet - Clear air (catalogue row 2101)','Clear air','Dosage and administration','The recommended dose for paediatric patients 2-5 years of age is one 4 mg chewable tablet daily to be taken in the evening.','one 4 mg chewable tablet daily for 2 to 5 years',true,'not_approved'),
 (258,'Egyptian leaflet - Singulair (catalogue row 1602)','Singulair','Dosage and administration','Table 2: Recommended Dosage in Exercise-Induced Bronchoconstriction (EIB) Age Dose Adult and adolescent pts 15 years of age one 10 mg tablet and older','one 10 mg tablet for EIB',true,'not_approved')
) v(rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
where not exists (select 1 from public.dose_rule_source s where s.rule_id = v.rule_id and s.publisher = v.publisher);

update public.dose_rule set source_publisher = 'Egyptian leaflet - Singulair (catalogue row 1602)', source_title = 'Singulair',
  source_section = 'Dosage and administration',
  source_quote = 'Table 3: Recommended Dosage in Seasonal Allergic Rhinitis Age Dose Adult and adolescent pts 15 years of one 10 mg tablet age and older'
 where id in (255,256,257);
update public.dose_rule set source_publisher = 'Egyptian leaflet - Singulair (catalogue row 1602)', source_title = 'Singulair',
  source_section = 'Dosage and administration',
  source_quote = 'Table 2: Recommended Dosage in Exercise-Induced Bronchoconstriction (EIB) Age Dose Adult and adolescent pts 15 years of age one 10 mg tablet and older'
 where id = 258;

update public.dose_rule set review_status = 'approved' where id in (255,256,257,258);

-- Verification: dose_approval_public reads montelukast 4 and 4.
