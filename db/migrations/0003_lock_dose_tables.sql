-- 0003: make the dose tables read-only for the app's anon role.
--
-- DO NOT RUN THIS YET. It needs one decision first: if the admin platform writes dose rules,
-- sources, approvals or product mappings through the anon key (which is how the dose work has been
-- written so far), every one of those writes stops the moment this file runs. Decide where the
-- admin write path lives, then run it. Reads are untouched, so the app keeps working either way.
--
-- Idempotent: revoking a privilege that is already revoked is a no-op.
--
-- After this runs, a dose change is made by a role with write access (service role or the console)
-- and lands in this folder as the next numbered migration in the same session.

begin;

revoke insert, update, delete on public.dose_rule              from anon;
revoke insert, update, delete on public.dose_rule_source       from anon;
revoke insert, update, delete on public.dose_ingredient_approval from anon;
revoke insert, update, delete on public.dose_product_map       from anon;

-- the app only ever reads these views; nothing should be able to write through them
revoke insert, update, delete on public.dose_rule_public       from anon;
revoke insert, update, delete on public.dose_approval_public   from anon;
revoke insert, update, delete on public.dose_product_public    from anon;

-- The sequences are only needed by a writer. Usage and select alone are not enough: setval needs
-- update, so update goes too, for anon and authenticated, on all three sequences.
do $$
declare s text;
begin
  s := pg_get_serial_sequence('public.dose_rule','id');
  if s is not null then execute format('revoke usage, select, update on sequence %s from anon, authenticated', s); end if;
  s := pg_get_serial_sequence('public.dose_rule_source','id');
  if s is not null then execute format('revoke usage, select, update on sequence %s from anon, authenticated', s); end if;
  s := pg_get_serial_sequence('public.interaction_pair','id');
  if s is not null then execute format('revoke usage, select, update on sequence %s from anon, authenticated', s); end if;
end $$;

commit;

-- Verification: every row should read false. Any true means the app's key can still write that table.
select 'dose_rule' as table_name,
       has_table_privilege('anon','public.dose_rule','INSERT') as anon_insert,
       has_table_privilege('anon','public.dose_rule','UPDATE') as anon_update,
       has_table_privilege('anon','public.dose_rule','DELETE') as anon_delete,
       has_table_privilege('anon','public.dose_rule','SELECT') as anon_select
union all select 'dose_rule_source',
       has_table_privilege('anon','public.dose_rule_source','INSERT'),
       has_table_privilege('anon','public.dose_rule_source','UPDATE'),
       has_table_privilege('anon','public.dose_rule_source','DELETE'),
       has_table_privilege('anon','public.dose_rule_source','SELECT')
union all select 'dose_ingredient_approval',
       has_table_privilege('anon','public.dose_ingredient_approval','INSERT'),
       has_table_privilege('anon','public.dose_ingredient_approval','UPDATE'),
       has_table_privilege('anon','public.dose_ingredient_approval','DELETE'),
       has_table_privilege('anon','public.dose_ingredient_approval','SELECT')
union all select 'dose_product_map',
       has_table_privilege('anon','public.dose_product_map','INSERT'),
       has_table_privilege('anon','public.dose_product_map','UPDATE'),
       has_table_privilege('anon','public.dose_product_map','DELETE'),
       has_table_privilege('anon','public.dose_product_map','SELECT');

-- Defence in depth, after the revoke: row-level policies that name anon as a writer are still there.
-- List them, then drop the ones that only exist to allow writes. Left commented because the policy
-- names are not in this repository.
--   select schemaname, tablename, policyname, cmd, roles from pg_policies
--    where tablename like 'dose%' order by tablename, policyname;
