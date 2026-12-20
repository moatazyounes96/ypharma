-- dose-0076: ingredient rows for twelve products that had none, each from its own leaflet's section 2.
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله").
-- Leaflet statements: SUPRAX 400 mg capsule 447.6 mg cefixime trihydrate eq. 400 mg cefixime;
-- LIPITOR 10/20 mg atorvastatin; ARIPIPREX 10/30 mg aripiprazole; INLETAIR 10 mg and MONTELAIR 4 mg
-- chewable montelukast; REPATOXABAN 15/20 mg rivaroxaban; PHAROFEN 25 mg diclofenac sodium;
-- FUTAPAN 20/40 mg pantoprazole as sodium sesquihydrate 22.5/45.1 mg.
insert into public.product_ingredients (product_id, position, ingredient_en, strength_value, strength_unit, per_amount, origin)
select v.pid, v.pos, v.ing, v.sv, 'mg', v.pa, 'leaflet composition line'
from (values
  (533,1,'Cefixime','400','capsule'),
  (1546,1,'Atorvastatin','10','tablet'),
  (81722,1,'Atorvastatin','20','tablet'),
  (2669,1,'Aripiprazole','10','tablet'),
  (2621,1,'Aripiprazole','30','tablet'),
  (3290,1,'Montelukast','10','tablet'),
  (3977,1,'Montelukast','4','chewable tablet'),
  (56405,1,'Rivaroxaban','20','tablet'),
  (56406,1,'Rivaroxaban','15','tablet'),
  (56470,1,'Diclofenac sodium','25','tablet'),
  (58293,1,'Pantoprazole','20','enteric-coated tablet'),
  (61761,1,'Pantoprazole','40','enteric-coated tablet')
) as v(pid,pos,ing,sv,pa)
where not exists (select 1 from public.product_ingredients p where p.product_id = v.pid);

update public.dose_product_map set per_amount_text='capsule' where product_id=533 and per_amount_text='tablet';
