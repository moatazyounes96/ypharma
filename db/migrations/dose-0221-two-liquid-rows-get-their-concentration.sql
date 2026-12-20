-- dose-0221: the two liquid rows whose composition states a base strength per millilitre.
--
-- Third block of the 669. concentration_mg_per_ml = strength_value / per_amount(ml).
--
-- The liquid single-component set is 15 rows and only two survive the same salt test the injection
-- block ran into: cefalexin monohydrate 262.95 mg/5 ml is 250 mg of cefalexin, cefixime trihydrate
-- 11.9 mg/5 ml is 10 mg of cefixime, amoxicillin trihydrate 114.78 mg/ml is 100 mg of amoxicillin.
-- Dividing the salt mass would bake a 5% error into every volume the app prints, so those seven are
-- held with the injection salts. Six more have no per-millilitre figure at all and are held too.
--
-- No rule is touched and no approval moves; the map only.
begin;
update public.dose_product_map set concentration_mg_per_ml=100 where product_id=5012;
update public.dose_product_map set concentration_mg_per_ml=50  where product_id=56201;
commit;
select count(*) filter (where concentration_mg_per_ml is not null) as filled, count(*) as total from public.dose_product_map where form_class='liquid' and rule_applies;
