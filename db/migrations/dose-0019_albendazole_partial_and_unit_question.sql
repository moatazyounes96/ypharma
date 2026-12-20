-- dose-0019: albendazole. Rule 212 re-sourced to two Egyptian leaflets; rule 213 left on the US label
-- because the Egyptian leaflets express its dose in millilitres and the catalogue row does not settle
-- the strength, so the unit is unresolved and nothing was guessed.
--
-- 212, cystic hydatid disease under 60 kg, 15 mg/kg a day in two doses with an 800 mg ceiling: Alzental
-- (catalogue row 289) and Bendax (row 1841) both state it word for word, so the rule ends with two
-- Egyptian trade names. Numbers unchanged.
-- 213, cystic hydatid disease 60 kg or more, 400 mg twice daily: Alzental and Bendax both give this
-- patient group "40 mL divided into two equal doses (1 bottle twice a day)". Whether that is 400 mg
-- twice daily depends on the suspension strength, which the catalogue row does not state, so the rule
-- keeps its US label and the ingredient stays dark until he answers the question in the queue document.
--
-- This write removes albendazole's approval row, which is correct: rule 212 is now unreviewed.

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select * from (values
 (212,'Egyptian leaflet - Alzental (catalogue row 289)','Alzental','Dosage and administration','Cystic echinococcosis, patients weighing less than 60 kg: 15 mg/kg/day divided into two equal doses (maximum dose 800 mg/day).','15 mg/kg a day in two doses, maximum 800 mg a day',true,'not_approved'),
 (212,'Egyptian leaflet - Bendax (catalogue row 1841)','Bendax','Dosage and administration','Cystic echinococcosis (hydatid disease, Echinococcus granulosus): over 60 kg, 40 mL in two doses (20 mL twice daily) for 28 days; under 60 kg, 15 mg/kg/day in two doses (maximum 800 mg/day).','under 60 kg 15 mg/kg a day in two doses',true,'not_approved')
) v(rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
where not exists (select 1 from public.dose_rule_source s where s.rule_id = v.rule_id and s.publisher = v.publisher);

update public.dose_rule set source_publisher = 'Egyptian leaflet - Alzental (catalogue row 289)', source_title = 'Alzental',
  source_section = 'Dosage and administration',
  source_quote = 'Cystic echinococcosis, patients weighing less than 60 kg: 15 mg/kg/day divided into two equal doses (maximum dose 800 mg/day).'
 where id = 212;

delete from public.dose_ingredient_approval where ingredient_key = 'albendazole';

-- Verification: rule 212 pending with two Egyptian sources, rule 213 still on DailyMed,
-- dose_approval_public reads albendazole 2 and 1.
