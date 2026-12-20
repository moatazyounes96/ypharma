-- dose-0097: the 36 rows the catalogue itself labels as excipients are deleted
--
-- Authority: main agent message 2026-12-08 11:59 EET, "Delete them, on the label, with the backup."
-- Reasoning main accepted: the origin field on each row literally reads "excipient - NOT an ...",
-- which is the catalogue's own statement about the row, not an inference from its name, and none of
-- the nine products loses an active ingredient.
--
-- The nine products, and what the catalogue labels as their excipients:
--   69476  Clinacyn       Lactose monohydrate, Maize starch, Talc, Magnesium stearate
--   69477  Clinacyn       Lactose monohydrate, Maize starch, Talc, Magnesium stearate
--   69478  Clindacin      Lactose monohydrate, Maize starch, Talc, Magnesium stearate
--   69482  Clindacin Adco Lactose monohydrate, Maize starch, Talc, Magnesium stearate
--   69483  Clindacin Adco Lactose monohydrate, Maize starch, Talc, Magnesium stearate
--   69485  Clindacin      Lactose monohydrate, Maize starch, Talc, Magnesium stearate
--   71599  Esomelodan     Edetate disodium, Sodium hydroxide
--   76539  Yaty Verfe     Xylitol, Sucrose, Sucralose, Xanthan gum, Flavourings
--   76540  Yaty Verfe     Xylitol, Sucrose, Sucralose, Xanthan gum, Flavourings
--
-- Backup of all 36 full rows plus the map rows before the change: /downloads/dose-0097-backup.json
-- No leaflet exists for any of the four brands (Clinacyn, Clindacin, Clindacin Adco, Esomelodan,
-- Yaty Verfe) in the Drive leaflet set, so the label is the evidence. The nine are added to the
-- catalogue side's leaflet list, not because the deletion needs them, but to confirm nothing else
-- is missing from their composition.
--
-- effect: ingredient_count and is_combo recomputed for all nine; 71599 moves 3 -> 1 (and is_combo
-- true -> false), 76539 and 76540 move 5 -> 2 (is_combo stays true), the other six are already 1.
-- rule_applies is unchanged (true) on all nine. The labelled count goes 36 -> 0, which satisfies the
-- closing condition recorded in dose-0086, so the constraint is validated here in the same session.

begin;

delete from product_ingredients where origin ilike 'excipient%';

with cnt as (
  select p.product_id, count(*) n
  from product_ingredients p
  where p.product_id in (69476,69477,69478,69482,69483,69485,71599,76539,76540)
  group by 1
)
update dose_product_map m
set ingredient_count = cnt.n, is_combo = (cnt.n > 1)
from cnt where m.product_id = cnt.product_id;

commit;

alter table product_ingredients validate constraint product_ingredients_no_excipient_row;
