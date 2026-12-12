-- dose-0330: remove the 22 profile rows from dose-0329 whose strength no rule for the key names.
--
-- 10 were reversed on main's instruction of 2026-12-09 11:47: single-ingredient keys whose unit_strength_mg differs
-- from the product's own strength. 12 more failed the same test on the combination rows, where the rule names the
-- tablet in words rather than in unit_strength_mg: metformin 400, 800 and 850 tablets under the glibenclamide and
-- sitagliptin keys, sitagliptin 100 tablets, dapagliflozin 2.5 tablets, and three rows written with no strength at all
-- (Omegliptinase XR, Sitagliform, Lipocomb). Printing rule 402's "one tablet (metformin 500 with glibenclamide 2.5)"
-- against an 850/5 tablet would be a wrong tablet count, which is the failure the gate exists to prevent.
--
-- Each removal is logged in ops.field_change with its rule key and strength. Idempotent: the log insert only fires for
-- rows that still exist, and the delete is keyed by product_id.
begin;
create temp table bad on commit drop as
select pp.product_id, pp.rule_key, pp.strength_mg_per_unit, pp.strength_ratio
from clinical.product_dose_profile pp
where pp.product_id in (
  '143ffc09-1ba4-429f-afe1-724d09906217',
  '2eee3180-dccb-4b9a-aca0-793132bfd3f3',
  '4c3edbc8-37f8-47db-8205-8c092af9b0b7',
  '5ad3d1eb-395f-4938-8b72-d3591be21c50',
  '82281d23-53b7-4d19-9dfa-23017da870f3',
  '826d3e7a-2c68-4b3b-870f-5a9ede4f05e7',
  '8ab6b591-81c1-4208-86f5-83247ef3a62b',
  'be7161de-3194-49cf-a95e-0c66e9d86f8b',
  'd91d45e2-6400-4afe-9d36-9aaa8be0fd73',
  'ddb8ccaa-cfdd-4d98-a386-742f78c989ea',
  '0a3ba450-18e1-4409-bf74-1a3c11b5d6cc',
  '221ce2cb-0e75-45de-bcf4-9f33f79998b4',
  '3a5d894f-b309-454e-8d93-8de71a8c00e0',
  '5a1cc60d-95b1-446e-b6d7-0edf851c9212',
  '9943c3f6-3503-4fc3-9ece-07288a077856',
  '9f4ce23f-b1be-4af8-94f1-3b40386da0b6',
  'adf916a3-656a-4ba9-9463-069d052a2a26',
  'af6bd9f7-ed8f-4a1e-9a1e-7f63b8962238',
  'b3a249e7-1f07-471b-98cf-b243344eef06',
  'c09a8ce4-5ab0-4871-b769-32f2222d60aa',
  'c6487ad1-f516-4b32-9f86-65176abc449b',
  'da43b944-24ff-4260-ac33-c6cd5c35583d'
);
insert into ops.field_change (actor, table_name, product_id, field, old_value, new_value, action, changed_at)
select 'dose-task','clinical.product_dose_profile', b.product_id, 'profile row',
       'rule_key='||b.rule_key||' strength='||coalesce(b.strength_mg_per_unit::text,'-')||' ratio='||coalesce(b.strength_ratio,'-'),
       'removed', 'reversal: strength not named by any rule for the key', now()
from bad b
where not exists (select 1 from ops.field_change f
                  where f.product_id=b.product_id
                    and f.table_name='clinical.product_dose_profile'
                    and f.new_value='removed');
delete from clinical.product_dose_profile p using bad b where p.product_id = b.product_id;
commit;
