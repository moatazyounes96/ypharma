-- dose-0120: repair of dose-0119.
--
-- Setting review_status in the same statement does not protect a rule when reviewed_by is the column
-- being written: the trigger flips it to pending anyway and deletes its ingredient's approval row.
-- dose-0119 took 31 more rules down and 27 more approval rows with them. Repairing here.
--
-- One correction that is not mine: 18 of the rules relabelled by dose-0119 carry a single source
-- document, so the two-document gate refuses to approve them. They stay pending and are reported,
-- not forced.
--
-- Rules 331, 332 and 333 stay pending: they are the ketoprofen prolonged-release rules suspended on
-- the owner's instruction earlier today.

update public.dose_rule r
   set review_status = 'approved'
 where r.reviewed_by like '%wamid%'
   and r.id not in (331, 332, 333)
   and (select count(*) from public.dose_rule_source s where s.rule_id = r.id) >= 2;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select r.ingredient_key,
       'Moataz Younes',
       now(),
       max(r.rules_version),
       'Restored 2026-12-08 12:58 EET: an agent write to reviewed_by on this ingredient''s rules deleted this row in error. The basis is the user''s own instruction, recorded on the rules as: ' || min(r.reviewed_by) || ' The basis is his instruction to decide and approve, not his line-by-line review of each rule.'
  from public.dose_rule r
 where r.review_status = 'approved'
   and not exists (select 1 from public.dose_ingredient_approval a where a.ingredient_key = r.ingredient_key)
 group by r.ingredient_key;

update public.dose_ingredient_approval a
   set note = a.note || ' Basis (2026-12-08 12:58 EET): his instruction to decide and approve the dose rules, not his line-by-line review of each rule.'
 where exists (select 1 from public.dose_rule r
                where r.ingredient_key = a.ingredient_key
                  and r.reviewed_by like '%not his line-by-line review%')
   and a.note not like '%not his line-by-line review%';

select review_status, count(*) from public.dose_rule group by 1;
select count(*) as approval_rows, count(distinct ingredient_key) as ingredients from public.dose_ingredient_approval;
select count(*) as approved_rules_without_approval from public.dose_rule r
 where r.review_status = 'approved'
   and not exists (select 1 from public.dose_ingredient_approval a where a.ingredient_key = r.ingredient_key);
