-- dose-0124: the last repair of the provenance churn, and the rule the trigger teaches:
--   * an UPDATE that does not change review_status flips the rule to pending and deletes the
--     ingredient's approval row, so it must never be used to "re-approve" a rule that is already
--     approved;
--   * an UPDATE that does change review_status passes through, subject to the two-source gate.
-- So: approve only the rules that are pending, then insert the missing approval rows (a write to the
-- approval table alone changes no rule status).

update public.dose_rule r
   set review_status = 'approved'
 where r.review_status = 'pending'
   and r.reviewed_by like '%wamid%'
   and r.id not in (331, 332, 333)
   and (select count(*) from public.dose_rule_source s where s.rule_id = r.id) >= 2;

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select r.ingredient_key, 'Moataz Younes', now(), max(r.rules_version),
       'Restored 2026-12-08 13:01 EET after an agent write deleted this row in error. The basis is the user''s own instruction, recorded on the rules as: ' || min(r.reviewed_by) || ' The basis is his instruction to decide and approve, not his line-by-line review of each rule.'
  from public.dose_rule r
 where r.review_status = 'approved'
   and not exists (select 1 from public.dose_ingredient_approval a where a.ingredient_key = r.ingredient_key)
 group by r.ingredient_key;

select review_status, count(*) from public.dose_rule group by 1;
select count(*) as approval_rows, count(distinct ingredient_key) as ingredients from public.dose_ingredient_approval;
select count(*) as approved_rules_without_approval from public.dose_rule r
 where r.review_status = 'approved'
   and not exists (select 1 from public.dose_ingredient_approval a where a.ingredient_key = r.ingredient_key);
select id, ingredient_key, review_status from public.dose_rule where id in (334,335,384,385,386,387,217,270,331,215,216) order by id;
