-- dose-0391: the app's dose map stops reading the stored rule_applies cache.
--
-- clinical.product_dose_profile.rule_applies is a cache with no writer. The read path changed five
-- times this week (0336, 0341, 0343, 0349, 0385) and the stored flag was never refreshed, so it
-- disagrees with api.product_dose on 431 of 4,675 rows: 375 stored true where the resolver refuses
-- (the app draws a card the resolver would not) and 56 stored false where it serves (the app
-- refuses a card that is there). One of the 375 is the class of failure this lane has been chasing:
-- a single-ingredient rule drawn on a combination product.
--
-- api.dose_product_public now derives the column from api.product_dose. The stored column is left in
-- place and untouched; nothing reads it after this.
--
-- NOT YET APPLIED, and it must not be until the two frames are approved: it removes 375 cards from
-- users' screens in one step.
--
-- Measured over all 4,675 profile rows, 2026-12-12:
--   loses 375: no_approved_rule 183 (213 of the 375 are products with more than one active
--   ingredient), withheld 43, no_rule_for_this_release 41, no_rule_for_this_strength 36,
--   strength_is_pack_volume 31, strength_is_label_percent 19, no_rule_for_this_form 15,
--   strength_unknown 5, strength_is_not_the_active_mass 2.
--   gains 56, every one with no refusal reason from the resolver.
--   Named lists: /downloads/gains.csv and /downloads/losses.csv from this run.
--
-- The old api.product_dose body is kept as a comment at the end of this file, not as a callable
-- function: a live old version of a clinical resolver is a thing someone will call by mistake.

begin;

create or replace view api.dose_product_public as
select distinct on ((l.value::bigint))
       l.value::bigint as product_id,
       m.rule_key,
       m.ingredient_count,
       m.is_combo,
       (api.product_dose(m.product_id)->>'applies')::boolean as rule_applies,
       m.route_class,
       m.form_class,
       m.strength_ratio,
       m.strength_mg_per_unit,
       -- SAFETY STOP 2026-12-12: no concentration for a combination product, whose stored value is
       -- the total of its components while the rule doses one of them.
       case when m.ingredient_count > 1 then null else m.concentration_mg_per_ml end as concentration_mg_per_ml,
       m.form_note,
       -- the derived strength the card needs to print a volume (was dose-0390; folded in here so
       -- one view migration carries every column the card reads, and no later file can drop one)
       case when m.ingredient_count > 1 then null else f.concentration_mg_per_ml end as dose_concentration_mg_per_ml,
       case when m.ingredient_count > 1 then null else f.mass_mg end as dose_strength_mass_mg,
       case when m.ingredient_count > 1 then false else (f.kind_eff = 'concentration_ratio') end as dose_strength_is_concentration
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
 order by (l.value::bigint), (api.product_dose(m.product_id)->>'applies') desc nulls last;

