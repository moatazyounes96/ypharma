-- dose-0220: the per-vial injection rows whose composition states the base strength.
--
-- Second block of the 669 (main's coverage tranche). The injection subset splits in two by what the
-- composition states: a per-container mass goes in strength_mg_per_unit, a per-ml figure goes in
-- concentration_mg_per_ml as its own write. This is the per-container half only.
--
-- The subset was cut again before writing, because the composition's mass is not always the label's
-- strength: where ingredient_en names a salt (sodium, disodium, dihydrate, sesquihydrate...) the value
-- is the SALT mass, not the base the rules dose. 88 of the 145 per-vial rows are that shape -
-- cefotaxime sodium 524 mg is a 500 mg vial, ceftriaxone disodium 596.5 mg is a 500 mg vial,
-- pantoprazole sodium 42.3 mg is a 40 mg vial. Writing the salt mass would put a number on the row that
-- matches no rule and, once the unit gate widens past solids, would block the row it was meant to serve.
-- Those 88 are held for a decision, not guessed at.
--
-- Written here: the 56 rows whose ingredient is stated as the base and whose value is therefore the
-- labelled strength. 59761 is held too - 'Aciclovir 274.41 mg' is the sodium salt mass of a 250 mg vial.
--
-- No rule is touched and no approval moves; the map only.
begin;
update public.dose_product_map set strength_mg_per_unit=40 where product_id in (6050,57662,59689,60203,71547,71599);
update public.dose_product_map set strength_mg_per_unit=125 where product_id in (2293);
update public.dose_product_map set strength_mg_per_unit=250 where product_id in (130,165,374,5773,78812);
update public.dose_product_map set strength_mg_per_unit=500 where product_id in (1108,2071,3211,4441,5243,5691,55718,56292,56582,56991,57642,59488,59717,59780,60041,72666,72681,78690,79505,79506,81667);
update public.dose_product_map set strength_mg_per_unit=1000 where product_id in (1009,1110,2072,3210,3277,3508,5242,5690,56883,58447,58676,60042,60210,61147,72624,72679,83027);
update public.dose_product_map set strength_mg_per_unit=2000 where product_id in (4087,4686,6607,6768,59374,61148);
commit;
select count(*) filter (where strength_mg_per_unit is not null) as filled, count(*) as total from public.dose_product_map where form_class='injection' and rule_applies;
