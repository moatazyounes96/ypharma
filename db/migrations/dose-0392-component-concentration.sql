-- 0392: the component concentration for a combination product.
--
-- A combination product's stored concentration is the total of its components (457 mg/5 ml = 91.4
-- mg/ml), but the dose rule doses one component (amoxicillin, 25 to 45 mg/kg/day). Dividing the
-- rule's mass by the total understated the volume by 12.5 percent on every amox/clav suspension.
--
-- The component concentration comes from the label's composition line, verified against the leaflet,
-- and is matched to a product by the label's own total and volume. Nothing is inferred by
-- subtracting clavulanate from a ratio. A product that matches no verified presentation gets null,
-- and the card then prints no volume rather than a wrong one.
--
-- Replay-safe: the table, the function and the resolver branch are all here.

create table if not exists clinical.amox_clav_presentation (total_mg numeric, volume_ml numeric, amox_mg numeric, clav_mg numeric, amox_mg_per_ml numeric, evidence_product_id uuid, evidence_text text);

insert into clinical.amox_clav_presentation
  (total_mg, volume_ml, amox_mg, clav_mg, amox_mg_per_ml, evidence_product_id, evidence_text)
values
  (457,    5, 400, 57,    80, '07030017-245f-492c-b700-b75740c5aa6b', 'Amoxicillin 400 mg + clavulanic acid 57 mg per 5 ml (Megamox composition line)'),
  (312.5,  5, 250, 62.5,  50, '009a1163-9f8b-4b1c-99ce-6e177dcb12a9', 'Amoxicillin 250 mg and clavulanic acid 62.5 mg per 5 ml (Magnabiotic composition line)'),
  (228.5,  5, 200, 28.5,  40, '198ac83f-3720-4711-8293-3b8d7b4d6aff', 'Amoxicillin 200 mg and clavulanic acid 28.5 mg per 5 ml (Amoclawin composition line)'),
  (156.25, 5, 125, 31.25, 25, '01082039-66d7-4b23-9c70-a59a9688cbf0', 'Amoxicillin 125 mg and clavulanic acid 31.25 mg per 5 ml (Augmentin composition line)'),
  -- 642.9 mg/5 ml is 600 + 42.9, so 120 mg/ml amoxicillin. Evidence is the Megamox ES leaflet, which
  -- states both masses for the 5 ml, not the arithmetic.
  (642.9, 5, 600, 42.9, 120, '3b5ebacc-0556-4b1a-b88e-a9bf0a2818ea', 'Powder for Oral Suspension (600 mg/42.9 mg per 5 mL): each 5 mL of reconstituted suspension contains 600 mg amoxicillin and 42.9 mg of clavulanic acid as the potassium salt (Megamox ES leaflet, description)')
on conflict do nothing;

