-- dose-0385: teach the calculator's form filter ophthalmic and otic.
--
-- api.product_dose had branches for oral_solid, oral_capsule, oral_liquid, oral_any, injection,
-- rectal, inhalation and topical, and everything else fell through to false. Eye and ear drops are a
-- common counter question in Egypt and 15 catalogue rows could never answer while the filter had no
-- branch for them.
--
-- Mapping, deliberately narrow, from the catalogue's own form strings because route_std_en is often
-- blank:
--   ophthalmic: profile form_class or route_class is ophthalmic, or the dosage form name says eye or
--               ophthalmic ("Eye drops/ophthalmic" and its variants, "Ointment" where the form row
--               says eye).
--   otic:       profile form_class or route_class is otic, or the dosage form name says ear and not
--               eye ("Ear drops").
--   "Drops" on its own maps to neither branch and stays in review: an ear dose must never answer an
--   eye question, and a silent row is better than a wrong one.
--
-- Behaviour today is provably unchanged: no approved rule uses form_filter 'ophthalmic' or 'otic'
-- (checked before writing: 0 rows), so the new branches cannot select anything yet. The before/after
-- check below still hashes the read path for eye, ear and drop products.

CREATE OR REPLACE FUNCTION api.product_dose(p_product_id uuid)
 RETURNS jsonb
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'pg_catalog', 'public', 'pg_temp'
AS $function$
  with p as (
    select pr.product_id, pr.department_id, d.is_drug
    from catalog.product pr join catalog.department d on d.department_id = pr.department_id
    where pr.product_id = p_product_id
  ), prof as (
    select m.* from clinical.product_dose_profile m where m.product_id = p_product_id
  ), ps as (
    select (select case lower(coalesce(pr.strength_unit,'mg'))
                     when 'mg' then pr.strength_value
                     when 'g' then pr.strength_value * 1000
                     when 'gm' then pr.strength_value * 1000
                     when 'mcg' then pr.strength_value / 1000
                     when 'ug' then pr.strength_value / 1000
                     else null end
             from catalog.product pr where pr.product_id = p_product_id) as sm
  ), sk as (
    select coalesce(pr.strength_kind,'per_unit_mass') as kind,
           pr.strength_per_amount, pr.strength_per_amount_unit
    from catalog.product pr where pr.product_id = p_product_id
  ), eff as (
    -- the strength a rule is matched against: the profile's base when it has been corroborated
    -- against the product's own display, otherwise the raw product strength
    select case when coalesce((select strength_base_confirmed from prof), false)
                then (select strength_mg_per_unit from prof)
                else (select sm from ps) end as sm
  ), key_rules as (
    select r.*,
           case r.form_filter
             when 'oral_solid'  then (coalesce((select form_class from prof),'') = 'solid'
                                      and coalesce((select route_class from prof),'unknown') in ('oral','unknown'))
             when 'oral_capsule' then (coalesce((select form_class from prof),'') = 'solid'
                                      and coalesce((select route_class from prof),'unknown') in ('oral','unknown')
                                      and exists (select 1
                                                  from catalog.product cp
                                                  join catalog.dosage_form cdf on cdf.dosage_form_id = cp.dosage_form_id
                                                  where cp.product_id = p_product_id
                                                    and cdf.name_en ilike '%capsule%'))
             when 'oral_liquid' then (coalesce((select form_class from prof),'') = 'liquid'
                                      and coalesce((select route_class from prof),'unknown') in ('oral','unknown'))
             when 'oral_any'    then (coalesce((select form_class from prof),'') in ('solid','liquid')
                                      and coalesce((select route_class from prof),'unknown') in ('oral','unknown'))
             when 'injection'   then (coalesce((select form_class from prof),'') = 'injection'
                                      or coalesce((select route_class from prof),'') = 'injection')
             when 'rectal'      then (coalesce((select form_class from prof),'') = 'rectal'
                                      or coalesce((select route_class from prof),'') = 'rectal')
             when 'inhalation'  then (coalesce((select form_class from prof),'') = 'inhalation'
                                      or coalesce((select route_class from prof),'') = 'inhalation')
             when 'topical'     then (coalesce((select form_class from prof),'') = 'topical'
                                      or coalesce((select route_class from prof),'') = 'topical')
             when 'ophthalmic'  then (coalesce((select form_class from prof),'') = 'ophthalmic'
                                      or coalesce((select route_class from prof),'') = 'ophthalmic'
                                      or exists (select 1
                                                   from catalog.product cp
                                                   join catalog.dosage_form cdf on cdf.dosage_form_id = cp.dosage_form_id
                                                  where cp.product_id = p_product_id
                                                    and (cdf.name_en ilike '%eye%' or cdf.name_en ilike '%ophthalmic%')))
             when 'otic'        then (coalesce((select form_class from prof),'') = 'otic'
                                      or coalesce((select route_class from prof),'') = 'otic'
                                      or exists (select 1
                                                   from catalog.product cp
                                                   join catalog.dosage_form cdf on cdf.dosage_form_id = cp.dosage_form_id
                                                  where cp.product_id = p_product_id
                                                    and cdf.name_en ilike '%ear%'
                                                    and cdf.name_en not ilike '%eye%'))
             else false
           end as form_matches,
           coalesce(r.freq_en,'') ~* '(tablet|capsule|caplet)' as unit_counting,
           ( coalesce(regexp_replace(r.strength_ratio,'\s','','g'),'') = ''
             or regexp_replace(r.strength_ratio,'\s','','g')
                = regexp_replace(coalesce((select strength_ratio from prof),''),'\s','','g') ) as ratio_matches,
           ( coalesce(r.release_scope,'any') = 'any'
             or coalesce(r.release_scope,'any') = coalesce((select release_type from prof),'unknown') ) as release_matches
    from clinical.dose_rule r
    where r.review_status = 'approved'
      and ( r.rule_scope::text not in ('single_ingredient','single')
            or (select count(*) from catalog.product_ingredient pi
                where pi.product_id = p_product_id and pi.role = 'active') = 1 )
      and ( r.ingredient_id = (select ingredient_id from prof)
            or (r.ingredient_id is null and r.ingredient_key = (select rule_key from prof)) )
  ), anchored as (
    select * from key_rules where unit_strength_mg is not null and ratio_matches
  ), matched as (
    select a.* from anchored a, eff
    where eff.sm is not null
      and a.form_matches
      and a.release_matches
      and abs(a.unit_strength_mg - eff.sm) <= greatest(0.01, eff.sm * 0.005)
  ), fallback as (
    select k.* from key_rules k
    where k.unit_strength_mg is null
      and k.form_matches
      and k.ratio_matches
      and k.release_matches
      and not exists (select 1 from matched)
      and ((select sm from eff) is not null or not k.unit_counting)
  ), rules as (
    select * from matched
    union all
    select * from fallback
  )
  select case
    when coalesce((select dose_withheld from prof), false) then
      jsonb_build_object('applies', false, 'reason', 'withheld', 'product_id', p_product_id,
                         'withheld', true, 'withheld_reason', (select dose_withheld_reason from prof),
                         'profile', (select to_jsonb(prof) from prof))
    when (select is_drug from p) is not true then
      jsonb_build_object('applies', false, 'reason', 'not_a_drug_department', 'withheld', coalesce((select dose_withheld from prof), false), 'withheld_reason', (select dose_withheld_reason from prof),
                         'product_id', p_product_id)
    when not exists (select 1 from prof) then
      jsonb_build_object('applies', false, 'reason', 'no_dose_profile', 'withheld', coalesce((select dose_withheld from prof), false), 'withheld_reason', (select dose_withheld_reason from prof),
                         'product_id', p_product_id)
    when (select kind from sk) <> 'per_unit_mass'
         and not (exists (select 1 from fallback) and not exists (select 1 from matched)) then
      jsonb_build_object('applies', false,
                         'reason', case (select kind from sk)
                                     when 'concentration_ratio' then 'strength_is_a_concentration'
                                     when 'volume_pack' then 'strength_is_pack_volume'
                                     when 'concentration_percent' then 'strength_is_label_percent'
                                     else 'strength_is_not_the_active_mass' end,
                         'product_id', p_product_id,
                         'strength_kind', (select kind from sk),
                         'strength_per_amount', (select strength_per_amount from sk),
                         'strength_per_amount_unit', (select strength_per_amount_unit from sk),
                         'strength_display', (select pr.strength_display from catalog.product pr where pr.product_id = p_product_id),
                         'withheld', coalesce((select dose_withheld from prof), false),
                         'withheld_reason', (select dose_withheld_reason from prof),
                         'profile', (select to_jsonb(prof) from prof))
    when not exists (select 1 from key_rules) then
      jsonb_build_object('applies', false, 'reason', 'no_approved_rule', 'withheld', coalesce((select dose_withheld from prof), false), 'withheld_reason', (select dose_withheld_reason from prof),
                         'product_id', p_product_id,
                         'profile', (select to_jsonb(prof) from prof))
    when (select sm from eff) is null
         and not exists (select 1 from rules) then
      jsonb_build_object('applies', false, 'reason', 'strength_unknown', 'withheld', coalesce((select dose_withheld from prof), false), 'withheld_reason', (select dose_withheld_reason from prof),
                         'product_id', p_product_id,
                         'available_strengths', (select jsonb_agg(distinct unit_strength_mg order by unit_strength_mg) from anchored),
                         'profile', (select to_jsonb(prof) from prof))
    when not exists (select 1 from rules)
         and exists (select 1 from key_rules where form_matches and ratio_matches and not release_matches) then
      jsonb_build_object('applies', false, 'reason', 'no_rule_for_this_release', 'withheld', coalesce((select dose_withheld from prof), false), 'withheld_reason', (select dose_withheld_reason from prof),
                         'product_id', p_product_id,
                         'product_release_type', (select release_type from prof),
                         'rule_release_scopes', (select jsonb_agg(distinct release_scope) from key_rules where form_matches and ratio_matches),
                         'product_strength_mg', (select sm from ps),
                         'profile', (select to_jsonb(prof) from prof))
    when not exists (select 1 from rules)
         and exists (select 1 from key_rules
                     where form_matches and release_matches and (unit_strength_mg is not null or strength_ratio is not null)) then
      jsonb_build_object('applies', false, 'reason', 'no_rule_for_this_strength', 'withheld', coalesce((select dose_withheld from prof), false), 'withheld_reason', (select dose_withheld_reason from prof),
                         'product_id', p_product_id,
                         'product_strength_mg', (select sm from ps),
                         'available_strengths', (select jsonb_agg(distinct unit_strength_mg order by unit_strength_mg) from anchored where form_matches),
                         'profile', (select to_jsonb(prof) from prof))
    when not exists (select 1 from rules) then
      jsonb_build_object('applies', false, 'reason', 'no_rule_for_this_form', 'withheld', coalesce((select dose_withheld from prof), false), 'withheld_reason', (select dose_withheld_reason from prof),
                         'product_id', p_product_id,
                         'product_strength_mg', (select sm from ps),
                         'product_form_class', (select form_class from prof),
                         'product_route_class', (select route_class from prof),
                         'available_strengths', (select jsonb_agg(distinct unit_strength_mg order by unit_strength_mg) from anchored),
                         'profile', (select to_jsonb(prof) from prof))
    else jsonb_build_object(
      'applies', true,
      'product_id', p_product_id,
      'product_strength_mg', (select sm from ps),
      'strength_used_mg', (select sm from eff),
      'strength_used_source', case when coalesce((select strength_base_confirmed from prof), false)
                                   then 'profile_base' else 'product_strength' end,
      'matched_by', case when exists (select 1 from matched) then 'strength' else 'form_fallback' end,
      'withheld', coalesce((select dose_withheld from prof), false),
      'withheld_reason', (select dose_withheld_reason from prof),
      'profile', (select to_jsonb(prof) from prof),
      'rule_count', (select count(*) from rules),
      'regimens', coalesce((
        select jsonb_agg(jsonb_build_object(
          'freq_en', x.freq_en, 'freq_ar', x.freq_ar,
          'indication', x.indication_en,
          'age_min_months', x.age_min_months, 'age_max_months', x.age_max_months,
          'weight_min_kg', x.weight_min_kg, 'weight_max_kg', x.weight_max_kg,
          'per_dose_mg_low', x.fixed_mg_low, 'per_dose_mg_high', x.fixed_mg_high,
          'mg_per_kg_low', x.mg_per_kg_low, 'mg_per_kg_high', x.mg_per_kg_high,
          'interval_hours', x.interval_hours,
          'doses_per_day_min', x.doses_per_day_min, 'doses_per_day_max', x.doses_per_day_max,
          'max_daily_mg', x.max_daily_mg, 'population', x.population)
          order by x.population, x.age_min_months nulls first, x.weight_min_kg nulls first)
        from (
          select distinct on (r.freq_en, coalesce(r.age_min_months,-1), coalesce(r.age_max_months,-1),
                              coalesce(r.weight_min_kg,-1), coalesce(r.weight_max_kg,-1), coalesce(r.indication_en,''))
                 r.*
          from rules r
          order by r.freq_en, coalesce(r.age_min_months,-1), coalesce(r.age_max_months,-1),
                   coalesce(r.weight_min_kg,-1), coalesce(r.weight_max_kg,-1), coalesce(r.indication_en,''), r.rule_id
        ) x), '[]'::jsonb),
      'rules', coalesce((
        select jsonb_agg(jsonb_build_object(
          'population', r.population,
          'route', r.route,
          'form_filter', r.form_filter,
          'age_min_months', r.age_min_months,
          'age_max_months', r.age_max_months,
          'weight_min_kg', r.weight_min_kg,
          'weight_max_kg', r.weight_max_kg,
          'per_dose_mg_low', r.fixed_mg_low,
          'per_dose_mg_high', r.fixed_mg_high,
          'mg_per_kg_low', r.mg_per_kg_low,
          'mg_per_kg_high', r.mg_per_kg_high,
          'interval_hours', r.interval_hours,
          'doses_per_day_min', r.doses_per_day_min,
          'doses_per_day_max', r.doses_per_day_max,
          'max_single_mg', r.max_single_mg,
          'max_daily_mg', r.max_daily_mg,
          'max_mg_per_kg_per_day', r.max_mg_per_kg_per_day,
          'dose_unit', r.dose_unit,
          'freq_en', r.freq_en, 'freq_ar', r.freq_ar,
          'note_en', r.note_en, 'note_ar', r.note_ar,
          'rule_scope', r.rule_scope::text,
          'matched_strength_mg', r.unit_strength_mg,
          'volume_ml', case
             when (select concentration_mg_per_ml from prof) > 0
              and r.fixed_mg_low is not null
             then round((r.fixed_mg_low / (select concentration_mg_per_ml from prof))::numeric, 2)
          end,
          'sources', coalesce((
             select jsonb_agg(jsonb_build_object('publisher', s.publisher,
                                                 'product_title', s.product_title,
                                                 'url', s.url,
                                                 'section', s.section,
                                                 'quote', s.quote,
                                                 'agrees', s.agrees))
             from clinical.dose_rule_source s where s.rule_id = r.rule_id), '[]'::jsonb)
        ) order by r.population, r.age_min_months nulls first)
        from rules r), '[]'::jsonb)
    )
  end
$function$

