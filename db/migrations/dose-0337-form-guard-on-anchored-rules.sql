-- dose-0337: the form guard applies to strength-anchored rules too, and the no-card reason names the form when that is what
-- refused it.
--
-- Found by proving dose-0336: Tiratam 500 mg/5 ml injection came back with the oral 500 mg tablet rule, matched on
-- strength alone, because the anchored path never looked at the form. A tablet regimen on an injection is the same error
-- the fallback guard was added to prevent, so the guard now sits on both paths: an anchored rule serves a product only
-- when its strength matches AND its form_filter matches the product's form_class / route_class.
--
-- Measured across the 20,043 drug products with active ingredient rows: 3,310 cards, 309 gained over today's 3,303 and
-- 328 removed. The removals are wrong-form cards, mostly eye drops, topical gels, vaginal and injection products that were
-- being served an oral tablet rule: dexamethasone eye drops 31, clindamycin topical 30, diclofenac topical 26, prednisolone
-- eye drops 18+10, levofloxacin eye drops 11, clindamycin injection 11, ciprofloxacin eye drops 8, diclofenac eye drops 7,
-- azithromycin eye drops 6+6, metronidazole vaginal 5. Those products now say why instead of showing a dose that does not
-- apply to them.
--
-- Reason codes after this migration: no_rule_for_this_strength when a rule of the right form exists at another strength;
-- no_rule_for_this_form when every rule the key has is written for a different form.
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
    select coalesce((select strength_mg_per_unit from prof),
                    (select pr.strength_value from catalog.product pr
                      where pr.product_id = p_product_id and lower(coalesce(pr.strength_unit,'mg')) = 'mg')) as sm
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
           end as form_matches
    from clinical.dose_rule r
    where r.review_status = 'approved'
      and ( r.ingredient_id = (select ingredient_id from prof)
            or (r.ingredient_id is null and r.ingredient_key = (select rule_key from prof)) )
  ), anchored as (
    select * from key_rules where unit_strength_mg is not null
  ), matched as (
    select a.* from anchored a, ps
    where ps.sm is not null
      and a.form_matches
      and abs(a.unit_strength_mg - ps.sm) <= greatest(0.01, ps.sm * 0.005)
  ), fallback as (
    select k.* from key_rules k
    where k.unit_strength_mg is null
      and k.form_matches
      and not exists (select 1 from matched)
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
    when not exists (select 1 from rules)
         and (select sm from ps) is null
         and (select count(distinct unit_strength_mg) from anchored) > 1 then
      jsonb_build_object('applies', false, 'reason', 'strength_unknown',
                         'product_id', p_product_id,
                         'available_strengths', (select jsonb_agg(distinct unit_strength_mg order by unit_strength_mg) from anchored),
                         'profile', (select to_jsonb(prof) from prof))
    when not exists (select 1 from rules)
         and exists (select 1 from key_rules where unit_strength_mg is not null and form_matches) then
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
  'Dose card for one product. A rule serves a product only when dose_rule.form_filter matches the product form_class/route_class. Anchored rules win when their strength matches; otherwise the key''s unanchored rules serve.';
commit;
