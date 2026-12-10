-- api-0001: the four dose endpoints the app reads, in the api schema of the unified project
-- (gofuuhfdiakhowisrlhi). Nothing here changes a row of data. It creates three views and flags a
-- fourth endpoint that cannot be written from this repository.
--
-- Author: build/measurement lane, 2026-12-09. Written from measurement of the clinical project's
-- live views (which the app reads today) and from the column names that db/migrations proves exist
-- on the base tables. It has NOT been applied anywhere, and it cannot be applied by an anon key:
-- it needs a role that can create objects in the api schema.
--
-- READ THIS BEFORE APPLYING
-- 1. Every column named below is either (a) measured from the clinical view the app reads today, or
--    (b) proven to exist on the base table by an insert column list in db/migrations. Two columns are
--    marked UNVERIFIED; if the pre-flight query reports them missing, delete that one line and the
--    view still satisfies the app.
-- 2. The base table names come from db/migrations (public.dose_rule, public.dose_rule_source,
--    public.dose_ingredient_approval, public.dose_product_map). They are not visible to an anon key
--    on the unified project, so their full column lists are unverified.
-- 3. Run the pre-flight section first. It prints the actual columns of the four base tables, so the
--    person applying this can diff them against what the views select without having measured
--    anything themselves.

-- =====================================================================================
-- PRE-FLIGHT (read-only, run as the owner before the DDL)
-- =====================================================================================
-- a) the columns that actually exist on the four base tables
--
--   select table_name, string_agg(column_name, ', ' order by ordinal_position) as columns
--     from information_schema.columns
--    where table_schema = 'public'
--      and table_name in ('dose_rule','dose_rule_source','dose_ingredient_approval','dose_product_map')
--    group by table_name order by table_name;
--
-- b) is there a duplicate product in the map table today? (the app takes row 0, so this is the
--    difference between a view that is safe and a view that is lucky)
--
--   select product_id, count(*) from public.dose_product_map group by product_id having count(*) > 1;
--
-- c) where does the release switch live? No file in db/migrations creates dose_calc_status, so its
--    source is unknown from here. Look for it with:
--
--   select n.nspname, c.relname, c.relkind from pg_class c join pg_namespace n on n.oid = c.relnamespace
--    where c.relname ilike '%calc_status%' or c.relname ilike '%dose_status%' or c.relname ilike '%release%';
--
-- =====================================================================================
-- 1. api.dose_product_public  (the per-product map; the app reads ten columns from it)
-- =====================================================================================
-- Trap 1, the one that would be silent: the app takes row 0 of whatever comes back. A duplicate
-- product_id does not error, it quietly picks one of the two, and the wrong pick is a wrong dose on
-- a screen. So this view is built to make a duplicate impossible to observe, not to rely on the base
-- table being clean today: DISTINCT ON collapses every product to exactly one row, and the ORDER BY
-- decides which row wins in a way a reader can predict (a row that applies a rule beats one that does
-- not; then the lowest product_id, which is a no-op inside a DISTINCT ON group). The better fix is a
-- unique constraint on public.dose_product_map(product_id); that is a DDL change to a table the dose
-- agent owns, so it is deliberately not done here. Pre-flight (b) says whether it is already clean.
--
-- Trap 3 also lives here: strength_mg_per_unit and concentration_mg_per_ml are cast straight through
-- with no coalesce. A null must stay null: the app reads null as "this product states no unit
-- strength", and 0 would mean "zero milligrams", which the rule ordering would then treat as a real
-- strength that matches nothing. Do not "tidy" these into coalesce(...,0).

