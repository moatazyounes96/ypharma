-- dose-0066: ingredient rows added for ten products that had no ingredient row, from the leaflet composition line.
-- Six newly calculating (3,367 -> 3,373).
--
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله"). Backup taken before any write.
-- Each insert guarded on the product having no row; logged in dose-ingredient-row-changes-2026-12-08.csv.
-- Not switched on (catalogue form still wrong): 541 Abimol (syrup, catalogue says rectal), 57857 and 58721 Cetal
-- (IV paracetamol, catalogue says oral liquid), 3547 Adwiflam (ER capsule, catalogue says liquid).

insert into public.product_ingredients (product_id, position, ingredient_en, strength_value, strength_unit, per_amount, origin)
select v.pid, 1, v.n, v.sv, 'mg', v.per, 'leaflet composition line'
from (values (541,'Paracetamol','150','5 ml'),(55876,'Ketoprofen','5','5 ml'),(57857,'Paracetamol','10','ml'),
 (58721,'Paracetamol','10','ml'),(59950,'Ciprofloxacin','2','ml'),(62009,'Aripiprazole','1','ml'),
 (62010,'Aripiprazole','1','ml'),(62012,'Aripiprazole','1','ml'),(78828,'Ondansetron','4','5 ml'),
 (3547,'Diclofenac potassium','50','capsule')) as v(pid,n,sv,per)
where not exists (select 1 from public.product_ingredients p where p.product_id = v.pid);

update public.dose_product_map set rule_applies = true
 where product_id in (55876, 59950, 62009, 62010, 62012, 78828) and rule_applies = false;
