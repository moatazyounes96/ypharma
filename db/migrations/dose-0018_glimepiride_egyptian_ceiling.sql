-- dose-0018: glimepiride corrected to the Egyptian ceiling and taken dark.
--
-- The rule printed 1 to 8 mg a day from the US label. Every Egyptian glimepiride leaflet in the
-- catalogue stops at 6 mg: Amaryl (catalogue row 259) "The top advised dose is 6 mg of Amaryl a day",
-- Diabride (row 53) and Dolcyl (row 1074) "The highest advised dose is 6 mg of glimepiride a day". A
-- contradiction loses, so the ceiling moves to 6 mg and the rule goes dark for his approval. This write
-- also removes glimepiride's approval row, which is correct while its only rule is unreviewed.
--
-- Note for future writes: dose_rule_source is unique on (rule_id, publisher), so one leaflet can supply
-- only one quoted row per rule. The 1 mg starting dose is quoted on the Diabride row and the 6 mg
-- ceiling on the Dolcyl and Amaryl rows.

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select * from (values
 (247,'Egyptian leaflet - Diabride (catalogue row 53)','Diabride','Dosage and administration','The first dose is 1 mg of glimepiride a day.','start 1 mg once daily',true,'not_approved'),
 (247,'Egyptian leaflet - Dolcyl (catalogue row 1074)','Dolcyl','Dosage and administration','The highest advised dose is 6 mg of glimepiride a day.','maximum 6 mg a day',true,'not_approved'),
 (247,'Egyptian leaflet - Amaryl (catalogue row 259)','Amaryl','Dosage and administration','The top advised dose is 6 mg of Amaryl a day.','maximum 6 mg a day',true,'not_approved')
) v(rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
where not exists (select 1 from public.dose_rule_source s where s.rule_id = v.rule_id and s.publisher = v.publisher);

update public.dose_rule set fixed_mg_high = 6, review_status = 'pending',
  source_publisher = 'Egyptian leaflet - Diabride (catalogue row 53)', source_title = 'Diabride',
  source_section = 'Dosage and administration',
  source_quote = 'The highest advised dose is 6 mg of glimepiride a day.'
 where id = 247;

delete from public.dose_ingredient_approval where ingredient_key = 'glimepiride';

-- Verification: rule 247 is 1 to 6 mg, pending, and dose_approval_public reads glimepiride 1 and 0.
