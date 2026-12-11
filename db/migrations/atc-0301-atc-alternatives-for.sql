-- ATC-group alternatives for one catalogue package, in one request.
--
-- البدائل العلاجية is the same ATC group as the product itself: same therapeutic effect, not the
-- same molecule. The group is a prefix of products.atc_code, and the granularity matters:
--   B03  (3 chars, ATC level 2) antianaemics - iron, B12 and folic acid together
--   B03A (4 chars, ATC level 3) iron preparations - all iron products, which is the owner's example
--   B03AB (5 chars, ATC level 4) oral bivalent iron - splits iron-in-combination away from plain iron
-- The default is 4, ATC level 3. p_prefix_len is bounded 1..5 so a caller cannot widen the group
-- to the whole catalogue (1 char = the anatomical main group).
--
-- A package whose product carries no atc_code gets a json body with a null atc_code and no peers.
-- Nothing is inferred: 62,727 of 83,404 products have no code and the app says so in words.
--
-- Read-only: stable, no writes, security definer only so anon can execute it without table grants.

create or replace function public.atc_alternatives_for(
    p_category   text,
    p_row_no     integer,
    p_prefix_len integer default 4,
    p_limit      integer default 24
)
returns jsonb
language sql
stable
security definer
set search_path = public
as $$
with params as (
    select greatest(1, least(5, coalesce(p_prefix_len, 4))) as plen,
           greatest(1, least(100, coalesce(p_limit, 24)))    as plim
),
me as (
    select k.product_id, p.atc_code,
           left(p.atc_code, (select plen from params)) as pre
    from packages k
    join products p on p.id = k.product_id
    where k.category = p_category
      and k.row_no   = p_row_no
      and p.atc_code is not null
      and length(p.atc_code) >= (select plen from params)
    limit 1
),
own as (
    select (select atc_code from me)                                        as atc_code,
           (select pre      from me)                                        as prefix,
           (select plen     from params)                                    as prefix_len
),
peers as (
    select distinct on (k.category, k.row_no, k.trade_name_en, k.name_strength_en)
           k.row_no, k.trade_name_en, k.trade_name_ar, k.name_strength_en, k.name_strength_ar,
           k.price_egp, k.dosage_form_short_en, k.dosage_form_short_ar,
           k.active_ingredient_en, p.atc_code
    from packages k
    join products p on p.id = k.product_id
    cross join me
    cross join params
    where left(p.atc_code, length(me.pre)) = me.pre
      and k.product_id <> me.product_id
      and k.trade_name_en is not null
    order by k.category, k.row_no, k.trade_name_en, k.name_strength_en, k.price_egp asc nulls last
    limit (select plim from params)
)
select jsonb_build_object(
    'atc_code',   (select atc_code from own),
    'prefix',     (select prefix from own),
    'prefix_len', (select prefix_len from own),
    'peers', coalesce(
        (select jsonb_agg(to_jsonb(peers.*)) from peers),
        '[]'::jsonb)
);
$$;

comment on function public.atc_alternatives_for(text, integer, integer, integer) is
'Same ATC group (level 3 by default) as the given package. Read-only. Null atc_code means the product has no classification code; no code is inferred.';

grant execute on function public.atc_alternatives_for(text, integer, integer, integer) to anon, authenticated;
