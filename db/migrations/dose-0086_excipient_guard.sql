-- dose-0086: a guard that stops an excipient becoming an ingredient row, plus a standing audit for anything that gets
-- past it.
--
-- Approval basis: his instruction on 2026-12-08 after the excipient audit ("write the guard ... a row whose catalogue
-- label says excipient may not exist in product_ingredients. Enforce it as a check the pipeline cannot bypass, and add
-- the audit query as a standing check that reports any that appear anyway"), from his verified number +201010012564.
--
-- PART A is safe to apply at any time: it only reads.
create or replace view public.dose_excipient_audit as
  select 'labelled excipient in the ingredient table'::text as finding,
         pi.product_id, pi.position, pi.ingredient_en, pi.strength_value, pi.strength_unit, pi.origin
    from public.product_ingredients pi
   where pi.origin ilike 'excipient%'
  union all
  select 'capsule or tablet excipient on an injection',
         pi.product_id, pi.position, pi.ingredient_en, pi.strength_value, pi.strength_unit, pi.origin
    from public.product_ingredients pi
    join public.dose_product_map m on m.product_id = pi.product_id
   where (m.form_class = 'injection' or m.route_class = 'injection')
     and lower(pi.ingredient_en) ~ '(lactose|starch|cellulose|stearate|talc|titanium dioxide|sucrose|povidone|croscarmellose|hypromellose|silicon dioxide|lauryl|tartrazine|gelatin|crospovidone)';

-- PART B is the guard itself. It installs as NOT VALID: from the moment it lands it refuses any new insert or update
-- whose origin says excipient, while the 36 legacy rows already in the table stay until their leaflets arrive. That is
-- deliberate - a guard that grandfathers the existing mess silently would hide what it is meant to catch, so the audit
-- view above keeps reporting those 36 by name.
alter table public.product_ingredients
  add constraint product_ingredients_no_excipient_row
  check (origin is null or origin not ilike 'excipient%') not valid;

-- CLOSING CONDITION, written down rather than remembered:
--   when  select count(*) from public.product_ingredients where origin ilike 'excipient%';
--   returns 0 - that is, the last of the 36 clindamycin, esomeprazole and omeprazole-bicarbonate rows has cleared on
--   its leaflet - run:
--     alter table public.product_ingredients validate constraint product_ingredients_no_excipient_row;
--   and the first finding of public.dose_excipient_audit goes to zero. Until then that view is the proof the 36 have
--   not been forgotten.

-- APPLIED 2026-12-08 11:47 EET, over the Postgres pooler (aws-0-eu-central-1.pooler.supabase.com:6543,
-- user postgres.vrbpheasgvcfutedohlo, sslmode=require), once main confirmed DDL is possible again.
-- Verified after applying:
--   pg_constraint: product_ingredients_no_excipient_row exists, convalidated = false (NOT VALID, as designed);
--   public.dose_excipient_audit returns 36 findings, all of them the labelled-excipient rows;
--   select count(*) from product_ingredients where origin ilike 'excipient%' = 36;
--   direction test 1: a row with origin 'leaflet composition line' inserted, then rolled back - the guard
--     does not block normal writes;
--   direction test 2: a row with origin 'excipient sweep test' was refused with
--     'violates check constraint "product_ingredients_no_excipient_row"', then rolled back - the guard bites;
--   no test rows left behind.
-- The closing condition above still stands: when the labelled count reaches 0, run VALIDATE CONSTRAINT and
-- the first finding of the audit view goes to zero.
