create index products_cat_seq on public.products(category, seq);
create index products_name_en_trgm on public.products using gin (lower(trade_name_en) gin_trgm_ops);
create index products_name_ar_trgm on public.products using gin (trade_name_ar gin_trgm_ops);
create index products_strength_en_trgm on public.products using gin (lower(strength_text_en) gin_trgm_ops);
create index products_active_en_trgm on public.products using gin (lower(active_ingredients_en) gin_trgm_ops);
create index product_ingredients_pid on public.product_ingredients(product_id);
create index product_packs_pid on public.product_packs(product_id);

create or replace function public.jsonb_bullets(j jsonb) returns text language sql immutable as $$
  select nullif(string_agg(case when e->>'type'='heading' then e->>'text' else '• '||(e->>'text') end, E'\n' order by o),'')
  from jsonb_array_elements(case when jsonb_typeof(j)='array' then j else '[]'::jsonb end) with ordinality as t(e,o) $$;

-- 2026-12-08: the deployed view renders claims with this function, not jsonb_bullets. It accepts
-- arrays of plain strings as well as the heading/text objects jsonb_bullets expects.
create or replace function public.jsonb_lines(j jsonb) returns text language sql immutable as $$
  select nullif(string_agg(
    case when jsonb_typeof(e) = 'string' then '• ' || (e #>> '{}')
         when jsonb_typeof(e) = 'object' then case when e->>'type'='heading' then e->>'text' else '• '||(e->>'text') end
         else null end, E'\n' order by o), '')
  from jsonb_array_elements(case when jsonb_typeof(j)='array' then j else '[]'::jsonb end) with ordinality as t(e,o) $$;

-- compatibility view: same columns the app reads from search_idx today
create or replace view public.search_idx with (security_invoker=false) as
select case p.category when 'drug' then 'drugs' when 'cosmetic' then 'cosmetics' when 'biocide' then 'biocides' else p.category end as category, p.seq as row_no, p.id as product_id, p.trade_name_en,
       p.strength_text_en as s_en, p.strength_text_ar as s_ar,
       coalesce(p.dosage_form_en, '') as subtitle, p.price_egp::text as price
from public.products p;

-- compatibility view: same columns the app reads from packages today (dropped leaflet sections are NULL)
-- 2026-12-08: this file had drifted from production. The deployed view was read back with
-- pg_get_viewdef and it carries 62 columns: it joins product_form_route for the standardised form
-- and route, exposes the registration, marketing, licence, pricing and shelf-life columns, and
-- renders claims with jsonb_lines. The definition below now matches production column for column.
-- product_form_route has no DDL anywhere in this repo, so this view cannot be rebuilt from these
-- files alone.
create or replace view public.packages with (security_invoker=false) as
select case p.category when 'drug' then 'drugs' when 'cosmetic' then 'cosmetics' when 'biocide' then 'biocides' else p.category end as category, p.seq as row_no, p.id as product_id, p.trade_name_en,
  p.strength_text_en as name_strength_en, p.strength_text_ar as name_strength_ar,
  concat_ws(' / ', p.dosage_form_en, p.manufacturer_en) as form_manufacturer_en,
  concat_ws(' / ', p.dosage_form_ar, p.manufacturer_ar) as form_manufacturer_ar,
  jsonb_bullets(p.indications_en) as indications_en, jsonb_bullets(p.indications_ar) as indications_ar,
  null::text as dosage_en, null::text as dosage_ar,
  jsonb_bullets(p.contraindications_en) as contraindications_en, jsonb_bullets(p.contraindications_ar) as contraindications_ar,
  null::text as warnings_en, null::text as warnings_ar, null::text as adverse_effects_en, null::text as adverse_effects_ar,
  null::text as interactions_en, null::text as interactions_ar, null::text as pregnancy_lactation_en, null::text as pregnancy_lactation_ar,
  null::text as overdose_en, null::text as overdose_ar,
  p.storage_condition_en as storage_shelf_life_en, p.storage_condition_ar as storage_shelf_life_ar,
  jsonb_bullets(p.driving_machines_en) as driving_machines_en, jsonb_bullets(p.driving_machines_ar) as driving_machines_ar,
  null::text as pharmacology_en, null::text as pharmacology_ar,
  p.price_egp::text as packs_price_en, p.price_egp::text as packs_price_ar,
  p.atc_text_en as atc_en, p.atc_text_ar as atc_ar,
  p.price_egp::numeric(10,2) as price_egp,
  p.dosage_form_en as dosage_form_short_en, p.dosage_form_ar as dosage_form_short_ar,
  p.trade_name_ar, p.active_ingredients_en as active_ingredient_en, p.active_ingredients_ar as active_ingredient_ar,
  p.active_ingredients_en as ingredients_summary_en, p.active_ingredients_ar as ingredients_summary_ar,
  null::bigint[] as ingredient_ids,
  -- standardised form and route: the app reads these, so product_form_route is part of the
  -- protected surface along with products.active_ingredients_* and products.strength_text_en
  f.dosage_form_std_en as dosage_form_std, f.dosage_form_std_ar as dosage_form_std_ar,
  f.route_std_en as route_std, f.route_std_ar as route_std_ar,
  p.registration_no, p.registration_type, p.marketing_type, p.license_status, p.pricing_status,
  p.shelf_life_months, p.legacy_storage_shelf_life_en,
  -- 1.0.154: product-page fields that already lived in products but were never exposed here.
  p.atc_group_en as atc_group_en, p.atc_group_ar as atc_group_ar,
  p.composition_text_en as composition_text_en, p.composition_text_ar as composition_text_ar,
  p.description_en as product_description_en, p.description_ar as product_description_ar,
  jsonb_lines(p.claims_en) as claims_en, jsonb_lines(p.claims_ar) as claims_ar
from public.products p
left join public.product_form_route f on f.product_id = p.seq;

-- access: no direct table access for anon; the compatibility views and the RPC are the public surface
alter table public.products enable row level security;
alter table public.product_ingredients enable row level security;
alter table public.product_packs enable row level security;
alter table public.meta enable row level security;
revoke all on public.products, public.product_ingredients, public.product_packs, public.meta from anon, authenticated;
revoke all on public.search_idx, public.packages from anon, authenticated;
grant select on public.search_idx, public.packages to anon, authenticated;
analyze;
