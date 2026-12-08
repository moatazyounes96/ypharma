-- dose-0020: albendazole rule 213 settled by arithmetic, not by a question to him.
--
-- dose-0019 left rule 213 on the US label because the Egyptian leaflets express its dose in millilitres.
-- The strength is printed in each leaflet's own composition section, which the catalogue copy does not
-- carry but his Drive folder does: EDA-19281-Alzental says "Each 1 ml contains: Albendazole micronized
-- 20 mg" and "Each 20 ml contains: 0.4 g", and EDA-20366-Bendax says "Each 10 ml oral suspension
-- contains: Albendazole 200 mg". Both are 20 mg per mL, so 40 mL a day is 800 mg a day, which is the
-- 400 mg twice daily the rule prints. The rule is confirmed, not contradicted, so it takes Egyptian
-- sources and its approval stands.
--
-- 212 was already sourced in dose-0019; both rules are approved here by update after the approval row
-- was restored with its original message id.

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select * from (values
 (213,'Egyptian leaflet - Alzental (catalogue row 289)','Alzental','Dosage and administration','Cystic echinococcosis or hydatidosis (Echinococcus granulosus), patients weighing 60 kg or more: 40 mL divided into two equal doses (1 bottle twice a day) for 28 days.','40 mL a day in two doses, 20 mg per mL so 800 mg a day',true,'not_approved'),
 (213,'Egyptian leaflet - Bendax (catalogue row 1841)','Bendax','Dosage and administration','Cystic echinococcosis (hydatid disease, Echinococcus granulosus): over 60 kg, 40 mL in two doses (20 mL twice daily) for 28 days; under 60 kg, 15 mg/kg/day in two doses (maximum 800 mg/day).','over 60 kg 20 mL twice daily, 20 mg per mL so 800 mg a day',true,'not_approved')
) v(rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
where not exists (select 1 from public.dose_rule_source s where s.rule_id = v.rule_id and s.publisher = v.publisher);

update public.dose_rule set source_publisher = 'Egyptian leaflet - Alzental (catalogue row 289)', source_title = 'Alzental',
  source_section = 'Dosage and administration',
  source_quote = 'Cystic echinococcosis or hydatidosis (Echinococcus granulosus), patients weighing 60 kg or more: 40 mL divided into two equal doses (1 bottle twice a day) for 28 days.'
 where id = 213;

update public.dose_rule set review_status = 'approved' where id in (212,213);

-- Verification: dose_approval_public reads albendazole 2 and 2.
