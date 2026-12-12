-- dose-0344: a combination rule anchored to a component ratio may only serve a product whose own profile carries that
-- same ratio.
--
-- clinical.dose_rule.strength_ratio holds the component pair or triple a combination rule was written for ("500/2.5" for
-- metformin 500 mg with glibenclamide 2.5 mg). Until now api.product_dose ignored it, so every combination rule for a key
-- reached every product of that key: a patient holding metformin 500/2.5 was shown three regimens, two of which describe a
-- tablet they are not holding. This is the same rule as the strength gate of dose-0341 and the unit-count gate of
-- dose-0343, applied to the component axis: a rule may only serve a product whose composition the product itself asserts.
-- A product with no ratio on its profile is not served by a ratio-bearing rule, and reads as no_rule_for_this_strength.
--
-- Rules without a ratio are unaffected, so single-ingredient rules and combination rules that state "whichever strength is
-- dispensed" keep working exactly as they do today.
begin;
create or replace function api.product_dose(p_product_id uuid)
returns jsonb
language sql
stable security definer
set search_path to 'pg_catalog', 'public', 'pg_temp'
as $function$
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
  ), key_rules as (
    select r.*,
           case r.form_filter
             when 'oral_solid'  then (coalesce((select form_class from prof),'') = 'solid'
                                      and coalesce((select route_class from prof),'unknown') in ('oral','unknown'))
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
             else false
           end as form_matches,
           coalesce(r.freq_en,'') ~* '(tablet|capsule|caplet)' as unit_counting,
           ( coalesce(regexp_replace(r.strength_ratio,'\s','','g'),'') = ''
             or regexp_replace(r.strength_ratio,'\s','','g')
                = regexp_replace(coalesce((select strength_ratio from prof),''),'\s','','g') ) as ratio_matches
    from clinical.dose_rule r
    where r.review_status = 'approved'
      and ( r.ingredient_id = (select ingredient_id from prof)
            or (r.ingredient_id is null and r.ingredient_key = (select rule_key from prof)) )
  ), anchored as (
    select * from key_rules where unit_strength_mg is not null and ratio_matches
  ), matched as (
    select a.* from anchored a, ps
    where ps.sm is not null
      and a.form_matches
      and abs(a.unit_strength_mg - ps.sm) <= greatest(0.01, ps.sm * 0.005)
  ), fallback as (
    select k.* from key_rules k
    where k.unit_strength_mg is null
      and k.form_matches
      and k.ratio_matches
      and not exists (select 1 from matched)
      and ((select sm from ps) is not null or not k.unit_counting)
  ), rules as (
    select * from matched
    union all
    select * from fallback
  )
  select case
    when (select is_drug from p) is not true then
      jsonb_build_object('applies', false, 'reason', 'not_a_drug_department',
                         'product_id', p_product_id)
    when not exists (select 1 from prof) then
      jsonb_build_object('applies', false, 'reason', 'no_dose_profile',
                         'product_id', p_product_id)
    when not exists (select 1 from key_rules) then
      jsonb_build_object('applies', false, 'reason', 'no_approved_rule',
                         'product_id', p_product_id,
                         'profile', (select to_jsonb(prof) from prof))
    when (select sm from ps) is null
         and not exists (select 1 from rules) then
      jsonb_build_object('applies', false, 'reason', 'strength_unknown',
                         'product_id', p_product_id,
                         'available_strengths', (select jsonb_agg(distinct unit_strength_mg order by unit_strength_mg) from anchored),
                         'profile', (select to_jsonb(prof) from prof))
    when not exists (select 1 from rules)
         and exists (select 1 from key_rules
                     where form_matches and (unit_strength_mg is not null or strength_ratio is not null)) then
      jsonb_build_object('applies', false, 'reason', 'no_rule_for_this_strength',
                         'product_id', p_product_id,
                         'product_strength_mg', (select sm from ps),
                         'available_strengths', (select jsonb_agg(distinct unit_strength_mg order by unit_strength_mg) from anchored where form_matches),
                         'profile', (select to_jsonb(prof) from prof))
    when not exists (select 1 from rules) then
      jsonb_build_object('applies', false, 'reason', 'no_rule_for_this_form',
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
      'matched_by', case when exists (select 1 from matched) then 'strength' else 'form_fallback' end,
      'withheld', coalesce((select dose_withheld from prof), false),
      'withheld_reason', (select dose_withheld_reason from prof),
      'profile', (select to_jsonb(prof) from prof),
      'rule_count', (select count(*) from rules),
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
$function$;
comment on function api.product_dose(uuid) is
  'Dose card for one product. Strength comes from catalog.product.strength_value only, read in its own unit; a strength that is not a mass (percent, per ml, iu, mmol) counts as absent. A rule that carries a strength_ratio may serve only a product whose profile carries the same ratio, because that ratio is the composition the rule was written for. A rule serves a product only when dose_rule.form_filter matches the product form_class/route_class. Anchored rules win when their strength matches; otherwise the key''s unanchored rules serve. An unanchored rule whose text counts tablets or capsules may not serve a product that carries no mass strength, because a tablet count assumes a unit strength; such a product returns strength_unknown. An unanchored rule that states a weight-based or fixed mg dose, or a topical instruction, may serve it.';
commit;
