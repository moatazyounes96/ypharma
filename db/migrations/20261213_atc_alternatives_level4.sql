-- 2026-12-13  Alternatives: level-4 ATC plus dosage form family, applied before the cap.
--
-- Why: the shipped البدائل list grouped peers on four ATC characters (level 3) and applied no
-- dosage-form filter, so a basal insulin could list rapid-acting insulins, and 334,302 of 495,152
-- peer rows broke at least one of the two rules the user set.
--
-- This replaces public.atc_alternatives_for in place: same name, same four arguments, same defaults,
-- same returned keys, same DISTINCT ON, same ORDER BY, same 24-row cap. The app needs no change.
-- public.atc_alternatives_for_v2 is left in the database untouched as the rollback twin.
--
-- Form family comes from public.dosage_form_family(text). A product with no dosage form has the
-- family 'unknown' and matches only other unknown-form peers; that is deliberate, not a rule that
-- says the form is irrelevant.

create or replace function public.atc_alternatives_for(
    p_category text,
    p_row_no integer,
    p_prefix_len integer default 4,
    p_limit integer default 24)
returns jsonb
language sql
stable
security definer
set search_path to 'public'
as $function$
with params as (
    select greatest(1, least(100, coalesce(p_limit, 24))) as plim
),
me as (
    select k.product_id,
           p.atc_code,
           left(p.atc_code, 5)                                as grp,
           public.dosage_form_family(k.dosage_form_short_en)   as fam
    from packages k
    join products p on p.id = k.product_id
    where k.category = p_category
      and k.row_no   = p_row_no
      and p.atc_code is not null
      and length(p.atc_code) >= 5
    limit 1
),
own as (
    select (select atc_code from me) as atc_code,
           (select grp      from me) as prefix,
           5                        as prefix_len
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
    where me.grp is not null
      and left(p.atc_code, 5) = me.grp
      and public.dosage_form_family(k.dosage_form_short_en) = me.fam
      and k.product_id <> me.product_id
      and k.trade_name_en is not null
    order by k.category, k.row_no, k.trade_name_en, k.name_strength_en, k.price_egp asc nulls last
    limit (select plim from params)
)
select jsonb_build_object(
    'atc_code',   (select atc_code from own),
    'prefix',     (select prefix from own),
    'prefix_len', (select prefix_len from own),
    'peers', coalesce((select jsonb_agg(to_jsonb(peers.*)) from peers), '[]'::jsonb));
$function$;

-- ---------------------------------------------------------------------------
-- Revert: restores exactly the body that shipped before this migration.
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.atc_alternatives_for(p_category text, p_row_no integer, p_prefix_len integer DEFAULT 4, p_limit integer DEFAULT 24)
 RETURNS jsonb
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'public'
AS $function$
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
$function$

