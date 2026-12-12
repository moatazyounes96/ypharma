-- dose-0336: api.product_dose falls back to the key's unanchored rules, but only on a matching dosage form.
--
-- Why. dose-0331/0333/0334 anchored rules at single strengths, and the function then serves only the anchored rule whose
-- strength matches the product. 155 of the 214 approved rules carry no unit strength at all (they describe one regimen
-- covering a whole form), and the old function used them only when a key had no anchored rule whatsoever. One anchored
-- rule therefore silenced every unanchored sibling: paracetamol has 1 anchored (500 mg) and 8 unanchored, and 233
-- paracetamol products fell to no card; ibuprofen 1 and 3 with 99 products; fluconazole 1 and 7 with 28; clarithromycin
-- 1 and 1 with 25.
--
-- The fallback is form-guarded. clinical.dose_rule.form_filter already carries the form each rule's sources describe
-- (oral_solid 120, injection 34, oral_any 34, oral_liquid 20, rectal 4, inhalation 1, topical 1), and until now no
-- function read it. A fallback rule serves a product only when the rule's form_filter matches the product's own
-- form_class / route_class. Where that cannot be established the rule stays anchored-only and the card stays empty.
--
-- The anchored rule always wins when its strength matches; the fallback is only for a strength the key has no anchored
-- rule at.
--
-- Measured before applying, across the 20,043 drug products with active ingredient rows: 3,303 cards today; 309 products
-- gain a card and 269 lose one, net 3,343. The 269 are the reason for the guard: they were being served the wrong form's
-- regimen - levofloxacin eye drops on an oral tablet rule (11), prednisolone eye drops on an oral rule (10), ciprofloxacin
-- eye drops (8), diclofenac eye drops (7), azithromycin eye drops (6), metronidazole and clindamycin vaginal (5+5), and
-- aripiprazole injection on an oral rule (5). An empty card is the honest answer there.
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
         and exists (select 1 from key_rules where unit_strength_mg is null) then
      jsonb_build_object('applies', false, 'reason', 'no_rule_for_this_form',
                         'product_id', p_product_id,
                         'product_strength_mg', (select sm from ps),
                         'product_form_class', (select form_class from prof),
                         'product_route_class', (select route_class from prof),
                         'available_strengths', (select jsonb_agg(distinct unit_strength_mg order by unit_strength_mg) from anchored),
                         'profile', (select to_jsonb(prof) from prof))
    when not exists (select 1 from rules) then
      jsonb_build_object('applies', false, 'reason', 'no_rule_for_this_strength',
                         'product_id', p_product_id,
                         'product_strength_mg', (select sm from ps),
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
  'Dose card for one product. Anchored rules win when their strength matches; otherwise the key''s unanchored rules serve, but only where dose_rule.form_filter matches the product''s form_class/route_class.';
commit;
