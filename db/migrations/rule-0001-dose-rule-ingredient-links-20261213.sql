-- rule-0001: the 18 single-ingredient dose rules that lost their ingredient link.
--
-- Written 13 December 2026 from the owner's export (pharmadex-data-export-2026-12-13.zip, sha256
-- 5cf0cb7382740b7d2ab24df3b241d566c3fa913a712aa4d96b6ab2df5c4f4e47). Not run. Nothing here has
-- touched a database.
--
-- What the export showed: 64 of the 277 dose rules carry no ingredient_id. 46 of those are
-- rule_scope = 'combination' and that is by design - their own approval text says a combination has
-- no catalogue ingredient row, so the approval is recorded on the rule. The other 18 are
-- rule_scope = 'single_ingredient' and lost their link:
--
--   15, 16, 17, 18, 19, 20, 430, 431, 433, 438, 439, 440, 441, 442, 443, 444, 445, 446
--
-- None of the 18 carries inn_name or inn_name_ar, so the ingredient cannot be matched by name from
-- the rule row itself. The only route is the rule's own source sentence: the trade name it quotes ->
-- the product that carries it -> the active ingredient row on that product. That route needs the
-- live tables and a person's decision, which is why this file is a two-step patch and not an UPDATE.
--
-- READ THIS BEFORE RUNNING STEP 2. docs/DOSE-APPROVAL.md: editing a rule revokes its approval, and
-- adding one flips its whole ingredient to pending. So each of these 18 is a re-approval, not a
-- tidy-up. The owner has to decide each one, and the register has to record it the way the earlier
-- approvals did.
--
-- Column names below are the ones the export uses (dose_rule.rule_id, dose_rule.ingredient_id,
-- dose_rule.source_sentence, product_ingredients.trade_name_en, .ingredient_id, .role,
-- .strength_value, .strength_unit, .inn_name). Check them against the live schema before running:
-- this file was written from an export, not from the database.

-- ---------------------------------------------------------------------------------------------
-- STEP 1: candidates, read-only. Run this, read the rows, decide.
-- ---------------------------------------------------------------------------------------------
-- For each of the 18 rules, list every product whose trade name appears inside the rule's source
-- sentence, and every active ingredient row on those products with its strength, so the choice is
-- made against the leaflet's own numbers rather than a guess. A rule whose sentence names no trade
-- name in the catalogue comes back empty on purpose: those need a leaflet read, not a join.

with targets(rule_id) as (
    values (15),(16),(17),(18),(19),(20),(430),(431),(433),
           (438),(439),(440),(441),(442),(443),(444),(445),(446)
)
select t.rule_id,
       r.source_sentence,
       pi.product_id,
       pi.trade_name_en,
       pi.ingredient_id,
       pi.inn_name,
       pi.role,
       pi.position,
       pi.strength_value,
       pi.strength_unit,
       pi.per_amount
  from targets t
  join public.dose_rule r
    on r.rule_id = t.rule_id
  join public.product_ingredients pi
    on length(trim(pi.trade_name_en)) >= 4
   and position(lower(trim(pi.trade_name_en)) in lower(coalesce(r.source_sentence, ''))) > 0
 order by t.rule_id, pi.product_id, pi.position;

-- A second pass for the rules that came back empty: the sentence may quote the name in a form the
-- catalogue spells differently (a salt, a space, a capital). Widen the match deliberately, one rule
-- at a time, rather than loosening the join above for all of them.
--
-- select rule_id, source_sentence from public.dose_rule
--  where rule_id in (15,16,17,18,19,20,430,431,433,438,439,440,441,442,443,444,445,446)
--  order by rule_id;

-- ---------------------------------------------------------------------------------------------
-- STEP 2: the repair. Fill the values from step 1's decisions, then run inside a transaction.
-- ---------------------------------------------------------------------------------------------
-- One row per rule id that a person has decided. The <uuid> placeholders are deliberate: a rule with
-- a guessed ingredient is worse than a rule with none, because it prints a dose for the wrong drug.
--
-- begin;
--
-- update public.dose_rule r
--    set ingredient_id = v.ingredient_id
--   from (values
--          (15,  '<uuid>'::uuid),
--          (16,  '<uuid>'::uuid)
--          -- ... one line per decided rule, 18 in all
--        ) as v(rule_id, ingredient_id)
--  where r.rule_id = v.rule_id
--    and r.rule_scope = 'single_ingredient'      -- refuses to touch the 46 combination rules
--    and r.ingredient_id is null                 -- refuses to overwrite a link that appeared since
-- returning r.rule_id, r.ingredient_id;
--
-- -- The check before commit: every rule that was decided is linked, and no other rule moved.
-- select count(*) filter (where ingredient_id is null) as still_unlinked,
--        count(*)                                     as total
--   from public.dose_rule
--  where rule_scope = 'single_ingredient';
--
-- -- And the approval consequence, which is the point of the whole exercise:
-- --   each edited rule's review_status has to be set back to approved by the owner's own decision,
-- --   with reviewed_by and reviewed_at recording it, exactly as docs/DOSE-APPROVAL.md describes.
-- --   Until then the app's gate keeps those ingredients closed, which is the correct failure.
--
-- commit;

-- ---------------------------------------------------------------------------------------------
-- What this file cannot fix
-- ---------------------------------------------------------------------------------------------
-- 1. The 46 combination rules. They are not broken; they have no ingredient to point at. If a
--    combination card is ever to show a dose, the rule has to be keyed by its component set, which
--    is a schema question, not a data repair.
-- 2. Any of the 18 whose source sentence names no catalogue trade name. Those need a leaflet read
--    by a person, and the rule then gets its ingredient and its approval in the same act.
-- 3. The wider ingredient damage (the "Eau)" fragments and the whole-cell names). That is the
--    extractor parse, and it is a separate job: fixing these 18 links against a damaged ingredient
--    table would link rules to fragments.
