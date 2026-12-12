-- dose-0222: 29 solid rows whose composition states the base strength in mg per tablet.
--
-- Fourth block of the 669, and the one I had called hand work. It is not: 31 of the 69 solid rows that
-- have a composition are salt masses needing the same join as the injections, and 31 are already base.
-- Of those 31, two are held here rather than written: 4233 states no per_amount and a 1 g azithromycin
-- pack is a sachet, not a tablet, so its form is in question; 3688 is 'Cephalexin monohydrate 1.064 g',
-- a salt mass for a 1 g tablet.
--
-- Solid is the one form where the unit gate runs (ClinicalReference 447-450: a rule that names a unit
-- strength only applies when the row's strength is within 1 mg of it). A null row strength already fails
-- every such rule, so a correct value here can only let rules through that were waiting for it. The
-- before and after sets on the resolver were compared product by product to prove nothing dropped.
--
-- No rule is touched and no approval moves; the map only.
begin;
update public.dose_product_map set strength_mg_per_unit=2.5 where product_id in (56930);
update public.dose_product_map set strength_mg_per_unit=4 where product_id in (57082);
update public.dose_product_map set strength_mg_per_unit=5 where product_id in (56209,56902,57354);
update public.dose_product_map set strength_mg_per_unit=8 where product_id in (61078);
update public.dose_product_map set strength_mg_per_unit=10 where product_id in (56843,56936,58389,61841);
update public.dose_product_map set strength_mg_per_unit=20 where product_id in (5237,56935,57541,57683,79625,79627);
update public.dose_product_map set strength_mg_per_unit=25 where product_id in (55560);
update public.dose_product_map set strength_mg_per_unit=30 where product_id in (57537);
update public.dose_product_map set strength_mg_per_unit=40 where product_id in (57540,61842);
update public.dose_product_map set strength_mg_per_unit=50 where product_id in (57299);
update public.dose_product_map set strength_mg_per_unit=100 where product_id in (56479);
update public.dose_product_map set strength_mg_per_unit=250 where product_id in (908);
update public.dose_product_map set strength_mg_per_unit=500 where product_id in (3268,56642,57296);
update public.dose_product_map set strength_mg_per_unit=1000 where product_id in (71078,71092,71110);
commit;
select count(*) filter (where strength_mg_per_unit is not null) as filled, count(*) as total from public.dose_product_map where form_class='solid' and rule_applies;
