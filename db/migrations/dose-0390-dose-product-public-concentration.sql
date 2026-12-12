-- dose-0390: the app's dose map carries the concentration it needs to print a volume.
--
-- api.dose_product_public is what the Android dose card reads. Its concentration_mg_per_ml is the
-- profile's curated value, which is null for products whose strength is a concentration only in
-- their own display ("800 mg / 8 ml"), so the card says "Volume is not available" where the pack
-- states the concentration plainly.
--
-- This adds three derived columns, computed by the same clinical.strength_facts_v1 the resolver
-- uses, so both surfaces read one classification:
--   dose_concentration_mg_per_ml   mg of active per ml, derived when the profile has none
--   dose_strength_mass_mg          the mass the pack states (one container's worth), when readable
--   dose_strength_is_concentration true when the product's strength is a concentration
--
-- Additive only: no existing column changes, so a client that selects its own columns is unaffected.
-- NOT YET APPLIED. Renumbered from dose-0211 on 2026-12-12 so it sorts after dose-0385; it does not
-- touch api.product_dose, so ordering only matters in that it must follow 0389's classifier. It feeds a live screen and must ship in the same run as the RuleCard change,
-- with a latency check on a product_id read (the view is DISTINCT ON over a lateral).

create or replace view api.dose_product_public as
select distinct on ((l.value::bigint))
       l.value::bigint as product_id,
       m.rule_key,
       m.ingredient_count,
       m.is_combo,
       m.rule_applies,
       m.route_class,
       m.form_class,
       m.strength_ratio,
       m.strength_mg_per_unit,
       m.concentration_mg_per_ml,
       m.form_note,
       f.concentration_mg_per_ml as dose_concentration_mg_per_ml,
       f.mass_mg as dose_strength_mass_mg,
       (f.kind_eff = 'concentration_ratio') as dose_strength_is_concentration
  from clinical.product_dose_profile m
  join catalog.product_identifier l
    on l.product_id = m.product_id and l.scheme = 'legacy_row_id'
  cross join lateral (
    select s.concentration_mg_per_ml,
           s.mass_mg,
           coalesce((select pr.strength_kind from catalog.product pr where pr.product_id = m.product_id),
                    s.kind, 'per_unit_mass') as kind_eff
      from clinical.strength_facts_v1(m.product_id) s
  ) f
 where l.value ~ '^[0-9]+$'
 order by (l.value::bigint), m.rule_applies desc nulls last;
