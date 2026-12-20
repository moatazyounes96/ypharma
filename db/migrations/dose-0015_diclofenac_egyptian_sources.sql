-- dose-0015: diclofenac's three rules re-sourced to the Egyptian Potafen leaflet, with Dolphin as the
-- second Egyptian product on the pain rule.
--
-- Potafen (catalogue row 63) states all three doses word for word:
--   pain or primary dysmenorrhoea 50 mg three times a day,
--   osteoarthritis 100 to 150 mg a day in divided doses,
--   rheumatoid arthritis 150 to 200 mg a day in divided doses.
-- Dolphin (row 804) gives primary dysmenorrhoea as 50 to 150 mg a day, so rule 238 ends with two
-- Egyptian trade names; 239 and 240 end with the Egyptian leaflet plus the retained DailyMed row.
-- No number moved, so his approval carries on all three.

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select * from (values
 (238,'Egyptian leaflet - Potafen (catalogue row 63)','Potafen','Dosage and administration','For pain or primary dysmenorrhea, the recommended dosage is 50 mg three times a day.','50 mg three times a day',true,'not_approved'),
 (238,'Egyptian leaflet - Dolphin (catalogue row 804)','Dolphin','Dosage and administration','For primary dysmenorrhea, adjust the daily dose individually; it is generally 50 to 150 mg.','50 to 150 mg a day',true,'not_approved'),
 (239,'Egyptian leaflet - Potafen (catalogue row 63)','Potafen','Dosage and administration','For osteoarthritis, the recommended dosage is 100 to 150 mg/day in divided doses: 50 mg twice a day or three times a day.','100 to 150 mg a day in divided doses',true,'not_approved'),
 (240,'Egyptian leaflet - Potafen (catalogue row 63)','Potafen','Dosage and administration','For rheumatoid arthritis, the recommended dosage is 150 to 200 mg/day in divided doses: 50 mg three times a day or four times a day.','150 to 200 mg a day in divided doses',true,'not_approved')
) v(rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
where not exists (select 1 from public.dose_rule_source s where s.rule_id = v.rule_id and s.publisher = v.publisher);

update public.dose_rule set source_publisher = 'Egyptian leaflet - Potafen (catalogue row 63)', source_title = 'Potafen',
  source_section = 'Dosage and administration',
  source_quote = 'For pain or primary dysmenorrhea, the recommended dosage is 50 mg three times a day.' where id = 238;
update public.dose_rule set source_publisher = 'Egyptian leaflet - Potafen (catalogue row 63)', source_title = 'Potafen',
  source_section = 'Dosage and administration',
  source_quote = 'For osteoarthritis, the recommended dosage is 100 to 150 mg/day in divided doses: 50 mg twice a day or three times a day.' where id = 239;
update public.dose_rule set source_publisher = 'Egyptian leaflet - Potafen (catalogue row 63)', source_title = 'Potafen',
  source_section = 'Dosage and administration',
  source_quote = 'For rheumatoid arthritis, the recommended dosage is 150 to 200 mg/day in divided doses: 50 mg three times a day or four times a day.' where id = 240;

update public.dose_rule set review_status = 'approved' where id in (238,239,240);

-- Verification: dose_approval_public reads diclofenac 3 and 3.
