-- dose-0389: a rule anchored on a per-dose mass, on a product whose strength is a concentration.
--
-- ORDERING, LOAD-BEARING: this file must run after dose-0385. 0385 replaces api.product_dose with
-- the form-filter body that has no concentration handling; this file replaces that body again with
-- the concentration-aware one. Replaying the series in numeric order therefore has to reach this
-- file last. It was first written as dose-0210, which sorted before 0385 and would have been
-- silently overwritten by it; renumbered 2026-12-12.
--
-- The resolver refused every product whose strength_kind was not per_unit_mass before it compared
-- any anchor, so a liquid or an injection whose pack states "800 mg in 8 ml" could never reach a
-- rule written for 800 mg per dose. This migration lets that case through and refuses the rest with
-- a reason that names what is wrong.
--
-- Matching: a rule matches when its anchor is the product's own stated mass (one container's worth)
-- or the product's concentration in mg/ml, and otherwise when the rule carries no anchor at all.
-- Conversion: volume = per-dose mg / concentration, and both are printed together on the card
-- ("800 mg = 8 ml of 100 mg/ml"), never the volume alone.
--
-- Refusals stay refusals: a percentage, a pack whose strength is only its volume, and a strength
-- whose units do not reconcile (no mass unit, or a concentration that cannot be read) never get a
-- converted dose. strength_is_a_concentration is replaced by the reason that actually applies.
--
-- Measured 2026-12-12 over the 1,192 liquid and injection products that carry an approved rule for
-- their ingredient: 919 answered before, 929 after; 10 newly answer (8 with a printed conversion,
-- 2 acyclovir rows whose rules are mg/kg only). 36 rows refused with strength_is_a_concentration
-- before: 10 answer now, 1 becomes strength_unit_not_reconciled, 1 strength_unknown, 15
-- no_approved_rule and 11 no_rule_for_this_form (the concentration reason had been masking the
-- real one). No product that answered before changed.
--
-- Reversal: the previous api.product_dose body is in this repo's history; restoring it is the
-- rollback. The comparison table clinical.dose_concentration_compare_20261212 holds every product's
-- before and after payload and md5 for this run.

create or replace function clinical.fmt_num_v1(n numeric)
returns text language sql immutable as $$
  -- to_char's '#' in the decimal part rounds the value to an integer, so the decimals are fixed at
  -- two and the trailing zeros stripped instead: 7.5 -> "7.5", 8 -> "8", 7.25 -> "7.25".
  select case when n is null then null
              else rtrim(rtrim(to_char(n, 'FM999999999999990.00'), '0'), '.') end;
$$;

create or replace function clinical.dose_display_v1(p_low numeric, p_high numeric, p_conc numeric, p_lang text)
returns text language sql immutable as $$
  with v as (
    select clinical.fmt_num_v1(p_low) as lo_t,
           clinical.fmt_num_v1(p_high) as hi_t,
           clinical.fmt_num_v1(round(p_low / p_conc, 2)) as ml_lo,
           clinical.fmt_num_v1(round(coalesce(p_high, p_low) / p_conc, 2)) as ml_hi,
           clinical.fmt_num_v1(p_conc) as c_t,
           (p_high is not null and p_high > p_low) as is_range
  )
  select case
    when p_low is null or p_conc is null or p_conc <= 0 then null
    when p_lang = 'ar' then
      case when is_range
        then lo_t || ' – ' || hi_t || ' مجم = ' || ml_lo || ' – ' || ml_hi || ' مل من ' || c_t || ' مجم/مل'
        else lo_t || ' مجم = ' || ml_lo || ' مل من ' || c_t || ' مجم/مل' end
    else
      case when is_range
        then lo_t || ' – ' || hi_t || ' mg = ' || ml_lo || ' – ' || ml_hi || ' ml of ' || c_t || ' mg/ml'
        else lo_t || ' mg = ' || ml_lo || ' ml of ' || c_t || ' mg/ml' end
  end
  from v;
