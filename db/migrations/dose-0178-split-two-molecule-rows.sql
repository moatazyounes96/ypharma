-- dose-0178: main's item 1, first tranche. These rows packed two molecules into one ingredient row;
-- the build agent's composition line names both, relayed by main at 14:34 with the strengths, so each
-- row is split into its two molecules. They stay off: no combination rule exists for any of these pairs
-- yet, and the combination rules are queue work. Held for exact figures: 79183 (Moxclav 1 g),
-- 81306 and 81307 (Flumox), 82637 (Sudoflucet, three molecules), 59097 (no ingredient rows visible here).
create temp table split_rows(pid int, pos int, mol text, sv numeric);
insert into split_rows values
 (81030,1,'Dapagliflozin',10),(81030,2,'Metformin hydrochloride',1000),
 (81031,1,'Dapagliflozin',10),(81031,2,'Metformin hydrochloride',500),
 (81032,1,'Dapagliflozin',5),(81032,2,'Metformin hydrochloride',1000),
 (81033,1,'Dapagliflozin',5),(81033,2,'Metformin hydrochloride',500),
 (81146,1,'Empagliflozin',12.5),(81146,2,'Metformin hydrochloride',500),
 (81147,1,'Empagliflozin',5),(81147,2,'Metformin hydrochloride',500),
 (83129,1,'Empagliflozin',12.5),(83129,2,'Metformin hydrochloride',1000),
 (83130,1,'Empagliflozin',5),(83130,2,'Metformin hydrochloride',1000),
 (83131,1,'Empagliflozin',10),(83131,2,'Metformin hydrochloride',1000),
 (83132,1,'Empagliflozin',25),(83132,2,'Metformin hydrochloride',1000),
 (80939,1,'Amoxicillin',125),(80939,2,'Flucloxacillin',125),
 (80940,1,'Amoxicillin',250),(80940,2,'Flucloxacillin',250);
delete from public.product_ingredients where product_id in (select distinct pid from split_rows);
insert into public.product_ingredients (product_id, position, ingredient_en, strength_value, strength_unit, origin)
select pid, pos, mol, sv, 'mg', 'split from the composition line that named both molecules (build agent composition relayed by main 2026-12-08 14:34)'
  from split_rows;
update public.dose_product_map m set ingredient_count = (select count(*) from public.product_ingredients i where i.product_id=m.product_id),
  is_combo = (select count(*) from public.product_ingredients i where i.product_id=m.product_id) > 1
 where m.product_id in (select distinct pid from split_rows);
select m.product_id, m.is_combo, m.ingredient_count, m.rule_applies, string_agg(i.ingredient_en||' '||i.strength_value::text||'mg',' + ' order by i.position) comp
 from public.dose_product_map m join public.product_ingredients i on i.product_id=m.product_id
 where m.product_id in (select distinct pid from split_rows) group by 1,2,3,4 order by 1;
