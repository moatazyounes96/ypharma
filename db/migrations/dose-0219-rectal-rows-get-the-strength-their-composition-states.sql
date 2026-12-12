-- dose-0219: the rectal rows get the strength their own composition states.
--
-- First block of the 669 missing-strength rows (main's coverage tranche, approved 2026-12-08 15:54).
-- Rectal goes first because all 23 of its rows are single-component and all state a per-suppository
-- figure, so the number in strength_mg_per_unit means one thing for every one of them.
--
-- Values are the catalogue's own composition rows:
--   diclofenac 100 mg - 804, 1065, 2874, 5423, 79118, 79547, 81077
--   diclofenac 25 mg - 1228, 1296, 2564, 3340, 54879, 83336
--   diclofenac 75 mg - 2553, 2577, 56006
--   diclofenac 50 mg - 3876
--   meloxicam 15 mg - 1701, 1755, 4613, 79811, 81818
-- 22 rows. Row 3010 is deliberately NOT written: its composition reads strength_value "12.5," against
-- per_amount "25 or 100 mg", two products' data in one row. That is a catalogue defect, not a missing
-- strength, and it goes on the list for the other side.
--
-- No rule is touched and no approval moves; the map only.
begin;
update public.dose_product_map set strength_mg_per_unit=100 where product_id in (804,1065,2874,5423,79118,79547,81077);
update public.dose_product_map set strength_mg_per_unit=25  where product_id in (1228,1296,2564,3340,54879,83336);
update public.dose_product_map set strength_mg_per_unit=75  where product_id in (2553,2577,56006);
update public.dose_product_map set strength_mg_per_unit=50  where product_id in (3876);
update public.dose_product_map set strength_mg_per_unit=15  where product_id in (1701,1755,4613,79811,81818);
commit;
select count(*) filter (where strength_mg_per_unit is not null) as filled, count(*) as total from public.dose_product_map where form_class='rectal' and rule_applies;