-- The view now calls clinical.strength_facts_v1 and api.product_dose, so anon needs execute on both.
-- strength_facts_v1 reads catalog.product directly and was a plain SQL function: as anon it failed
-- with a permission error inside the view, which would have broken the whole dose map read. It is
-- SECURITY DEFINER with a fixed search_path for that reason, exactly like api.product_dose.
create or replace function clinical.strength_facts_v1(p_product_id uuid)
returns table(kind text, concentration_mg_per_ml numeric, mass_mg numeric, source text)
language sql stable security definer
set search_path to 'pg_catalog', 'public', 'pg_temp'
as $function$
  with cp as (
    select pr.*, clinical.strength_kind_v1(pr.strength_unit, pr.strength_display, pr.composition_text_en) as k
    from catalog.product pr where pr.product_id = p_product_id
  ), prof as (
    select * from clinical.product_dose_profile where product_id = p_product_id
  ), d as (
    select (regexp_match((select strength_display from cp),
            '([0-9]+(?:\.[0-9]+)?)\s*(mg|g|mcg)\s*/\s*([0-9]+(?:\.[0-9]+)?)\s*(ml|l)', 'i')) as ratio,
           (regexp_match((select strength_display from cp),
            '([0-9]+(?:\.[0-9]+)?)\s*(mg|g|mcg)\s*/\s*(?:[0-9]+(?:\.[0-9]+)?\s*)?(ml|l)', 'i')) as perml
  ), prof_conc as (
    select nullif((select concentration_mg_per_ml from prof), 0) as c
  ), calc as (
    select
      coalesce(
        (select c from prof_conc),
        case when lower(coalesce((select strength_unit from cp),'')) = 'mg/ml'
             then (select strength_value from cp) end,
        case when (select ratio from d) is not null
             then clinical.mass_to_mg_v1(((select ratio from d))[1]::numeric, ((select ratio from d))[2])
                  / nullif(((select ratio from d))[3]::numeric
                            * case lower(((select ratio from d))[4]) when 'l' then 1000 else 1 end, 0)
        end,
        case when (select perml from d) is not null
             then clinical.mass_to_mg_v1(((select perml from d))[1]::numeric, ((select perml from d))[2])
                  / case lower(((select perml from d))[4]) when 'l' then 1000 else 1 end
        end
      ) as conc,
      coalesce(
        clinical.mass_to_mg_v1((select strength_value from cp), (select strength_unit from cp)),
        case when (select ratio from d) is not null
             then clinical.mass_to_mg_v1(((select ratio from d))[1]::numeric, ((select ratio from d))[2]) end
      ) as mass
  )
  select (select k from cp) as kind,
         round((select conc from calc), 4) as concentration_mg_per_ml,
         round((select mass from calc), 3) as mass_mg,
         case when (select c from prof_conc) is not null then 'profile'
              when lower(coalesce((select strength_unit from cp),'')) = 'mg/ml' then 'unit_mg_per_ml'
              when (select ratio from d) is not null then 'display_ratio'
              when (select perml from d) is not null then 'display_mg_per_ml'
              else null end as source;
$function$;

grant execute on function clinical.strength_facts_v1(uuid) to anon, authenticated;
grant select on api.dose_product_public to anon, authenticated;

drop function if exists api.product_dose_before(uuid);

commit;

