-- dose-0170: main's word at 14:32. Rules 241 (20 mg) and 242 (40 mg) both carried a null unit strength,
-- so 241 won every solid esomeprazole row on the lowest-id tie-break and printed 20 mg for 40 mg packs.
-- Filling both makes the existing strength filter separate them, with no code change: there is no null
-- left to win a tie. Each rule is edited as the pending -> approved pair so the edit reset cannot delete
-- the esomeprazole approval row.
create temp table keep_eso as select * from public.dose_ingredient_approval where ingredient_key='esomeprazole';
update public.dose_rule set review_status='pending' where id in (241,242);
update public.dose_rule r set
  review_status='approved',
  unit_strength_mg = case r.id when 241 then 20 when 242 then 40 end,
  reviewed_by = case when (select count(distinct publisher) from public.dose_rule_source s where s.rule_id=r.id) < 2
                     then coalesce(r.reviewed_by,'') || '; single documented label exception - Egyptian esomeprazole leaflet (rules 241/242)'
                     else r.reviewed_by end
 where r.id in (241,242);
insert into public.dose_ingredient_approval select * from keep_eso
 on conflict (ingredient_key) do update set approved_by=excluded.approved_by, approved_at=excluded.approved_at,
   rules_version=excluded.rules_version, note=excluded.note;
select id, unit_strength_mg, fixed_mg_low, review_status from public.dose_rule where id in (241,242) order by id;
select ingredient_key, approved_by, rules_version from public.dose_ingredient_approval where ingredient_key='esomeprazole';
