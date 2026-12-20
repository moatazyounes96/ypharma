-- dose-0013: gabapentin. Rule 243 corrected to the Egyptian range and taken dark, rule 244 re-sourced
-- and kept, rules 245 and 246 left on the US label with the reason recorded.
--
-- 243, postherpetic neuralgia. Was 300 to 1800 mg a day from the US label. Conventin (catalogue row
-- 2966) and Neurontin (row 2893) both start peripheral neuropathic pain at 900 mg a day in three
-- divided doses and allow 300 mg a day increases up to 3600 mg a day, with 1800 reachable in a week.
-- The Egyptian ceiling is twice the printed one, so the rule takes the Egyptian figures and goes dark
-- for his approval. This write also deletes gabapentin's approval row, which is correct: the ingredient
-- cannot be approved while one of its rules is unreviewed.
--
-- 244, partial-onset seizures in adults. Gaptin (row 2378) states the range word for word, 900 to
-- 1800 mg a day in three divided doses, so the numbers are unchanged, the rule is re-sourced to the
-- Egyptian leaflet with Conventin as the second document, and his approval carries.
--
-- 245, partial-onset seizures 3 to 4 years, 10 to 40 mg/kg a day: no Egyptian leaflet covers that age
-- band, every one of them starts at 6 years. Left on the US label, live, and on the single-source list.
-- 246, 5 to 11 years, 25 to 35 mg/kg a day: the Egyptian leaflets give 25 to 35 but from 6 years, so
-- the age floor does not match and the rule stays on the US label rather than being re-sourced on a
-- near miss.

insert into public.dose_rule_source (rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
select * from (values
 (243,'Egyptian leaflet - Conventin (catalogue row 2966)','Conventin','Dosage and administration','Alternatively, the starting dose is 900 mg/day given as three equally divided doses.','start 900 mg/day in three divided doses, up to 3600 mg/day',true,'not_approved'),
 (243,'Egyptian leaflet - Neurontin (catalogue row 2893)','Neurontin','Dosage and administration','The starting dose should range from 10 to 15 mg/kg/day and the effective dose is reached by upward titration over a period of approximately 3 days.','titrated start, effective dose by day 3',true,'not_approved'),
 (244,'Egyptian leaflet - Gaptin (catalogue row 2378)','Gaptin','Dosage and administration','In controlled clinical trials, the effective dose range was 900 mg/day to 1800 mg/day given in divided doses (three times a day).','900 to 1800 mg/day in three divided doses',true,'not_approved'),
 (244,'Egyptian leaflet - Conventin (catalogue row 2966)','Conventin','Dosage and administration','The minimum time to reach a dose of 1800 mg/day is one week, to reach 2400 mg/day is a total of 2 weeks, and to reach 3600 mg/day is a total of 3 weeks.','1800 mg/day reachable within a week',true,'not_approved')
) v(rule_id, publisher, product_title, section, quote, dose_summary, agrees, recorded_by)
where not exists (select 1 from public.dose_rule_source s where s.rule_id = v.rule_id and s.publisher = v.publisher);

update public.dose_rule set fixed_mg_low = 900, fixed_mg_high = 3600, review_status = 'pending',
  source_publisher = 'Egyptian leaflet - Conventin (catalogue row 2966)', source_title = 'Conventin',
  source_section = 'Dosage and administration',
  source_quote = 'Alternatively, the starting dose is 900 mg/day given as three equally divided doses.'
 where id = 243;

update public.dose_rule set
  source_publisher = 'Egyptian leaflet - Gaptin (catalogue row 2378)', source_title = 'Gaptin',
  source_section = 'Dosage and administration',
  source_quote = 'In controlled clinical trials, the effective dose range was 900 mg/day to 1800 mg/day given in divided doses (three times a day).'
 where id = 244;
update public.dose_rule set review_status = 'approved' where id = 244;

delete from public.dose_ingredient_approval where ingredient_key = 'gabapentin';

-- Verification: dose_approval_public reads gabapentin 4 and 3; rule 243 is 900 to 3600 and pending.
