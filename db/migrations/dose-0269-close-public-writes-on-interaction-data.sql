-- dose-0269: the same public-write hole on the interaction and catalogue-support tables.
--
-- Found in the same survey as dose-0268. The app's public key held SELECT, INSERT, UPDATE, DELETE, TRUNCATE,
-- REFERENCES and TRIGGER on interaction_pair, product_ingredients and meta. interaction_pair is the interactions
-- page's own data, so a write there could flip a recorded interaction to safe or delete it - worse than a wrong
-- dose, because the screen would then say nothing is recorded.
--
-- The app reads interactions only through the SECURITY DEFINER function public.product_interactions_for, which is
-- owned by postgres and therefore bypasses row level security, and it does not touch interaction_pair,
-- product_ingredients or meta directly. Reads are unchanged; SELECT grants are left exactly as they were.
--
-- Also closes the loose end left on the dose tables by dose-0268: REFERENCES and TRIGGER come off, so the public
-- role holds nothing but SELECT on dose data.
begin;

alter table public.interaction_pair      enable row level security;
alter table public.product_ingredients   enable row level security;
alter table public.meta                  enable row level security;

revoke insert, update, delete, truncate, references, trigger on
    public.interaction_pair,
    public.product_ingredients,
    public.meta
  from anon, authenticated, public;

revoke references, trigger on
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
       coalesce((select string_agg(distinct g.privilege_type, ',' order by g.privilege_type)
          from information_schema.role_table_grants g
         where g.table_schema='public' and g.table_name=c.relname and g.grantee='anon'), '-') as anon_privs
from pg_class c join pg_namespace n on n.oid=c.relnamespace
where n.nspname='public'
  and c.relname in ('interaction_pair','product_ingredients','meta',
                    'dose_rule','dose_rule_source','dose_ingredient_approval','dose_product_map','dose_rule_alias')
order by 1;
