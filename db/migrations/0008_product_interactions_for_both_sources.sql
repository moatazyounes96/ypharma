-- 0008: the interactions function returns label-derived pairs first, then DDInter pairs.
--
-- Both kinds are already in interaction_pair and already carry their own source_name,
-- source_licence, source_attribution, evidence_level and low_evidence, so the jsonb shape is
-- unchanged and nothing is dropped. The only change is the order the pairs are aggregated in:
-- pairs whose source_kind is 'label_via_dataset' (DailyMed (FDA) via Zenodo DDI 2026, CC BY 4.0)
-- come first, and pairs whose source_kind is 'external_dataset' (DDInter 2.0, CC BY-NC-SA 4.0)
-- follow. Within each kind the order stays ingredient_a, ingredient_b.
--
-- Untouched on purpose: the coverage wording, the in_dataset logic, the ingredient list, the
-- counts, the dataset/license/attribution strings at the top (they already name both sources),
-- and the search_path and SECURITY DEFINER properties of the function.
--
-- NOT APPLIED. Show the diff first.

CREATE OR REPLACE FUNCTION public.product_interactions_for(p_product_id bigint)
 RETURNS jsonb
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO ''
AS $function$
with ing as (
  select pi.ingredient_en as name, min(pi.ingredient_ar) as name_ar
  from public.product_ingredients pi
  where pi.product_id = p_product_id
    and pi.ingredient_en is not null
    and btrim(pi.ingredient_en) <> ''
  group by 1
),
b as (
  select name, name_ar, lower(btrim(name)) as norm, public.interaction_base(name) as base from ing
),
m as (
  select b.name as ing_name, b.name_ar, ip.id, ip.ingredient_a, ip.ingredient_b,
         ip.severity, ip.mechanism, ip.management, ip.citation, ip.source_url,
         ip.source_setid, ip.source_name, ip.source_version, ip.evidence_level, ip.low_evidence,
         ip.source_kind, ip.source_licence, ip.source_attribution
  from b
  join public.interaction_pair ip
    on ip.status = 'ok'
   and (ip.ingredient_a_norm = b.norm or ip.ingredient_b_norm = b.norm
     or ip.ingredient_a_base = b.base or ip.ingredient_b_base = b.base)
),
pair_ok as (
  select id from m group by id having count(distinct ing_name) >= 2
),
cov as (
  select b.name,
         (select case
                   when ip.ingredient_a_norm = b.norm or ip.ingredient_a_base = b.base then ip.ingredient_a
                   else ip.ingredient_b end
            from public.interaction_pair ip
           where ip.status = 'ok'
             and (ip.ingredient_a_norm = b.norm or ip.ingredient_b_norm = b.norm
               or ip.ingredient_a_base = b.base or ip.ingredient_b_base = b.base)
           limit 1) as dataset_name
  from b
)
select jsonb_build_object(
  'product_id', p_product_id,
  'dataset', 'Label pairs: DailyMed (FDA) via Zenodo DDI 2026 v4. External pairs: DDInter 2.0.',
  'license', 'Label pairs: CC BY 4.0 (Zenodo DDI 2026). External pairs: CC BY-NC-SA 4.0 (DDInter 2.0).',
  'attribution', 'DailyMed (FDA) via Zenodo DDI 2026, doi:10.5281/zenodo.24099425, CC BY 4.0. DDInter 2.0, Tian Y et al., Nucleic Acids Research 2025;53(D1):D1356-D1362, CC BY-NC-SA 4.0.',
  'in_dataset', exists (select 1 from cov where dataset_name is not null),
  'ingredient_count', (select count(*) from b),
  'covered_count', (select count(*) from cov where dataset_name is not null),
  'pair_count', (select count(*) from pair_ok),
  'ingredients', coalesce((select jsonb_agg(jsonb_build_object(
        'name', cov.name,
        'name_ar', (select name_ar from b where b.name = cov.name),
        'covered', cov.dataset_name is not null,
        'dataset_name', cov.dataset_name) order by cov.name) from cov), '[]'::jsonb),
  'pairs', coalesce((select jsonb_agg(jsonb_build_object(
        'a', ip.ingredient_a, 'b', ip.ingredient_b, 'severity', ip.severity,
        'mechanism', ip.mechanism, 'management', ip.management, 'citation', ip.citation,
        'source_url', ip.source_url, 'source_setid', ip.source_setid,
        'source_name', ip.source_name, 'source_version', ip.source_version,
        'evidence_level', ip.evidence_level, 'low_evidence', ip.low_evidence,
        'source_kind', ip.source_kind, 'source_licence', ip.source_licence,
        'source_attribution', ip.source_attribution)
        order by (ip.source_kind = 'external_dataset'), ip.ingredient_a, ip.ingredient_b)
      from public.interaction_pair ip join pair_ok k on k.id = ip.id), '[]'::jsonb)
);
$function$

