-- dose-0163: the rows that packed two molecules into one ingredient row are split, and the one that
-- was computing comes off first. Nothing comes back on: no combination rule exists for
-- metformin + sitagliptin, metformin + glibenclamide or ipratropium + salbutamol.
-- Held, not split: the ten metformin rows whose text does not name the second molecule
-- ("metformin HCl 5/500mg", "Metformin hydrochloride 5/1000mg": 81030, 81031, 81032, 81033,
-- 81146, 81147, 83129, 83130, 83131, 83132) and the two whose second molecule is the word
-- "Nebuliser" (57415, 57416).
update public.dose_product_map set rule_applies = false,
  form_note = coalesce(nullif(form_note,'') || ' | ', '') ||
   'Switched off 2026-12-08: this is a metformin + glibenclamide tablet and it was printing the metformin-only dose. No combination rule exists for it.'
 where product_id = 80523;

with v(pid, m1, s1, u1, m2, s2, u2) as (values
  (78908,'Sitagliptin','50','mg','Metformin hydrochloride','500','mg'),
  (79422,'Sitagliptin','50','mg','Metformin hydrochloride','500','mg'),
  (81381,'Sitagliptin','50','mg','Metformin hydrochloride','500','mg'),
  (80523,'Glibenclamide','5','mg','Metformin hydrochloride','500','mg'),
  (1871,'Ipratropium bromide','500','mcg','Salbutamol sulfate','2.5','mg'),
  (54636,'Ipratropium bromide','500','mcg','Salbutamol sulfate','2.5','mg'),
  (55970,'Ipratropium bromide monohydrate','208.8','mcg','Salbutamol sulfate','1.2','mg'),
  (56170,'Ipratropium bromide monohydrate','0.5','mg','Salbutamol sulfate','2.5','mg'),
  (56612,'Salbutamol sulfate','3','mg','Ipratropium bromide','0.5','mg'),
  (57414,'Ipratropium bromide monohydrate','500','mcg','Salbutamol sulfate','2.5','mg'),
  (58420,'Ipratropium bromide monohydrate','0.5218','mg','Salbutamol sulfate','3','mg'),
  (83103,'Ipratropium bromide monohydrate','500','mcg','Salbutamol sulfate','2.5','mg'))
update public.product_ingredients p set ingredient_en=v.m1, strength_value=v.s1, strength_unit=v.u1,
  origin='split 2026-12-08 from one row that held two molecules'
 from v where p.product_id=v.pid and p.position=1;

with v(pid, m1, s1, u1, m2, s2, u2) as (values
  (78908,'Sitagliptin','50','mg','Metformin hydrochloride','500','mg'),
  (79422,'Sitagliptin','50','mg','Metformin hydrochloride','500','mg'),
  (81381,'Sitagliptin','50','mg','Metformin hydrochloride','500','mg'),
  (80523,'Glibenclamide','5','mg','Metformin hydrochloride','500','mg'),
  (1871,'Ipratropium bromide','500','mcg','Salbutamol sulfate','2.5','mg'),
  (54636,'Ipratropium bromide','500','mcg','Salbutamol sulfate','2.5','mg'),
  (55970,'Ipratropium bromide monohydrate','208.8','mcg','Salbutamol sulfate','1.2','mg'),
  (56170,'Ipratropium bromide monohydrate','0.5','mg','Salbutamol sulfate','2.5','mg'),
  (56612,'Salbutamol sulfate','3','mg','Ipratropium bromide','0.5','mg'),
  (57414,'Ipratropium bromide monohydrate','500','mcg','Salbutamol sulfate','2.5','mg'),
  (58420,'Ipratropium bromide monohydrate','0.5218','mg','Salbutamol sulfate','3','mg'),
  (83103,'Ipratropium bromide monohydrate','500','mcg','Salbutamol sulfate','2.5','mg'))
insert into public.product_ingredients (product_id, position, ingredient_en, strength_value, strength_unit, origin)
 select v.pid, 2, v.m2, v.s2, v.u2, 'split 2026-12-08 from one row that held two molecules' from v
 where not exists (select 1 from public.product_ingredients q where q.product_id=v.pid and q.position=2);

update public.dose_product_map m set ingredient_count = i.n, is_combo = (i.n > 1),
  form_note = coalesce(nullif(m.form_note,'') || ' | ', '') ||
   'Ingredient rows split 2026-12-08: the second molecule had no row of its own. Stays off until a combination rule exists for it.'
  from (select product_id, count(*)::int n from public.product_ingredients group by 1) i
 where i.product_id = m.product_id
   and m.product_id in (78908,79422,81381,80523,1871,54636,55970,56170,56612,57414,58420,83103);
select m.product_id, m.rule_key, m.rule_applies, m.ingredient_count, m.is_combo,
       (select string_agg(coalesce(p.ingredient_en,'')||' '||coalesce(p.strength_value,'')||coalesce(p.strength_unit,''),' + ' order by p.position) from public.product_ingredients p where p.product_id=m.product_id) rows_now
  from public.dose_product_map m where m.product_id in (78908,79422,81381,80523,1871,54636,55970,56170,56612,57414,58420,83103) order by m.product_id;
