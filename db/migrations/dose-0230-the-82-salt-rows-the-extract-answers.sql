-- dose-0230: the 82 salt-class rows the catalogue extract answers.
--
-- Fifth block of the 669, and the one that needed the catalogue side's extract. The 126 ids main sent are
-- 152 catalogue rows: 26 of the ids only resolve against products.seq, 13 ids carry 39 rows between them,
-- and 53 rows state the composition as a bare substance name with no figure, which nothing can be
-- converted from. Those 40 products stay on the leaflet list.
--
-- The join, spelled out because it is the whole risk: product_ingredients carries the SALT mass for these
-- rows (cefotaxime sodium 524 mg for a 500 mg vial, ceftriaxone disodium 596.5 mg for a 500 mg vial,
-- pantoprazole sodium sesquihydrate 45.11 mg for a 40 mg vial). That salt mass identifies which catalogue
-- row belongs to the product. The base is the other mass in that same row - a salt is always heavier than
-- its base, so it is the smaller of the pair - and where the two figures differ by more than 35 percent
-- there is no pair and the row was left for a leaflet rather than guessed at.
--
-- Four rows that did resolve are held instead of written: 1714, 3412, 5427 and 58744 have form_class
-- 'solid' against a suspension or a vial in their own per_amount. A solid strength on a suspension is the
-- section 4 defect, not a fix for it.
--
-- 4112 is a suspension at 250 mg per 5 ml, so it gets a concentration (50 mg/ml), not a unit strength.
--
-- The bases that come out are 5, 10, 20, 40, 250, 500, 1000 and 2000 mg and nothing else. Every one is a
-- standard strength, which is the check that the join did not invert a salt and a base anywhere.
--
-- No rule is touched and no approval moves; the map only. Writing a strength can only let rules through
-- that were waiting for it: a null strength already fails every unit-gated rule, so nothing that computed
-- before can stop computing. The id sets are diffed before and after to prove it.

begin;
update public.dose_product_map set strength_mg_per_unit=5 where product_id in (56346,56708,59322);
update public.dose_product_map set strength_mg_per_unit=10 where product_id in (56917,56918,57059,57587);
update public.dose_product_map set strength_mg_per_unit=20 where product_id in (6342,6787,57566,59441);
update public.dose_product_map set strength_mg_per_unit=40 where product_id in (1206,2321,4492,5041,5051,5139,5518,5568,6172,6341,55424,57094,57250,57425,58049,60212,60837,60932);
update public.dose_product_map set strength_mg_per_unit=250 where product_id in (3600,6491,61750);
update public.dose_product_map set strength_mg_per_unit=500 where product_id in (99,368,764,2674,3903,3924,4034,4346,55258,55801,56100,56175,56221,56260,57350,57819,57835,57962,58099,59546,59627,59630,60490,60582);
update public.dose_product_map set strength_mg_per_unit=1000 where product_id in (369,763,1421,2675,3624,3922,4035,55257,55800,56099,57051,57961,59299,59440,59629,60127,60571,61604);
update public.dose_product_map set strength_mg_per_unit=2000 where product_id in (3945,3948,4286,6637,57717,58852,59817);
update public.dose_product_map set concentration_mg_per_ml=50 where product_id in (4112);
commit;

select count(*) filter (where strength_mg_per_unit is not null) as with_strength,
       count(*) filter (where concentration_mg_per_ml is not null) as with_concentration,
       count(*) as total
  from public.dose_product_map
 where product_id in (99,368,369,763,764,1206,1421,2321,2674,2675,3600,3624,3903,3922,3924,3945,3948,4034,4035,4112,4286,4346,4492,5041,5051,5139,5518,5568,6172,6341,6342,6491,6637,6787,55257,55258,55424,55800,55801,56099,56100,56175,56221,56260,56346,56708,56917,56918,57051,57059,57094,57250,57350,57425,57566,57587,57717,57819,57835,57961,57962,58049,58099,58852,59299,59322,59440,59441,59546,59627,59629,59630,59817,60127,60212,60490,60571,60582,60837,60932,61604,61750);

select public.dose_check_approval_record();
