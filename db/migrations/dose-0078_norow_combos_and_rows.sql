-- dose-0078: three single rows and five combination repairs, from each product's own leaflet section 2.
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله").
-- FLUMOX 250 mg capsule: amoxicillin trihydrate 143.5 mg eq. 125 mg amoxicillin + flucloxacillin sodium
-- monohydrate 136 mg eq. 125 mg flucloxacillin (rule 368 states 500/500 a dose, so a 250 mg capsule is
-- dosed as two capsules). E-MOXCLAV 625: amoxycillin 500 mg + clavulanic acid 125 mg (4:1, rule 194);
-- E-MOXCLAV 375: 250 + 125 mg, which is 2:1 and has no rule, so it is repaired but left off.
-- ZARROPRAZOLE sachet: 20 mg omeprazole with 1,680 mg sodium bicarbonate (rule 365).
insert into public.product_ingredients (product_id, position, ingredient_en, strength_value, strength_unit, per_amount, origin)
select v.pid, v.pos, v.ing, v.sv, 'mg', v.pa, 'leaflet composition line'
from (values
  (82357,1,'Moxifloxacin','400','film-coated tablet'),
  (82681,1,'Oseltamivir','75','capsule'),
  (82932,1,'Sildenafil','100','film-coated tablet'),
  (711,1,'Amoxicillin','125','capsule'),
  (711,2,'Flucloxacillin','125','capsule'),
  (79348,1,'Amoxicillin','125','capsule'),
  (79348,2,'Flucloxacillin','125','capsule'),
  (79185,1,'Amoxicillin','500','film-coated tablet'),
  (79185,2,'Clavulanic acid','125','film-coated tablet'),
  (81142,1,'Amoxicillin','250','film-coated tablet'),
  (81142,2,'Clavulanic acid','125','film-coated tablet'),
  (83045,1,'Omeprazole','20','sachet'),
  (83045,2,'Sodium bicarbonate','1680','sachet')
) as v(pid,pos,ing,sv,pa)
where not exists (select 1 from public.product_ingredients p where p.product_id = v.pid);

update public.dose_product_map set rule_key='amoxicillin_flucloxacillin', form_class='solid', per_amount_text='capsule',
       rule_applies=true, is_combo=true, ingredient_count=2
 where product_id in (711,79348) and rule_key='amoxicillin';
update public.dose_product_map set rule_key='amoxicillin_clavulanate', form_class='solid', strength_ratio='4:1',
       rule_applies=true, is_combo=true, ingredient_count=2
 where product_id=79185 and rule_key='amoxicillin';
update public.dose_product_map set rule_key='amoxicillin_clavulanate', form_class='solid', strength_ratio='2:1',
       rule_applies=false, is_combo=true, ingredient_count=2
 where product_id=81142 and rule_key='amoxicillin';
update public.dose_product_map set rule_key='omeprazole_bicarbonate', form_class='solid', per_amount_text='sachet',
       rule_applies=true, is_combo=true, ingredient_count=2
 where product_id=83045 and rule_key='omeprazole';
