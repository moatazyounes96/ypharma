-- dose-0199: eighteen catalogue route corrections where the composition line settles the route
-- and the map's form_class is already right.
--
-- Why these are safe: the app selects route_class from dose_product_public and never reads it
-- (ClinicalReference.kt:355 is the only mention in the Kotlin). A route correction therefore cannot
-- change a dose. What it changes is the map's own honesty: a 15 mg/2 ml meloxicam ampoule was
-- recorded as route oral while its form said injection, and the disagreement count could not tell
-- that apart from a product whose form was wrong.
--
-- The evidence is the catalogue composition line on each row, quoted in the notes below. No rule,
-- no approval row and no form_class is touched.
begin;

-- Meloxicam ampoules: "Meloxicam 15mg/2 ml", "15mg/3 ml", "15mg/1.5 ml", "10mg/ml of solution".
update public.dose_product_map set route_class = 'injection'
 where product_id in (51, 1161, 1696, 2751, 5873, 81830, 81913, 81914)
   and form_class = 'injection' and route_class = 'oral';

-- Meloxicam suppositories: "Meloxicam 15mg/suppository", "15mg/rectal suppository".
update public.dose_product_map set route_class = 'rectal'
 where product_id in (1701, 1755, 4613, 79811, 81818)
   and form_class = 'rectal' and route_class = 'oral';

-- Esomeprazole 40 mg tablet carried as route topical: "Esomeprazole magnesium trihydrate 44.56mg".
update public.dose_product_map set route_class = 'oral'
 where product_id = 55324 and form_class = 'solid' and route_class = 'topical';

-- Paracetamol 500 mg caplets carried as route other: "Paracetamol 500mg/caplet".
update public.dose_product_map set route_class = 'oral'
 where product_id in (2051, 78421, 80425, 80426)
   and form_class = 'solid' and route_class = 'other';

commit;

-- Verification: 18 rows, no row left on its old route, and the disagreement count drops by 18.
select count(*) filter (where route_class = 'injection') as injection,
       count(*) filter (where route_class = 'rectal')    as rectal,
       count(*) filter (where route_class = 'oral')      as oral
  from public.dose_product_map
 where product_id in (51,1161,1696,2751,5873,81830,81913,81914,
                      1701,1755,4613,79811,81818,55324,2051,78421,80425,80426);