-- The previous body of api.product_dose, for the record (see dose-0389 for the current one).
-- It is reproduced here only so a reader can diff the two without a database.
-- CREATE OR REPLACE FUNCTION api.product_dose(p_product_id uuid)
--  RETURNS jsonb
--  LANGUAGE sql
--  STABLE SECURITY DEFINER
--  SET search_path TO 'pg_catalog', 'public', 'pg_temp'
-- AS $function$
--   with p as (
--     select pr.product_id, pr.department_id, d.is_drug
--     from catalog.product pr join catalog.department d on d.department_id = pr.department_id
--     where pr.product_id = p_product_id
--   ), prof as (
--     select m.* from clinical.product_dose_profile m where m.product_id = p_product_id
--   ), ps as (
--     select (select case lower(coalesce(pr.strength_unit,'mg'))
--                      when 'mg' then pr.strength_value
--                      when 'g' then pr.strength_value * 1000
--                      when 'gm' then pr.strength_value * 1000
--                      when 'mcg' then pr.strength_value / 1000
--                      when 'ug' then pr.strength_value / 1000
--                      else null end
--              from catalog.product pr where pr.product_id = p_product_id) as sm
--   ), sk as (
--     select coalesce(pr.strength_kind,'per_unit_mass') as kind,
--            pr.strength_per_amount, pr.strength_per_amount_unit
--     from catalog.product pr where pr.product_id = p_product_id
--   ), eff as (
--     -- the strength a rule is matched against: the profile's base when it has been corroborated
--     -- against the product's own display, otherwise the raw product strength
--     select case when coalesce((select strength_base_confirmed from prof), false)
--                 then (select strength_mg_per_unit from prof)
--                 else (select sm from ps) end as sm
--   ), key_rules as (
--     select r.*,
--            case r.form_filter
--              when 'oral_solid'  then (coalesce((select form_class from prof),'') = 'solid'
--                                       and coalesce((select route_class from prof),'unknown') in ('oral','unknown'))
--              when 'oral_capsule' then (coalesce((select form_class from prof),'') = 'solid'
--                                       and coalesce((select route_class from prof),'unknown') in ('oral','unknown')
--                                       and exists (select 1
--                                                   from catalog.product cp
--                                                   join catalog.dosage_form cdf on cdf.dosage_form_id = cp.dosage_form_id
--                                                   where cp.product_id = p_product_id
--                                                     and cdf.name_en ilike '%capsule%'))
--              when 'oral_liquid' then (coalesce((select form_class from prof),'') = 'liquid'
--                                       and coalesce((select route_class from prof),'unknown') in ('oral','unknown'))
--              when 'oral_any'    then (coalesce((select form_class from prof),'') in ('solid','liquid')
--                                       and coalesce((select route_class from prof),'unknown') in ('oral','unknown'))
--              when 'injection'   then (coalesce((select form_class from prof),'') = 'injection'
--                                       or coalesce((select route_class from prof),'') = 'injection')
--              when 'rectal'      then (coalesce((select form_class from prof),'') = 'rectal'
--                                       or coalesce((select route_class from prof),'') = 'rectal')
--              when 'inhalation'  then (coalesce((select form_class from prof),'') = 'inhalation'
--                                       or coalesce((select route_class from prof),'') = 'inhalation')
--              when 'topical'     then (coalesce((select form_class from prof),'') = 'topical'
--                                       or coalesce((select route_class from prof),'') = 'topical')
--              when 'ophthalmic'  then (coalesce((select form_class from prof),'') = 'ophthalmic'
--                                       or coalesce((select route_class from prof),'') = 'ophthalmic'
--                                       or exists (select 1
--                                                    from catalog.product cp
--                                                    join catalog.dosage_form cdf on cdf.dosage_form_id = cp.dosage_form_id
--                                                   where cp.product_id = p_product_id
--                                                     and (cdf.name_en ilike '%eye%' or cdf.name_en ilike '%ophthalmic%')))
--              when 'otic'        then (coalesce((select form_class from prof),'') = 'otic'
--                                       or coalesce((select route_class from prof),'') = 'otic'
--                                       or exists (select 1
--                                                    from catalog.product cp
--                                                    join catalog.dosage_form cdf on cdf.dosage_form_id = cp.dosage_form_id
--                                                   where cp.product_id = p_product_id
--                                                     and cdf.name_en ilike '%ear%'
--                                                     and cdf.name_en not ilike '%eye%'))
--              else false
--            end as form_matches,
--            coalesce(r.freq_en,'') ~* '(tablet|capsule|caplet)' as unit_counting,
--            ( coalesce(regexp_replace(r.strength_ratio,'\s','','g'),'') = ''
--              or regexp_replace(r.strength_ratio,'\s','','g')
--                 = regexp_replace(coalesce((select strength_ratio from prof),''),'\s','','g') ) as ratio_matches,
--            ( coalesce(r.release_scope,'any') = 'any'
--              or coalesce(r.release_scope,'any') = coalesce((select release_type from prof),'unknown') ) as release_matches
--     from clinical.dose_rule r
--     where r.review_status = 'approved'
--       and ( r.rule_scope::text not in ('single_ingredient','single')
--             or (select count(*) from catalog.product_ingredient pi
--                 where pi.product_id = p_product_id and pi.role = 'active') = 1 )
--       and ( r.ingredient_id = (select ingredient_id from prof)
--             or (r.ingredient_id is null and r.ingredient_key = (select rule_key from prof)) )
--   ), anchored as (
--     select * from key_rules where unit_strength_mg is not null and ratio_matches
--   ), matched as (
--     select a.* from anchored a, eff
--     where eff.sm is not null
--       and a.form_matches
--       and a.release_matches
--       and abs(a.unit_strength_mg - eff.sm) <= greatest(0.01, eff.sm * 0.005)
--   ), fallback as (
--     select k.* from key_rules k
--     where k.unit_strength_mg is null
--       and k.form_matches
--       and k.ratio_matches
--       and k.release_matches
--       and not exists (select 1 from matched)
--       and ((select sm from eff) is not null or not k.unit_counting)
--   ), rules as (
--     select * from matched
--     union all
--     select * from fallback
--   )
--   select case
--     when coalesce((select dose_withheld from prof), false) then
--       jsonb_build_object('applies', false, 'reason', 'withheld', 'product_id', p_product_id,
--                          'withheld', true, 'withheld_reason', (select dose_withheld_reason from prof),
--                          'profile', (select to_jsonb(prof) from prof))
--     when (select is_drug from p) is not true then
--       jsonb_build_object('applies', false, 'reason', 'not_a_drug_department', 'withheld', coalesce((select dose_withheld from prof), false), 'withheld_reason', (select dose_withheld_reason from prof),
--                          'product_id', p_product_id)
--     when not exists (select 1 from prof) then
--       jsonb_build_object('applies', false, 'reason', 'no_dose_profile', 'withheld', coalesce((select dose_withheld from prof), false), 'withheld_reason', (select dose_withheld_reason from prof),
--                          'product_id', p_product_id)
--     when (select kind from sk) <> 'per_unit_mass'
--          and not (exists (select 1 from fallback) and not exists (select 1 from matched)) then
--       jsonb_build_object('applies', false,
--                          'reason', case (select kind from sk)
--                                      when 'concentration_ratio' then 'strength_is_a_concentration'
--                                      when 'volume_pack' then 'strength_is_pack_volume'
--                                      when 'concentration_percent' then 'strength_is_label_percent'
--                                      else 'strength_is_not_the_active_mass' end,
--                          'product_id', p_product_id,
--                          'strength_kind', (select kind from sk),
--                          'strength_per_amount', (select strength_per_amount from sk),
--                          'strength_per_amount_unit', (select strength_per_amount_unit from sk),
--                          'strength_display', (select pr.strength_display from catalog.product pr where pr.product_id = p_product_id),
--                          'withheld', coalesce((select dose_withheld from prof), false),
--                          'withheld_reason', (select dose_withheld_reason from prof),
--                          'profile', (select to_jsonb(prof) from prof))
--     when not exists (select 1 from key_rules) then
--       jsonb_build_object('applies', false, 'reason', 'no_approved_rule', 'withheld', coalesce((select dose_withheld from prof), false), 'withheld_reason', (select dose_withheld_reason from prof),
--                          'product_id', p_product_id,
--                          'profile', (select to_jsonb(prof) from prof))
--     when (select sm from eff) is null
--          and not exists (select 1 from rules) then
--       jsonb_build_object('applies', false, 'reason', 'strength_unknown', 'withheld', coalesce((select dose_withheld from prof), false), 'withheld_reason', (select dose_withheld_reason from prof),
--                          'product_id', p_product_id,
--                          'available_strengths', (select jsonb_agg(distinct unit_strength_mg order by unit_strength_mg) from anchored),
--                          'profile', (select to_jsonb(prof) from prof))
--     when not exists (select 1 from rules)
--          and exists (select 1 from key_rules where form_matches and ratio_matches and not release_matches) then
--       jsonb_build_object('applies', false, 'reason', 'no_rule_for_this_release', 'withheld', coalesce((select dose_withheld from prof), false), 'withheld_reason', (select dose_withheld_reason from prof),
--                          'product_id', p_product_id,
--                          'product_release_type', (select release_type from prof),
--                          'rule_release_scopes', (select jsonb_agg(distinct release_scope) from key_rules where form_matches and ratio_matches),
--                          'product_strength_mg', (select sm from ps),
--                          'profile', (select to_jsonb(prof) from prof))
--     when not exists (select 1 from rules)
--          and exists (select 1 from key_rules
--                      where form_matches and release_matches and (unit_strength_mg is not null or strength_ratio is not null)) then
--       jsonb_build_object('applies', false, 'reason', 'no_rule_for_this_strength', 'withheld', coalesce((select dose_withheld from prof), false), 'withheld_reason', (select dose_withheld_reason from prof),
--                          'product_id', p_product_id,
--                          'product_strength_mg', (select sm from ps),
--                          'available_strengths', (select jsonb_agg(distinct unit_strength_mg order by unit_strength_mg) from anchored where form_matches),
--                          'profile', (select to_jsonb(prof) from prof))
--     when not exists (select 1 from rules) then
--       jsonb_build_object('applies', false, 'reason', 'no_rule_for_this_form', 'withheld', coalesce((select dose_withheld from prof), false), 'withheld_reason', (select dose_withheld_reason from prof),
--                          'product_id', p_product_id,
--                          'product_strength_mg', (select sm from ps),
--                          'product_form_class', (select form_class from prof),
--                          'product_route_class', (select route_class from prof),
--                          'available_strengths', (select jsonb_agg(distinct unit_strength_mg order by unit_strength_mg) from anchored),
--                          'profile', (select to_jsonb(prof) from prof))
--     else jsonb_build_object(
--       'applies', true,
--       'product_id', p_product_id,
--       'product_strength_mg', (select sm from ps),
--       'strength_used_mg', (select sm from eff),
--       'strength_used_source', case when coalesce((select strength_base_confirmed from prof), false)
--                                    then 'profile_base' else 'product_strength' end,
--       'matched_by', case when exists (select 1 from matched) then 'strength' else 'form_fallback' end,
--       'withheld', coalesce((select dose_withheld from prof), false),
--       'withheld_reason', (select dose_withheld_reason from prof),
--       'profile', (select to_jsonb(prof) from prof),
--       'rule_count', (select count(*) from rules),
--       'regimens', coalesce((
--         select jsonb_agg(jsonb_build_object(
--           'freq_en', x.freq_en, 'freq_ar', x.freq_ar,
--           'indication', x.indication_en,
--           'age_min_months', x.age_min_months, 'age_max_months', x.age_max_months,
--           'weight_min_kg', x.weight_min_kg, 'weight_max_kg', x.weight_max_kg,
--           'per_dose_mg_low', x.fixed_mg_low, 'per_dose_mg_high', x.fixed_mg_high,
--           'mg_per_kg_low', x.mg_per_kg_low, 'mg_per_kg_high', x.mg_per_kg_high,
--           'interval_hours', x.interval_hours,
--           'doses_per_day_min', x.doses_per_day_min, 'doses_per_day_max', x.doses_per_day_max,
--           'max_daily_mg', x.max_daily_mg, 'population', x.population)
--           order by x.population, x.age_min_months nulls first, x.weight_min_kg nulls first)
--         from (
--           select distinct on (r.freq_en, coalesce(r.age_min_months,-1), coalesce(r.age_max_months,-1),
--                               coalesce(r.weight_min_kg,-1), coalesce(r.weight_max_kg,-1), coalesce(r.indication_en,''))
--                  r.*
--           from rules r
--           order by r.freq_en, coalesce(r.age_min_months,-1), coalesce(r.age_max_months,-1),
--                    coalesce(r.weight_min_kg,-1), coalesce(r.weight_max_kg,-1), coalesce(r.indication_en,''), r.rule_id
--         ) x), '[]'::jsonb),
--       'rules', coalesce((
--         select jsonb_agg(jsonb_build_object(
--           'population', r.population,
--           'route', r.route,
--           'form_filter', r.form_filter,
--           'age_min_months', r.age_min_months,
--           'age_max_months', r.age_max_months,
--           'weight_min_kg', r.weight_min_kg,
--           'weight_max_kg', r.weight_max_kg,
--           'per_dose_mg_low', r.fixed_mg_low,
--           'per_dose_mg_high', r.fixed_mg_high,
--           'mg_per_kg_low', r.mg_per_kg_low,
--           'mg_per_kg_high', r.mg_per_kg_high,
--           'interval_hours', r.interval_hours,
--           'doses_per_day_min', r.doses_per_day_min,
--           'doses_per_day_max', r.doses_per_day_max,
--           'max_single_mg', r.max_single_mg,
--           'max_daily_mg', r.max_daily_mg,
--           'max_mg_per_kg_per_day', r.max_mg_per_kg_per_day,
--           'dose_unit', r.dose_unit,
--           'freq_en', r.freq_en, 'freq_ar', r.freq_ar,
--           'note_en', r.note_en, 'note_ar', r.note_ar,
--           'rule_scope', r.rule_scope::text,
--           'matched_strength_mg', r.unit_strength_mg,
--           'volume_ml', case
--              when (select concentration_mg_per_ml from prof) > 0
--               and r.fixed_mg_low is not null
--              then round((r.fixed_mg_low / (select concentration_mg_per_ml from prof))::numeric, 2)
--           end,
--           'sources', coalesce((
--              select jsonb_agg(jsonb_build_object('publisher', s.publisher,
--                                                  'product_title', s.product_title,
--                                                  'url', s.url,
--                                                  'section', s.section,
--                                                  'quote', s.quote,
--                                                  'agrees', s.agrees))
--              from clinical.dose_rule_source s where s.rule_id = r.rule_id), '[]'::jsonb)
--         ) order by r.population, r.age_min_months nulls first)
--         from rules r), '[]'::jsonb)
--     )
--   end
-- $function$
-- 
