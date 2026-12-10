-- dose-0012: dexamethasone's two oral rules re-sourced from the US label to Egyptian leaflets.
--
-- The numbers were confirmed before anything was written, and both rules were already pending with no
-- approval behind them, so nothing is being carried forward here: they wait for his approval either way.
--
--   rule 314, initial oral dose in adults, 0.75 to 9 mg a day: Deltasone (catalogue row 2078) states
--     it word for word, and Orazone (row 1970) gives the adult oral range as 0.5 to 10 mg a day.
--   rule 315, acute exacerbation of multiple sclerosis, 30 mg a day for a week: Deltasone (row 2078)
--     states the course exactly. No second Egyptian product in the catalogue or in his Drive folder
--     states that course, so this rule ends the batch single-source and stays on the worklist.
--
-- His Drive folder was searched as well (EDA-855-DEXAMETHASONE B.P 2018 0.500 mg and the other
-- dexamethasone files); the oral tablet leaflet there does not state the multiple sclerosis course.

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select * from (values
 (314,'Egyptian leaflet - Deltasone (catalogue row 2078)','Deltasone','Dosage and administration','The starting dose ranges from 0.75 to 9 mg a day depending on the disease treated.','0.75 to 9 mg a day to start',true,'not_approved'),
 (314,'Egyptian leaflet - Orazone (catalogue row 1970)','Orazone','Dosage and administration','Oral daily doses of 0.5 - 10 mg are usually enough.','0.5 to 10 mg a day in adults',true,'not_approved'),
 (315,'Egyptian leaflet - Deltasone (catalogue row 2078)','Deltasone','Dosage and administration','In treating acute flare-ups of multiple sclerosis, daily doses of 30 mg of dexamethasone for a week, followed by 4 to 12 mg every other day for one month','30 mg a day for a week, then 4 to 12 mg every other day',true,'not_approved')
) v(rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
where not exists (select 1 from public.dose_rule_source s where s.rule_id = v.rule_id and s.publisher = v.publisher);

update public.dose_rule set source_publisher = 'Egyptian leaflet - Deltasone (catalogue row 2078)',
  source_title = 'Deltasone', source_section = 'Dosage and administration',
  source_quote = 'The starting dose ranges from 0.75 to 9 mg a day depending on the disease treated.'
 where id = 314;
update public.dose_rule set source_publisher = 'Egyptian leaflet - Deltasone (catalogue row 2078)',
  source_title = 'Deltasone', source_section = 'Dosage and administration',
  source_quote = 'In treating acute flare-ups of multiple sclerosis, daily doses of 30 mg of dexamethasone for a week, followed by 4 to 12 mg every other day for one month'
 where id = 315;

-- Verification: both rules pending, 314 with three documents, 315 with two.
