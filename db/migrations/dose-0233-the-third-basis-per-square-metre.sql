-- dose-0233: the third dose basis - per square metre of body surface.
--
-- The app now takes a height, computes BSA by Mosteller, and needs a rule that can state a dose in
-- mg per m2. Nothing else about the rule changes: the numbers sit in mg_per_m2_low / mg_per_m2_high and
-- the rule marks its basis with dose_basis = 'per_m2', the names the build side is coding against.
--
-- Two consequences worth stating, because the schema was already using dose_basis for something else:
--
--   1. dose_basis already carried the per-dose / per-day distinction ('per_day', 'per_dose', plus the
--      older 'day' / 'dose' spellings) and the shipping resolver reads it that way
--      (ClinicalReference line 73: isPerDay = doseBasis == "per_day"). A per-m2 rule cannot use
--      dose_basis for both meanings, so for these rules the per-dose / per-day split comes from the
--      `per` column ('day' or 'dose'), which the view already exposes. The check below makes that
--      compulsory: no per-m2 rule can be written without per set. The column carries two spellings
--      already ('day'/'per_day', 'dose'/'per_dose'), so the check accepts all four; the resolver treats
--      day and per_day as one value and dose and per_dose as the other.
--
--   2. A rule states exactly one amount basis. fixed_mg_low, mg_per_kg_low and mg_per_m2_low cannot be
--      combined on one row; the resolver would otherwise have two answers and no rule for which wins.
--
-- No rule is written here. The first per-m2 rule will be the Egyptian acyclovir paediatric regimen,
-- written deliberately with the leaflet sentence in hand.
begin;

alter table public.dose_rule
  add column if not exists mg_per_m2_low numeric,
  add column if not exists mg_per_m2_high numeric;

comment on column public.dose_rule.mg_per_m2_low is
  'Dose in mg per square metre of body surface area, low end. Set together with dose_basis = ''per_m2''. The resolver multiplies this by the BSA the screen computed (Mosteller). When the basis is per_m2 and no height is present the resolver must refuse and print the refusal on the dose line, never fall back to a weight-based estimate.';
comment on column public.dose_rule.mg_per_m2_high is
  'Dose in mg per square metre of body surface area, high end. Null means the rule states a single point (low is the dose).';

-- Both ends or neither, positive, and the high end not below the low end.
alter table public.dose_rule drop constraint if exists dose_rule_m2_pair;
alter table public.dose_rule add constraint dose_rule_m2_pair check (
  (mg_per_m2_low is null and mg_per_m2_high is null)
  or (mg_per_m2_low is not null and mg_per_m2_low > 0
      and (mg_per_m2_high is null or mg_per_m2_high >= mg_per_m2_low))
);

-- One amount basis per rule: per m2 excludes the fixed milligram and the per-kilogram bands.
alter table public.dose_rule drop constraint if exists dose_rule_one_amount_basis;
alter table public.dose_rule add constraint dose_rule_one_amount_basis check (
  not (mg_per_m2_low is not null and (mg_per_kg_low is not null or fixed_mg_low is not null))
);

-- A per-m2 rule says so in dose_basis.
alter table public.dose_rule drop constraint if exists dose_rule_m2_basis_label;
alter table public.dose_rule add constraint dose_rule_m2_basis_label check (
  mg_per_m2_low is null or dose_basis = 'per_m2'
);

-- ... and still says whether the figure is per dose or per day, in `per`.
alter table public.dose_rule drop constraint if exists dose_rule_m2_per;
alter table public.dose_rule add constraint dose_rule_m2_per check (
  mg_per_m2_low is null or per in ('day', 'dose', 'per_day', 'per_dose')
);

-- The app reads the view, not the table, so the two new fields have to be on it.
create or replace view public.dose_rule_public as
select id, ingredient_key, ingredient_label, route, indication, population,
       age_min_months, age_max_months, weight_min_kg, weight_max_kg, per,
       mg_per_kg_low, mg_per_kg_high, fixed_mg_low, fixed_mg_high,
       interval_hours, max_doses_per_day, max_single_mg, max_daily_mg, max_mg_per_kg_per_day,
       freq_en, freq_ar, note_en, note_ar,
       source_publisher, source_title, source_label_id, source_url, source_section, source_quote,
       source_retrieved, review_status, reviewed_by, reviewed_at,
       rule_scope, required_ingredient_count,
       dose_basis, doses_per_day_min, doses_per_day_max,
       indication_key, indication_en, indication_ar, condition_en, condition_ar,
       form_filter, strength_ratio, age_floor_assumed, weight_floor_kg, weight_floor_note,
       rules_version, ingredient_approved_by, ingredient_approved_at, unit_strength_mg, dose_unit,
       mg_per_m2_low, mg_per_m2_high
  from public.dose_rule;

commit;

select count(*) as rules_total,
       count(*) filter (where mg_per_m2_low is not null) as per_m2_rules
  from public.dose_rule;

select column_name, data_type from information_schema.columns
 where table_name = 'dose_rule_public' and column_name in ('mg_per_m2_low','mg_per_m2_high','per','dose_basis')
 order by column_name;