CREATE OR REPLACE FUNCTION clinical.component_concentration_v1(p_product_id uuid)
 RETURNS numeric
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'pg_catalog', 'public', 'pg_temp'
AS $function$
  -- The concentration of the component the rule doses, for a combination product whose amoxicillin
  -- mass is stated on the label. Three label shapes count as evidence:
  --   1. a total and a volume ("457 mg/5 ml"), matched to a verified presentation;
  --   2. two component masses and a volume with a slash ("400 mg + 57 mg / 5 ml");
  --   3. two component masses then the volume ("400 mg + 57 mg + 5 ml"), which is the same statement
  --      with the volume after a plus. Shape 3 is accepted only when the pair is an amoxicillin/
  --      clavulanate ratio (4:1 or 7:1 within rounding) AND the larger mass is a standard amoxicillin
  --      strength. Anything else, including a string with a third mass, is not read at all: which two
  --      numbers are the pair is never inferred from position alone.
  with p as (
    select m.rule_key, m.form_class, cp.strength_display
    from clinical.product_dose_profile m
    join catalog.product cp using (product_id)
    where m.product_id = p_product_id
  ), parsed as (
    select rule_key, form_class,
      (regexp_match(strength_display, '^\s*([0-9]+(?:\.[0-9]+)?)\s*mg\s*/\s*([0-9]+(?:\.[0-9]+)?)\s*ml'))[1]::numeric total_mg,
      (regexp_match(strength_display, '^\s*([0-9]+(?:\.[0-9]+)?)\s*mg\s*/\s*([0-9]+(?:\.[0-9]+)?)\s*ml'))[2]::numeric total_vol,
      (regexp_match(strength_display, '^\s*([0-9]+(?:\.[0-9]+)?)\s*mg\s*\+\s*([0-9]+(?:\.[0-9]+)?)\s*mg\s*/\s*([0-9]+(?:\.[0-9]+)?)\s*ml\s*$'))[1]::numeric pair_amox,
      (regexp_match(strength_display, '^\s*([0-9]+(?:\.[0-9]+)?)\s*mg\s*\+\s*([0-9]+(?:\.[0-9]+)?)\s*mg\s*/\s*([0-9]+(?:\.[0-9]+)?)\s*ml\s*$'))[2]::numeric pair_clav,
      (regexp_match(strength_display, '^\s*([0-9]+(?:\.[0-9]+)?)\s*mg\s*\+\s*([0-9]+(?:\.[0-9]+)?)\s*mg\s*/\s*([0-9]+(?:\.[0-9]+)?)\s*ml\s*$'))[3]::numeric pair_vol,
      (regexp_match(strength_display, '^\s*([0-9]+(?:\.[0-9]+)?)\s*mg\s*\+\s*([0-9]+(?:\.[0-9]+)?)\s*mg\s*\+\s*([0-9]+(?:\.[0-9]+)?)\s*ml\s*$'))[1]::numeric plus_amox,
      (regexp_match(strength_display, '^\s*([0-9]+(?:\.[0-9]+)?)\s*mg\s*\+\s*([0-9]+(?:\.[0-9]+)?)\s*mg\s*\+\s*([0-9]+(?:\.[0-9]+)?)\s*ml\s*$'))[2]::numeric plus_clav,
      (regexp_match(strength_display, '^\s*([0-9]+(?:\.[0-9]+)?)\s*mg\s*\+\s*([0-9]+(?:\.[0-9]+)?)\s*mg\s*\+\s*([0-9]+(?:\.[0-9]+)?)\s*ml\s*$'))[3]::numeric plus_vol
    from p
  )
  select t.amox_mg_per_ml
  from parsed
  join clinical.amox_clav_presentation t
    on parsed.rule_key = 'amoxicillin_clavulanate'
   and parsed.form_class = 'liquid'
   and (
        (abs(t.total_mg - parsed.total_mg) <= 0.6 and t.volume_ml = parsed.total_vol)
     or (abs(t.amox_mg - parsed.pair_amox) <= 0.6 and abs(t.clav_mg - parsed.pair_clav) <= 0.6 and t.volume_ml = parsed.pair_vol)
     or (abs(t.amox_mg - parsed.plus_amox) <= 0.6 and abs(t.clav_mg - parsed.plus_clav) <= 0.6 and t.volume_ml = parsed.plus_vol)
   )
  limit 1;
$function$



