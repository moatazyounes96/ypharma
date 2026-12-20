-- dose-0379: clear the stale rule_applies=false flag where the card actually applies.
--
-- api.product_dose reads the profile and the rule, and for these products it returns applies=true
-- while the stored profile row still says rule_applies=false. The flag is what my own coverage
-- counts read, so a stale false understates coverage and sends people looking for a defect that is
-- not there.
--
-- Only rows where api.product_dose itself says applies=true are touched, so this cannot turn a
-- card on or off: it aligns the stored flag with what the read path already answers. No clinical
-- field, no strength, no rule and nothing in the catalogue is touched.

begin;

select count(*) as flagged_false_before from clinical.product_dose_profile where rule_applies is false;

create temp table before_flags on commit drop as
  select product_id, (api.product_dose(product_id)->>'applies') as applied_before
    from clinical.product_dose_profile;

update clinical.product_dose_profile pf
   set rule_applies = true
 where pf.rule_applies is false
   and (api.product_dose(pf.product_id)->>'applies') = 'true';

-- the read path must answer exactly what it answered before for every product
do $$
declare n int;
begin
  select count(*) into n
    from before_flags b join clinical.product_dose_profile pf on pf.product_id = b.product_id
   where (api.product_dose(pf.product_id)->>'applies') is distinct from b.applied_before;
  if n <> 0 then raise exception 'dose-0379 changed the read path for % products', n; end if;
end $$;

commit;

select count(*) as flagged_false_after from clinical.product_dose_profile where rule_applies is false;
select count(*) as applying_now from clinical.product_dose_profile where rule_applies;