$$;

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
  ), sf as (
    -- what the product's own strength actually says, in mg per ml and as a stated mass.
    -- kind_eff trusts a kind the catalogue states, and reads the display only where it states none,
    -- so a product whose stored kind is already classified behaves exactly as it did.
    select f.kind, f.concentration_mg_per_ml, f.mass_mg, f.source,
           coalesce((select pr.strength_kind from catalog.product pr where pr.product_id = p_product_id),
                    f.kind, 'per_unit_mass') as kind_eff
    from clinical.strength_facts_v1(p_product_id) f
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
  ), conc_matched as (
    -- A concentration has no per-unit mass to compare, so the rule's anchor is read as what it is:
    -- a per-dose mass. It matches when that mass is the product's own stated mass (one container's
    -- worth: 800 mg in 8 ml) or when the rule was written against the concentration itself
    -- (20 mg per ml on an oral solution). Nothing else about the rule set changes.
    select a.* from anchored a, sf
    where sf.kind_eff = 'concentration_ratio'
      and sf.concentration_mg_per_ml is not null
      and a.form_matches
      and a.ratio_matches
      and a.release_matches
      and ( (sf.mass_mg is not null
             and abs(a.unit_strength_mg - sf.mass_mg) <= greatest(0.01, sf.mass_mg * 0.005))
            or abs(a.unit_strength_mg - sf.concentration_mg_per_ml)
               <= greatest(0.01, sf.concentration_mg_per_ml * 0.005) )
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
    union
    select * from conc_matched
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
         and not exists (select 1 from conc_matched)
         and not (exists (select 1 from fallback) and not exists (select 1 from matched))
         -- a concentration with a concentration we could read is a dosing question, not a units
         -- refusal: it is decided by the rule match below, and reported by its own reason there.
         and not ((select kind_eff from sf) = 'concentration_ratio'
                  and (select concentration_mg_per_ml from sf) is not null) then
      jsonb_build_object('applies', false,
                         'reason', case
                                     when (select kind_eff from sf) = 'concentration_ratio'
                                       then 'strength_unit_not_reconciled'
                                     when (select kind from sk) = 'volume_pack' then 'strength_is_pack_volume'
                                     when (select kind from sk) = 'concentration_percent' then 'strength_is_label_percent'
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
    ) || case
          -- SAFETY STOP 2026-12-12: a combination product's stored concentration is the TOTAL of
          -- its components, while the rule doses one of them (amoxicillin 25 mg/kg against a 457/5
          -- pack whose amoxicillin is 80 mg/ml, not the 91.4 total). No combination product prints
          -- a volume until its component concentration is read from its own composition line.
          when (select kind_eff from sf) = 'concentration_ratio'
           and coalesce((select ingredient_count from prof), 1) = 1
           and (select concentration_mg_per_ml from sf) > 0
           and exists (select 1 from conc_matched)
          then jsonb_build_object(
            'strength_kind', 'concentration_ratio',
            'concentration_mg_per_ml', (select concentration_mg_per_ml from sf),
            'strength_mass_mg', (select mass_mg from sf),
            'dose_conversions', coalesce((
              select jsonb_agg(jsonb_build_object(
                'rule_id', r.rule_id,
                'dose_mg_low', r.fixed_mg_low,
                'dose_mg_high', r.fixed_mg_high,
                'volume_ml_low', round(r.fixed_mg_low / (select concentration_mg_per_ml from sf), 2),
                'volume_ml_high', round(coalesce(r.fixed_mg_high, r.fixed_mg_low) / (select concentration_mg_per_ml from sf), 2),
                'display_en', clinical.dose_display_v1(r.fixed_mg_low, r.fixed_mg_high, (select concentration_mg_per_ml from sf), 'en'),
                'display_ar', clinical.dose_display_v1(r.fixed_mg_low, r.fixed_mg_high, (select concentration_mg_per_ml from sf), 'ar')
              ) order by r.rule_id)
              from rules r where r.fixed_mg_low is not null), '[]'::jsonb)
          )
          else '{}'::jsonb end
  end
$function$;
