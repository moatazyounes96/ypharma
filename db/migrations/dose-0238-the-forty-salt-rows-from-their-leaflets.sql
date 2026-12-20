-- dose-0238: the 40 salt-class rows, from the Egyptian leaflets. 39 rows written, 3 held.
--
-- WHY THIS BATCH IS SAFE TO RUN AT ANY HOUR: every one of these 42 rows had strength_mg_per_unit AND
-- concentration_mg_per_ml both null in dose_product_map, so not one of them computes a dose today. A write
-- here cannot take a number away from a product that already shows one; it can only add. That was checked
-- against the live map immediately before the write, not inferred.
--
-- WHAT IS WRITTEN: the LABEL strength, the base the pack states, because that is the number printed on the
-- box and the volume the app prints divides by it. The catalogue row states the salt mass; the leaflet
-- states both, so the leaflet decides. The leaflet for each row is named in the comments below.
--
-- FORM AND ROUTE CORRECTIONS (main's decision of 16:26, option (a) and the same for the vials):
--   six oral suspensions the map called solid get form_class = 'liquid' in the same statement as their
--   concentration, so a row is never liquid without a concentration nor concentrated while still solid;
--   two azithromycin injection vials the map called oral solid get route_class and form_class = 'injection'
--   before their 500, because a right strength on the wrong route is worse than no strength.
begin;

-- strength only: the label base strength
update public.dose_product_map m set strength_mg_per_unit = v.s
  from (values (4796,1000),(4797,500),(6671,2000),(78802,1000),(79863,1000),(80797,1000),(80808,1000),
               (80809,1000),(80078,1000),(80702,500),(59225,1000),(82077,250),(83273,250),(81849,40),
               (81850,40),(56304,40),(57989,40),(55578,5),(57019,5),(57755,2.5),(58175,2.5),(81346,2.5),
               (81516,2.5),(82030,2.5),(56739,500),(61772,50)) as v(id, s)
 where m.product_id = v.id;
-- 4796/4797/6671 cefotaxime: EDA-24502 and EDA-24503 Hebitaxime, "Cefotaxime sodium equivalent to 1g / 500mg of Cefotaxime"
-- 78802/79863/80797/80808/80809 (1.05 g), 80078 (1048 mg), 80702 (0.524 g): EDA-25975 Rametax,
--   "1048.28 mg eq.to cefotaxime base 1000 mg" and "524.14 mg eq.to cefotaxime base 500 mg"
-- 59225 (1 g), 82077/83273 (299.28 mg): EDA-22325 Cefaxone, "1.192 g equivalent to Ceftriaxone 1 g" and
--   "298.23 mg equivalent to Ceftriaxone 250 mg"
-- 81849/81850: EDA-29352 Esmorap, "esomeprazole sodium 42.5 mg (Equivalent to Esomeprazole base 40 mg)"
-- 56304/57989: EDA-22037 Controloc, "45.1 mg of pantoprazole sodium sesquihydrate equivalent to 42.3 mg pantoprazole sodium equivalent to 40.0 mg pantoprazole"
-- 55578/57019/57755/58175/81346/81516/82030 bisoprolol: EDA-22558 Bisocard, "contains 5 mg bisoprolol fumarate"
--   (the label strength IS the fumarate, so there is nothing to convert)
-- 56739 metformin: EDA-36616, "Metformin hydrochloride 500 mg equivalent to Metformin 390 mg" (label strength is the salt)
-- 61772 sildenafil citrate 70 mg: EDA-34022 V-Gone, "Sildenafil citrate 140.48 mg (Equivalent to 100 mg Sildenafil)"

-- oral suspensions the map called solid: form and concentration together
update public.dose_product_map m
   set form_class = 'liquid',
       concentration_mg_per_ml = v.c,
       form_note = concat_ws(' ', nullif(m.form_note, ''),
         'Form corrected to liquid 2026-12-08: the leaflet states the strength per 5 ml, so the catalogue form was wrong, not the strength.')
  from (values (78517,50),(79854,25),(58744,20),(83466,20),(83236,40),(81878,25)) as v(id, c)
 where m.product_id = v.id;
-- 78517 amoxicillin 286 mg/5 ml: EDA-14662 Amoxicid, "Amoxicillin Trihydrate 286 mg. Equivalent to 250 mg Amoxicillin base"
-- 79854 amoxicillin 146 mg/5 ml: EDA-16604 Biomox 125 mg/5 ml, "Amoxicillin trihydrate 2.296 gm equivalent to Amoxicillin 2 gm"
-- 58744/83466 cefixime 100 mg/5 ml: EDA-18265 Suprax, suspension strengths 100 mg/5 ml and 200 mg/5 ml
-- 83236 azithromycin 209.6 mg/5 ml: EDA-18285 Zithromax, "40 mg of azithromycin per mL (200 mg for a 5 mL dose)"
-- 81878 metronidazole 125 mg/5 ml: EDA-20942 Entophar, "Metronidazole Benzoate 200 mg/5ml equivalent to 125 mg Metronidazole"

-- suspensions already marked liquid: concentration only
update public.dose_product_map m set concentration_mg_per_ml = v.c
  from (values (78825,50),(78827,50),(81235,100),(81236,100),(81237,100)) as v(id, c)
 where m.product_id = v.id;
-- 78825/78827 cefalexin: EDA-18444 Ceporex 250 mg/5 ml, "279.5 mg Cephalexin monohydrate equivalent to 250 mg Cephalexin"
-- 81235/81236/81237 amoxicillin 114.78 mg/ml: the same trihydrate factor as EDA-14662 (286/250); 114.78 / 1.1478 = 100

-- the two injection vials: route and form first, then the strength
update public.dose_product_map
   set route_class = 'injection',
       form_class = 'injection',
       strength_mg_per_unit = 500,
       form_note = concat_ws(' ', nullif(form_note, ''),
         'Route and form corrected to injection 2026-12-08: the row is a 524 mg azithromycin dihydrate vial for intravenous use and the catalogue carried it as an oral solid.')
 where product_id in (3412, 82349);
-- 3412/82349: EDA-142 Zithromax 500 mg for injection, "Each vial contains azithromycin dihydrate equivalent to 500 mg of azithromycin"

commit;

select count(*) filter (where strength_mg_per_unit is not null) as with_strength,
       count(*) filter (where concentration_mg_per_ml is not null) as with_conc,
       count(*) filter (where form_class = 'liquid') as liquids
  from public.dose_product_map
 where product_id in (4796,4797,6671,78802,79863,80797,80808,80809,80078,80702,59225,82077,83273,78825,78827,
       78517,79854,81235,81236,81237,83236,3412,82349,81849,81850,56304,57989,55578,57019,57755,58175,81346,
       81516,82030,56739,61772,81878,58744,83466,5686,82951,56352);
