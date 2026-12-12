-- dose-0268: the app's public key could write, and truncate, the dose tables.
--
-- Found while verifying an unrelated script: a POST with the app's public (anon) key reached Postgres and was
-- rejected only by a primary-key conflict, not by a permission check. The cause is that row level security was
-- off on every dose table and the public role held SELECT, INSERT, UPDATE, DELETE and TRUNCATE on all of them
-- and on the public views. The key ships inside the app, so anyone holding the app could rewrite a dose,
-- re-approve an ingredient, or empty the rule table. The app only ever reads.
--
-- This closes the write path on the dose data only. It does not touch the catalogue or interaction objects
-- (interaction_pair, product_ingredients, meta): those are a separate question with a separate blast radius.
--
-- Reads are unchanged: the three public views the app calls are owned by postgres and read the base tables as
-- their owner, so they bypass the new row level security, and their SELECT grants are left exactly as they were.
begin;

alter table public.dose_rule                enable row level security;
alter table public.dose_rule_source         enable row level security;
alter table public.dose_ingredient_approval enable row level security;
alter table public.dose_product_map         enable row level security;
alter table public.dose_rule_alias          enable row level security;

revoke insert, update, delete, truncate on
    public.dose_rule,
    public.dose_rule_source,
    public.dose_ingredient_approval,
    public.dose_product_map,
    public.dose_rule_alias,
    public.dose_rule_public,
    public.dose_product_public,
    public.dose_approval_public,
    public.dose_calc_status,
    public.dose_excipient_audit
  from anon, authenticated, public;

commit;

select c.relname, c.relrowsecurity as rls_on,
       (select string_agg(distinct g.privilege_type, ',' order by g.privilege_type)
          from information_schema.role_table_grants g
         where g.table_schema='public' and g.table_name=c.relname and g.grantee='anon'
           and g.privilege_type in ('INSERT','UPDATE','DELETE','TRUNCATE')) as anon_writes_left,
       (select string_agg(distinct g.privilege_type, ',' order by g.privilege_type)
          from information_schema.role_table_grants g
         where g.table_schema='public' and g.table_name=c.relname and g.grantee='anon'
           and g.privilege_type='SELECT') as anon_select
from pg_class c join pg_namespace n on n.oid=c.relnamespace
where n.nspname='public' and c.relname in ('dose_rule','dose_rule_source','dose_ingredient_approval','dose_product_map','dose_rule_alias','dose_rule_public','dose_product_public','dose_approval_public','dose_calc_status','dose_excipient_audit')
order by 1;
