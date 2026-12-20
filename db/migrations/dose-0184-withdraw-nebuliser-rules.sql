-- dose-0184: incident and repair, recorded in full.
-- dose-0180 wrote the two salbutamol nebuliser rules (400 adult 5 mg, 401 child 4-12 y 2.5 mg) with
-- form_filter inhalation. The app applies every rule whose form_filter allows the product's form class,
-- and "inhalation" is the same class for a metered-dose inhaler, so the five salbutamol 100 microgram
-- inhalers began showing a nebulised dose next to their 2-puff rule. A wrong instruction on the inhaler
-- in the patient's hand, so the rules have to come out until the build side adds a nebuliser form class.
-- The first attempt parked them on form_filter 'nebuliser', which the table's own check constraint
-- dose_rule_form_filter_known rejected (the vocabulary is oral_any, oral_solid, oral_liquid, injection,
-- inhalation, topical, ophthalmic, otic, rectal, vaginal), and that left them pending, which the app
-- treats as "not approved yet" for the whole ingredient and would have darkened all five inhalers.
-- Setting them back to pending is not an option either, for the same reason: the app blocks an
-- ingredient when its approved count is below its rule count.
-- So they are withdrawn here. Their text, quotes and arithmetic are in dose-0180 and are rewritten when
-- the nebuliser form class lands, at which point they bind the ampoules and rule 316 binds only inhalers.
delete from public.dose_rule_source where rule_id in (400,401);
delete from public.dose_rule where id in (400,401);
select id, form_filter, population, review_status from public.dose_rule where ingredient_key='salbutamol' order by id;
select count(*) filter (where review_status='approved') as approved, count(*) as total from public.dose_rule where ingredient_key='salbutamol';
select ingredient_key, approved_by, rules_version from public.dose_ingredient_approval where ingredient_key='salbutamol';
