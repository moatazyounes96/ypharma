-- dose-0077: ingredient rows for seventeen more products that had none, each from its own leaflet's section 2.
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله").
-- Notes on the two that needed reading twice: VONZASYANCE 20 mg states vonoprazan fumarate 26.72 mg twice as
-- "(Equivalent to Vonoprazan 10 mg)", which is a copy error from the 10 mg line; 26.72 mg of the fumarate is
-- 20 mg vonoprazan, the same arithmetic ACTI's leaflet states. QUITCOOL 400 mg is quetiapine fumarate 461 mg
-- equivalent to 400 mg quetiapine.
insert into public.product_ingredients (product_id, position, ingredient_en, strength_value, strength_unit, per_amount, origin)
select v.pid, v.pos, v.ing, v.sv, 'mg', v.pa, 'leaflet composition line'
from (values
  (59496,1,'Vonoprazan','20','tablet'),
  (79038,1,'Vonoprazan','20','tablet'),
  (62025,1,'Quetiapine','400','extended-release tablet'),
  (59926,1,'Metformin hydrochloride','1000','extended-release tablet'),
  (59927,1,'Metformin hydrochloride','750','extended-release tablet'),
  (59928,1,'Metformin hydrochloride','500','extended-release tablet'),
  (60135,1,'Ibuprofen','600','film-coated tablet'),
  (79545,1,'Ibuprofen','200','tablet'),
  (81501,1,'Ibuprofen','200','tablet'),
  (61984,1,'Gabapentin','300','capsule'),
  (81165,1,'Gabapentin','600','film-coated tablet'),
  (83357,1,'Gabapentin','100','capsule'),
  (83358,1,'Gabapentin','300','capsule'),
  (83359,1,'Gabapentin','400','capsule'),
  (81686,1,'Montelukast','5','chewable tablet'),
  (82280,1,'Pregabalin','50','capsule'),
  (82281,1,'Pregabalin','75','capsule')
) as v(pid,pos,ing,sv,pa)
where not exists (select 1 from public.product_ingredients p where p.product_id = v.pid);

update public.dose_product_map set per_amount_text='capsule' where product_id=61984 and per_amount_text='tablet';