grant execute on function clinical.component_concentration_v1(uuid) to anon, authenticated;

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
          -- its components, while the rule doses one component (amoxicillin 25 mg/kg against a 457/5
          -- pack whose amoxicillin is 80 mg/ml, not the 91.4 total). Dividing by the total underdoses
          -- by the other component's share, so no combination product prints a volume until the
          -- component concentration is read from its own composition line.
          when clinical.component_concentration_v1(p_product_id) is not null
           and coalesce((select ingredient_count from prof), 1) > 1
          then jsonb_build_object(
            'strength_kind', 'component_concentration',
            'concentration_mg_per_ml', clinical.component_concentration_v1(p_product_id),
            'strength_mass_mg', null,
            'dose_conversions', coalesce((
              select jsonb_agg(jsonb_build_object(
                'rule_id', r.rule_id,
                'dose_mg_low', r.fixed_mg_low,
                'dose_mg_high', r.fixed_mg_high,
                'volume_ml_low', round(r.fixed_mg_low / clinical.component_concentration_v1(p_product_id), 2),
                'volume_ml_high', round(coalesce(r.fixed_mg_high, r.fixed_mg_low) / clinical.component_concentration_v1(p_product_id), 2),
                'display_en', clinical.dose_display_v1(r.fixed_mg_low, r.fixed_mg_high, clinical.component_concentration_v1(p_product_id), 'en'),
                'display_ar', clinical.dose_display_v1(r.fixed_mg_low, r.fixed_mg_high, clinical.component_concentration_v1(p_product_id), 'ar')
              ) order by r.rule_id)
              from rules r where r.fixed_mg_low is not null), '[]'::jsonb))
          when (select kind_eff from sf) = 'concentration_ratio'
           and coalesce((select ingredient_count from prof), 1) = 1
           and (select concentration_mg_per_ml from sf) > 0
           -- a rule with no anchor (Exprofexir's 400-800 mg IV rule) still converts: the mass comes
           -- from the rule's own per-dose figure and the concentration from the product, so the
           -- anchor is not required for a volume to be printed.
           and (exists (select 1 from conc_matched)
                or exists (select 1 from rules where unit_strength_mg is null))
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
$function$


create or replace function clinical.component_label_v1(p_product_id uuid, p_lang text)
returns text language sql stable security definer
set search_path to 'pg_catalog','public','pg_temp' as $f$
  -- The component the rule doses, named, so a card that divides by a component concentration can
  -- say which component it means. Today the verified set is amoxicillin in amox/clav suspensions.
  select case when clinical.component_concentration_v1(p_product_id) is null then null
              when p_lang = 'ar' then 'أموكسيسيلين'
              else 'amoxicillin' end;
$f$;
grant execute on function clinical.component_label_v1(uuid, text) to anon, authenticated;


create or replace view api.dose_product_public as
 SELECT product_id,
    rule_key,
    ingredient_count,
    is_combo,
    rule_applies,
    route_class,
    form_class,
    strength_ratio,
    strength_mg_per_unit,
    concentration_mg_per_ml,
    form_note,
    dose_concentration_mg_per_ml,
    dose_strength_mass_mg,
    dose_strength_is_concentration,
    pid,
    clinical.component_label_v1(pid, 'en'::text) AS dose_concentration_component_en,
    clinical.component_label_v1(pid, 'ar'::text) AS dose_concentration_component_ar
   FROM ( SELECT DISTINCT ON ((l.value)::bigint) (l.value)::bigint AS product_id,
            m.rule_key,
            m.ingredient_count,
            m.is_combo,
            ((api.product_dose(m.product_id) ->> 'applies'::text))::boolean AS rule_applies,
            m.route_class,
            m.form_class,
            m.strength_ratio,
            m.strength_mg_per_unit,
                CASE
                    WHEN (m.ingredient_count > 1) THEN clinical.component_concentration_v1(m.product_id)
                    ELSE m.concentration_mg_per_ml
                END AS concentration_mg_per_ml,
            m.form_note,
                CASE
                    WHEN (m.ingredient_count > 1) THEN clinical.component_concentration_v1(m.product_id)
                    ELSE f.concentration_mg_per_ml
                END AS dose_concentration_mg_per_ml,
                CASE
                    WHEN (m.ingredient_count > 1) THEN NULL::numeric
                    ELSE f.mass_mg
                END AS dose_strength_mass_mg,
                CASE
                    WHEN (m.ingredient_count > 1) THEN (clinical.component_concentration_v1(m.product_id) IS NOT NULL)
                    ELSE (f.kind_eff = 'concentration_ratio'::text)
                END AS dose_strength_is_concentration,
            m.product_id AS pid
           FROM ((clinical.product_dose_profile m
             JOIN catalog.product_identifier l ON (((l.product_id = m.product_id) AND (l.scheme = 'legacy_row_id'::text))))
             CROSS JOIN LATERAL ( SELECT s.concentration_mg_per_ml,
                    s.mass_mg,
                    COALESCE(( SELECT pr.strength_kind
                           FROM catalog.product pr
                          WHERE (pr.product_id = m.product_id)), s.kind, 'per_unit_mass'::text) AS kind_eff
                   FROM clinical.strength_facts_v1(m.product_id) s(kind, concentration_mg_per_ml, mass_mg, source)) f)
          WHERE (l.value ~ '^[0-9]+$'::text)
          ORDER BY (l.value)::bigint, (api.product_dose(m.product_id) ->> 'applies'::text) DESC NULLS LAST) v;

grant select on api.dose_product_public to anon, authenticated;
