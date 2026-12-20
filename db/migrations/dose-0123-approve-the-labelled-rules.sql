-- dose-0123: set the labelled rules approved. A pending -> approved change passes the two-source gate
-- and skips the edit reset, so this is the statement that should have ended the churn in dose-0121.
-- Nothing writes to either table after this one.

update public.dose_rule r
   set review_status = 'approved'
 where r.reviewed_by like '%wamid%'
   and r.id not in (331, 332, 333)
   and (select count(*) from public.dose_rule_source s where s.rule_id = r.id) >= 2;

select review_status, count(*) from public.dose_rule group by 1;
select count(*) as approval_rows from public.dose_ingredient_approval;
select count(*) as approved_rules_without_approval from public.dose_rule r
 where r.review_status = 'approved'
   and not exists (select 1 from public.dose_ingredient_approval a where a.ingredient_key = r.ingredient_key);
select id, ingredient_key, review_status from public.dose_rule where id in (334,335,384,385,386,387,217,270,314,316) order by id;