create or replace view api.dose_product_public as
select distinct on (m.product_id)
       m.product_id::bigint            as product_id,
       m.rule_key                      as rule_key,
       m.ingredient_count              as ingredient_count,
       m.is_combo                      as is_combo,
       m.rule_applies                  as rule_applies,
       m.route_class                   as route_class,
       m.form_class                    as form_class,
       m.strength_ratio                as strength_ratio,
       m.strength_mg_per_unit          as strength_mg_per_unit,
       m.concentration_mg_per_ml       as concentration_mg_per_ml,
       m.form_note                     as form_note
  from public.dose_product_map m
 order by m.product_id, m.rule_applies desc nulls last;

comment on view api.dose_product_public is
  'One row per catalogue product_id, for the app''s dose screen. Row 0 is the only row the app reads.';

-- =====================================================================================
-- 2. api.dose_rule_public  (the rules; the app selects * and parses 44 of these columns)
-- =====================================================================================
-- The app asks for every column (select *), so the column set is the contract, not an order. These
-- are the 44 fields its parser reads, named exactly as it reads them. Columns the app never reads
-- (indication, per, source_label_id, source_retrieved, reviewed_by, reviewed_at, rule_scope,
-- required_ingredient_count, rules_version, ingredient_approved_by, ingredient_approved_at,
-- mg_per_m2_low, mg_per_m2_high) are intentionally left out: fewer columns exposed to anon is fewer
-- things to get wrong later. If the admin screen ever needs them, add them then.
--
-- Trap 3 again, in its second form: unit_strength_mg is passed through untouched. The app treats null
-- as "this rule states no unit strength, so it matches any pack" and a value as "this rule is for
-- that strength". coalesce(unit_strength_mg, 0) would silently turn every pack-matching rule into a
-- zero-milligram rule and the strength ordering would pick the wrong rule.
--
-- review_status is passed through, not filtered. A rule that is not approved must reach the app so the
-- app can say "rules exist but none is approved" instead of "no rule was written"; those are different
-- facts to a pharmacist. Do not add "where review_status = 'approved'" here.

create or replace view api.dose_rule_public as
select r.id                          as id,
       r.ingredient_key              as ingredient_key,
       r.ingredient_label            as ingredient_label,
       r.route                       as route,
       r.form_filter                 as form_filter,
       r.dose_unit                   as dose_unit,
       r.strength_ratio              as strength_ratio,
       r.unit_strength_mg            as unit_strength_mg,
       r.indication_key              as indication_key,
       r.indication_en               as indication_en,
       r.indication_ar               as indication_ar,
       r.condition_en                as condition_en,
       r.condition_ar                as condition_ar,
       r.population                  as population,
       r.dose_basis                  as dose_basis,
       r.doses_per_day_min           as doses_per_day_min,
       r.doses_per_day_max           as doses_per_day_max,
       r.age_min_months              as age_min_months,
       r.age_max_months              as age_max_months,
       r.age_floor_assumed           as age_floor_assumed,
       r.weight_min_kg               as weight_min_kg,
       r.weight_max_kg               as weight_max_kg,
       r.weight_floor_kg             as weight_floor_kg,
       r.weight_floor_note           as weight_floor_note,
       r.mg_per_kg_low               as mg_per_kg_low,
       r.mg_per_kg_high              as mg_per_kg_high,
       r.fixed_mg_low                as fixed_mg_low,
       r.fixed_mg_high               as fixed_mg_high,
       r.interval_hours              as interval_hours,
       r.max_doses_per_day           as max_doses_per_day,
       r.max_single_mg               as max_single_mg,
       r.max_daily_mg                as max_daily_mg,
       r.max_mg_per_kg_per_day       as max_mg_per_kg_per_day,
       r.freq_en                     as freq_en,
       r.freq_ar                     as freq_ar,
       r.note_en                     as note_en,
       r.note_ar                     as note_ar,
       r.source_title                as source_title,
       r.source_publisher            as source_publisher,
       r.source_url                  as source_url,
       r.source_section              as source_section,
       r.source_quote                as source_quote,
       r.source_quote_ar             as source_quote_ar,  -- UNVERIFIED: not in any insert list in db/migrations
       r.review_status               as review_status
  from public.dose_rule r;

