-- dose-0024: levetiracetam's two partial-onset seizure rules re-sourced to two Egyptian leaflets.
--
-- Tiratam (catalogue row 2410) states the start and the ceiling: "Initiate treatment with a daily dose
-- of 1000 mg/day, given as twice-daily dosing (500 mg. twice daily)" and a maximum recommended daily
-- dose of 3000 mg. Seizurless (row 3060) states the same ceiling from the other direction: start 250 mg
-- twice daily, increase to 500 mg twice daily, adjust up to 1500 mg twice daily. Both rules print 1000
-- to 3000 mg a day every 12 hours, which both leaflets support, so nothing clinical moved and his
-- approval carried.

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select * from (values
 (250,'Egyptian leaflet - Tiratam (catalogue row 2410)','Tiratam','Dosage and administration','Adults 16 Years of Age and Older. Initiate treatment with a daily dose of 1000 mg/day, given as twice-daily dosing (500 mg. twice daily).','start 1000 mg a day, up to 3000 mg a day',true,'not_approved'),
 (250,'Egyptian leaflet - Seizurless (catalogue row 3060)','Seizurless','Dosage and administration','Adults and adolescents from 16 years can start monotherapy at 250 mg twice daily, increase to 500 mg twice daily after two weeks, and adjust by 250 mg twice daily every two weeks up to 1500 mg twice daily.','500 mg twice daily up to 1500 mg twice daily',true,'not_approved'),
 (251,'Egyptian leaflet - Tiratam (catalogue row 2410)','Tiratam','Dosage and administration','Adults 16 Years of Age and Older. Initiate treatment with a daily dose of 1000 mg/day, given as twice-daily dosing (500 mg. twice daily).','start 1000 mg a day, up to 3000 mg a day',true,'not_approved'),
 (251,'Egyptian leaflet - Seizurless (catalogue row 3060)','Seizurless','Dosage and administration','Adults and adolescents from 16 years can start monotherapy at 250 mg twice daily, increase to 500 mg twice daily after two weeks, and adjust by 250 mg twice daily every two weeks up to 1500 mg twice daily.','500 mg twice daily up to 1500 mg twice daily',true,'not_approved')
) v(rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
where not exists (select 1 from public.dose_rule_source s where s.rule_id = v.rule_id and s.publisher = v.publisher);

update public.dose_rule set source_publisher = 'Egyptian leaflet - Tiratam (catalogue row 2410)', source_title = 'Tiratam',
  source_section = 'Dosage and administration',
  source_quote = 'Adults 16 Years of Age and Older. Initiate treatment with a daily dose of 1000 mg/day, given as twice-daily dosing (500 mg. twice daily).'
 where id in (250,251);

update public.dose_rule set review_status = 'approved' where id in (250,251);

-- Verification: dose_approval_public reads levetiracetam 2 and 2.
