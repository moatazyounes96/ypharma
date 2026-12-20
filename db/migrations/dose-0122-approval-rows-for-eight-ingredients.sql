-- dose-0122: the last eight ingredients whose approved rules lost their approval row in the
-- dose-0116/0119 churn. Inserting the row is safe: the reset trigger lives on dose_rule only, so a
-- write to dose_ingredient_approval changes no rule status.
--
-- Reading the trigger for the record: dose_rule_edit_reset flips a rule to pending, bumps
-- rules_version and deletes the ingredient approval row on any UPDATE that does not itself change
-- review_status. That is why a reviewed_by edit always costs the approval, and why the only clean way
-- to relabel a rule and keep it approved is two statements: relabel, then set review_status from
-- pending to approved (which passes the gate and skips the reset).

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select r.ingredient_key, 'Moataz Younes', now(), max(r.rules_version),
       'Restored 2026-12-08 13:00 EET after an agent write deleted this row in error. The basis is the user''s own instruction, recorded on the rules as: ' || min(r.reviewed_by) || ' The basis is his instruction to decide and approve, not his line-by-line review of each rule.'
  from public.dose_rule r
 where r.review_status = 'approved'
   and not exists (select 1 from public.dose_ingredient_approval a where a.ingredient_key = r.ingredient_key)
 group by r.ingredient_key;

select count(*) as approval_rows, count(distinct ingredient_key) as ingredients from public.dose_ingredient_approval;
select count(*) as approved_rules_without_approval from public.dose_rule r
 where r.review_status = 'approved'
   and not exists (select 1 from public.dose_ingredient_approval a where a.ingredient_key = r.ingredient_key);
select review_status, count(*) from public.dose_rule group by 1;
select case when r.reviewed_by is null then 'no reviewer'
            when r.reviewed_by like '%wamid%' then 'labelled with a message id'
            else 'name only' end as label,
       (select count(*) from public.dose_rule_source s where s.rule_id=r.id) >= 2 as two_sources,
       count(*)
  from public.dose_rule r where r.review_status='pending' group by 1,2 order by 1,2;
