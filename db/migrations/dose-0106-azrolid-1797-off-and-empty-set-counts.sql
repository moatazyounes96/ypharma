-- dose-0106: 1797 Azrolid switched off, and the stale ingredient_count on five empty-set rows recomputed.
--
-- Owner decision, relayed 2026-12-08 12:20:32 EET: "1797: switch it off. ... its own form field
-- describes two different products, so a card that prints for it may be printing for a pack nobody
-- can identify." 80117 (real 200 mg capsule pack, priced) and 80650 (real 500 mg tablet) stay ON:
-- a missing composition row makes them incomplete, not wrong, and their fix is a leaflet.
--
-- 1797's catalogue form field carries both "Film-coated tablets, oral" and "powder for oral
-- suspension", so it is a combined record whose pack cannot be identified. form_note is left
-- untouched here: it is user-facing, and its replacement text is pending the owner's approval.
--
-- ingredient_count was stale at 1 on five rows that have no product_ingredients rows at all
-- (verified against the live table). Recomputed to the real count of 0.

begin;

update public.dose_product_map
   set rule_applies = false
 where product_id = 1797
   and rule_applies;

update public.dose_product_map m
   set ingredient_count = 0,
       is_combo = false
 where m.product_id in (536, 78627, 80117, 1797, 80650)
   and not exists (select 1 from public.product_ingredients pi where pi.product_id = m.product_id)
   and (m.ingredient_count <> 0 or m.is_combo);

commit;
