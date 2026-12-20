-- dose-0201: the eleven forms that were printing a dose for the wrong delivery route, plus four rows
-- main ruled on.
--
-- This one is a deliberate regression. All eleven compute a dose today and all eleven print nothing
-- after, because the molecules have no injection or rectal rule yet. They were printing an oral
-- mg/kg regimen for a vial or a suppository, which looks like an answer and is not one. Main's
-- ruling: correct them and report the drop as the drop it is. The rules that fill them back in are
-- the next piece of work, from the Egyptian leaflets.
begin;

-- Vials and ampoules stored as oral solids.
update public.dose_product_map set form_class = 'injection'
 where product_id in (78690, 79743, 79746, 79747, 81667, 78544, 80566, 79883, 80296)
   and form_class = 'solid' and route_class = 'injection';
-- 78690 Amoxicillin 500mg/vial; 79743/79746/79747 Amoxicillin 1000mg + Clavulanic acid 200mg/vial;
-- 81667 Clarithromycin 500mg/vial; 78544/80566 Famotidine 20mg/2 ml; 79883/80296 Fluconazole 2mg/ml.

-- A 100 mg/ml 5 ml vial stored as an oral liquid.
update public.dose_product_map set form_class = 'injection'
 where product_id = 4485 and form_class = 'liquid' and route_class = 'injection';
-- 4485 Levetiracetam 100mg/ml, each 5 ml vial 500 mg.

-- A suppository stored as an oral liquid.
update public.dose_product_map set form_class = 'rectal'
 where product_id = 82325 and form_class = 'liquid' and route_class = 'rectal';
-- 82325 Paracetamol 250mg/suppository.

-- Main's ruling: a film-coated tablet is a solid. rule_applies stays false; the switch-on is his.
update public.dose_product_map set form_class = 'solid'
 where product_id in (55336, 56808) and form_class is null;
-- 55336 Etoricoxib 30, 60, 90 or 120 mg/film-coated tablet; 56808 Etoricoxib 60mg/film-coated tablet.

-- Main's ruling: a ceftriaxone vial marked ophthalmic is wrong in this table whatever the catalogue
-- side is doing with the ceftriaxone ingredient rows. rule_applies stays false.
update public.dose_product_map set form_class = 'injection', route_class = 'injection'
 where product_id in (3701, 3706) and form_class = 'ophthalmic';
-- 3701 Ceftriaxone 1g/vial; 3706 Ceftriaxone sodium 1.193g/vial.

commit;

-- Verification: fifteen rows, none left on its old value.
select product_id, rule_key, rule_applies, route_class, form_class
  from public.dose_product_map
 where product_id in (78690,79743,79746,79747,81667,78544,80566,79883,80296,4485,82325,55336,56808,3701,3706)
 order by product_id;
