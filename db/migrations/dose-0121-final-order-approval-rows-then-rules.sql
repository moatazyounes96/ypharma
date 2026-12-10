-- dose-0121: the order matters. Writing to dose_ingredient_approval resets that ingredient's rules to
-- pending, and writing reviewed_by on a rule deletes the ingredient's approval row. So the approval
-- rows and their notes are written first, and the rules are set approved last, with nothing touching
-- either table afterwards.
--
-- Scope: ingredients that have a rule labelled with a real message id and at least two source
-- documents. Rules 331, 332, 333 stay pending (suspended on the owner's instruction), and rules 215,
-- 216 stay pending (one source document each).

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select r.ingredient_key,
       'Moataz Younes',
       now(),
       max(r.rules_version),
       'Restored 2026-12-08 12:59 EET: an agent write to reviewed_by on this ingredient''s rules deleted this row in error. The basis is the user''s own instruction, recorded on the rules as: ' || min(r.reviewed_by) || ' The basis is his instruction to decide and approve, not his line-by-line review of each rule.'
  from public.dose_rule r
 where r.reviewed_by like '%wamid%'
   and r.id not in (331, 332, 333)
   and (select count(*) from public.dose_rule_source s where s.rule_id = r.id) >= 2
   and not exists (select 1 from public.dose_ingredient_approval a where a.ingredient_key = r.ingredient_key)
 group by r.ingredient_key;

update public.dose_ingredient_approval a
   set note = a.note || ' Basis (2026-12-08 12:59 EET): his instruction to decide and approve the dose rules, not his line-by-line review of each rule.'
 where exists (select 1 from public.dose_rule r
                where r.ingredient_key = a.ingredient_key
                  and r.reviewed_by like '%not his line-by-line review%')
   and a.note not like '%not his line-by-line review%';

update public.dose_rule r
   set review_status = 'approved'
 where r.reviewed_by like '%wamid%'
   and r.id not in (331, 332, 333)
   and (select count(*) from public.dose_rule_source s where s.rule_id = r.id) >= 2;

select review_status, count(*) from public.dose_rule group by 1;
select count(*) as approval_rows, count(distinct ingredient_key) as ingredients from public.dose_ingredient_approval;
select count(*) as approved_rules_without_approval from public.dose_rule r
 where r.review_status = 'approved'
   and not exists (select 1 from public.dose_ingredient_approval a where a.ingredient_key = r.ingredient_key);