comment on view api.dose_rule_public is
  'The dose rules, one row per rule. review_status travels with the rule on purpose: the app decides whether a rule may produce a number.';

-- =====================================================================================
-- 3. api.dose_approval_public  (per-ingredient approval; the app reads one row per ingredient)
-- =====================================================================================
-- rule_count and approved_count are counted from the rules themselves rather than stored, because a
-- stored count is the kind of number that goes stale the moment a rule is added. The app shows them
-- side by side ("3 of 3 rules approved"), so they must come from the same snapshot as the rules.
--
-- ingredient_label is taken from the rules, because dose_ingredient_approval has no label column.

create or replace view api.dose_approval_public as
select a.ingredient_key                                     as ingredient_key,
       (array_agg(r.ingredient_label order by r.id))[1]      as ingredient_label,
       count(r.id)::int                                     as rule_count,
       count(r.id) filter (where r.review_status = 'approved')::int as approved_count,
       a.rules_version                                      as rules_version,
       a.approved_by                                        as approved_by,
       a.approved_at                                        as approved_at
  from public.dose_ingredient_approval a
  left join public.dose_rule r on r.ingredient_key = a.ingredient_key
 group by a.ingredient_key, a.rules_version, a.approved_by, a.approved_at;

comment on view api.dose_approval_public is
  'One row per ingredient_key. Counts are counted, never stored, so they cannot disagree with the rules view.';

-- =====================================================================================
-- 4. api.dose_calc_status  --  NOT WRITTEN
-- =====================================================================================
-- Trap 2, and the reason this file has three views instead of four. The app reads this endpoint with
-- select=status&limit=1 and takes the first row; it is the release switch for the whole calculator, so
-- "one row, status text" is the entire contract. On the clinical project it returns exactly one row,
-- status = 'approved'.
--
-- No file in db/migrations creates or writes such a table or view, and it is not exposed to an anon
-- key on the unified project, so its source cannot be established from here. Writing it as a constant
-- ('approved') would be inventing a release switch that nothing can turn off, which is worse than
-- leaving it open: a switch that cannot be switched is not a switch. Pre-flight (c) finds the object;
-- once its name is known this endpoint is a one-line view, and it must be a view over that object, not
-- a literal.

-- =====================================================================================
-- VERIFICATION (run after the DDL, before telling anyone it is done)
-- =====================================================================================
-- Every statement below must be run as the app's own anon key, from outside the database, because the
-- point is that the app can read these and cannot write them. Replace <ref> and <anon> with the values
-- the app carries (they are in the CI secrets; do not paste them into a file).
--
--   curl -s -H "apikey: <anon>" -H "Accept-Profile: api" \
--        "https://<ref>.supabase.co/rest/v1/dose_product_public?product_id=eq.12&select=rule_key,ingredient_count,is_combo,rule_applies,route_class,form_class,strength_ratio,strength_mg_per_unit,concentration_mg_per_ml,form_note"
--     expect: exactly one row, the same values the clinical project returns for product 12
--
--   curl -s -H "apikey: <anon>" -H "Accept-Profile: api" \
--        "https://<ref>.supabase.co/rest/v1/dose_rule_public?ingredient_key=eq.ibuprofen&order=id"
--     expect: the same number of rows the clinical project returns for that ingredient
--
--   curl -s -H "apikey: <anon>" -H "Accept-Profile: api" \
--        "https://<ref>.supabase.co/rest/v1/dose_approval_public?ingredient_key=eq.pantoprazole&limit=1"
--     expect: one row, rule_count equal to the number of rules that ingredient has
--
--   and the row-0 trap, checked against the data rather than the view:
--   select product_id, count(*) from api.dose_product_public group by product_id having count(*) > 1;
--     expect: zero rows. If this ever returns a row, the DISTINCT ON stopped working and the app is
--     picking an arbitrary rule for that product.
