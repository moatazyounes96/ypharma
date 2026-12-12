-- Catalogue guard: an ingredient row must be a substance name, not a composition cell.
--
-- Why this exists: two defect classes reached catalog.product_ingredient from an ingester that is
-- not in version control, and both are the same missing guard - a text cell that is not a single
-- substance was accepted as an ingredient name. One arrived as a cosmetics shade list ("L364",
-- "M01N"), the other as a composition sentence ("2.5%) 2- Water 3- Cyclopentasiloxane ...").
--
-- The rules below are shape rules, and shape rules cannot separate the two defect classes from
-- legitimate long names: 454 rows today are neither defect and still match a shape (long IUPAC
-- names, "Vitamin B12 1000 mcg", plant extracts with a percentage). So this query is a baseline
-- check, not a zero check: the flagged set is committed as ingredient-name-baseline.csv, and the
-- test fails when the set grows.
--
-- Run it against the clinical catalogue:
--   psql "$CATALOG_URL" -At -F $'\t' -f db/catalogue-guard/ingredient-name-guard.sql
with flagged as (
  select i.ingredient_id::text as ingredient_id,
         i.inn_name,
         case
           when i.inn_name ~ '%' then 'contains a percentage'
           when i.inn_name ~ '[0-9]\s*[-)]\s*[A-Za-z]' then 'numbered list separator'
           when length(i.inn_name) > 60 then 'longer than 60 characters'
           when i.inn_name ~ '^[A-Za-z]{0,3}[- ]?[0-9]{1,4}[A-Za-z]?\)?$' then 'shade or shelf code'
         end as reason
  from catalog.ingredient i
)
select ingredient_id, inn_name, reason
from flagged
where reason is not null
order by inn_name;
