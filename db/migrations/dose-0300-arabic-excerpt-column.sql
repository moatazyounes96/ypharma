-- dose-0300: the rule gets an Arabic excerpt, and the public view exposes it.
--
-- Why: main's instruction of 2026-12-08 19:37 EET. The card renders the source excerpt in the language of the card, but the
-- rule table carries a single source_quote, which is the English one, so the Arabic card showed an English quotation and the
-- app then laid it out right-to-left. Main's call: add source_quote_ar on the rule, expose it on the public view, and the app
-- picks by the card's language with the same fallback it already uses for frequency and notes.
--
-- The column is nullable and nothing is backfilled here: the Arabic excerpts are cut from each row's own dosage_ar, rule by
-- rule, in the migrations that follow, and a null keeps today's behaviour (fall back to the English excerpt) until then.
--
-- dose_rule_edit_reset fires on any update to the table, so the new column is already covered by the reset rule: writing an
-- Arabic excerpt will drop the rule to pending exactly like a write to the English one, and the approval has to be re-stated.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

alter table public.dose_rule add column if not exists source_quote_ar text;

create or replace view public.dose_rule_public as
SELECT id,
    ingredient_key,
    ingredient_label,
    route,
    indication,
    population,
    age_min_months,
    age_max_months,
    weight_min_kg,
    weight_max_kg,
    per,
    mg_per_kg_low,
    mg_per_kg_high,
    fixed_mg_low,
    fixed_mg_high,
    interval_hours,
    max_doses_per_day,
    max_single_mg,
    max_daily_mg,
    max_mg_per_kg_per_day,
    freq_en,
    freq_ar,
    note_en,
    note_ar,
    source_publisher,
    source_title,
    source_label_id,
    source_url,
    source_section,
    source_quote,
    source_retrieved,
    review_status,
    reviewed_by,
    reviewed_at,
    rule_scope,
    required_ingredient_count,
    dose_basis,
    doses_per_day_min,
    doses_per_day_max,
    indication_key,
    indication_en,
    indication_ar,
    condition_en,
    condition_ar,
    form_filter,
    strength_ratio,
    age_floor_assumed,
    weight_floor_kg,
    weight_floor_note,
    rules_version,
    ingredient_approved_by,
    ingredient_approved_at,
    unit_strength_mg,
    dose_unit,
    mg_per_m2_low,
    mg_per_m2_high,
    source_quote_ar
  FROM dose_rule
  WHERE review_status <> 'suspended'::text;

commit;

select count(*) as view_has_column from information_schema.columns
 where table_name='dose_rule_public' and column_name='source_quote_ar';

select count(*) as rules_with_arabic_excerpt from public.dose_rule where source_quote_ar is not null;
