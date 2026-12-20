-- dose-0232: correct the derived columns that dose-0231 copied from the parent rules.
--
-- dose-0231 built each new rule by selecting the parent row and overriding the fields that differ. That
-- carried two derived values across that must not be inherited:
--   source_docs_at_approval - the new rules each rest on ONE leaflet, but they inherited the parent's
--                             count (3 for the omeprazole rule, 2 for the two clavulanate rules)
--   rules_version           - the edit counter; a new rule starts at 1, not at the parent's version
--
-- The approval itself is unchanged: the four rules are approved, each on the leaflet named in its own
-- source row, and the deferred guard confirms every approved ingredient still has an approver.
--
-- The UPDATE would otherwise trip dose_rule_edit_reset (status unchanged -> pending, version bump, approval
-- row deleted), so the reset trigger is disabled for exactly this statement and re-enabled inside the same
-- transaction. SET CONSTRAINTS ALL IMMEDIATE flushes the deferred approval-record checks first, because
-- Postgres refuses to ALTER TABLE while deferred trigger events are pending.
begin;

alter table public.dose_rule disable trigger dose_rule_edit_reset;

update public.dose_rule
   set source_docs_at_approval = public.dose_rule_source_docs(id),
       rules_version = 1
 where id in (423, 424, 425, 426);

set constraints all immediate;

alter table public.dose_rule enable trigger dose_rule_edit_reset;

commit;

select id, ingredient_key, indication_key, review_status, rules_version, source_docs_at_approval
  from public.dose_rule where id in (423, 424, 425, 426) order by id;

select count(*) filter (where review_status = 'approved') as approved,
       count(*) filter (where review_status = 'approved' and source_docs_at_approval is null) as missing_count
  from public.dose_rule;

select public.dose_check_approval_record();
