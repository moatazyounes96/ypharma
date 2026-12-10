-- dose-0200: nine form corrections and ten route corrections where the catalogue composition line settles them.
--
-- Every one of these is dose-neutral and I checked it before writing: all nine print nothing today
-- and print nothing after. Six have rule_applies = false, so the flag keeps them dark whatever the
-- form says; the other three are paracetamol suppositories whose stored form is "solid", which the
-- unit-strength gate keeps dark today only because no 120 mg or 250 mg tablet rule exists. That is
-- one rule away from printing an oral tablet dose for a suppository, which is why they are in here.
--
-- Nothing else is touched: no rule, no approval row, no rule_applies flag.
begin;

-- A vial is an injection, not an eye preparation.
update public.dose_product_map set form_class = 'injection'
 where product_id = 82348 and form_class = 'ophthalmic';   -- Azithromycin dihydrate 524mg/vial

-- A capsule is a solid, not a topical.
update public.dose_product_map set form_class = 'solid'
 where product_id in (82763, 81452, 82376, 82377, 82276)
   and form_class in ('topical', 'ophthalmic');
   -- 82763 Cefdinir 300mg/capsule; 81452 Cefixime trihydrate 400mg/capsule;
   -- 82376 and 82377 chlorzoxazone 250mg + paracetamol 300mg hard gelatin capsule;
   -- 82276 Prednisolone 5mg/tablet

-- A tablet is a solid, not a topical.
update public.dose_product_map set form_class = 'solid'
 where product_id = 79324 and form_class = 'topical';      -- Ibuprofen 600mg/tablet

-- A suppository is rectal, not a solid.
update public.dose_product_map set form_class = 'rectal'
 where product_id in (78843, 82326) and form_class = 'solid';
   -- Paracetamol 120mg/suppository; Paracetamol 250mg/suppository

-- The same rows' routes, where the composition line settles them too. Route is never read by the
-- app, so these change no dose; they stop the map saying a vial is taken by mouth.
update public.dose_product_map set route_class = 'injection'
 where product_id = 82348 and form_class = 'injection' and route_class = 'oral';
update public.dose_product_map set route_class = 'oral'
 where product_id in (79324, 82376, 82377) and form_class = 'solid' and route_class = 'other';

-- Six rows where the form was already right and only the route was wrong: the composition line
-- says "vaginal cream" and "vaginal tablet", so the route follows it.
update public.dose_product_map set route_class = 'vaginal'
 where product_id in (2235, 2400, 5493, 54683, 54730, 5665) and route_class in ('topical', 'injection');

commit;

-- Verification: nine rows moved, none left on its old form.
select product_id, rule_key, rule_applies, form_class
  from public.dose_product_map
 where product_id in (82348, 82763, 81452, 82376, 82377, 82276, 79324, 78843, 82326)
 order by product_id;
