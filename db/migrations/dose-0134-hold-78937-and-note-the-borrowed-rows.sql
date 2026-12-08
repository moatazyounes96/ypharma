-- dose-0134: 78937 goes back to held, and the 8 borrowed-leaflet rows carry their status in writing.
--
-- 78937 Rani-F: dose-0133 wrote it against an adoption note inside EDA-34553. The tightened policy
-- is that a document asserting an owner ordered the adoption is not an owner order: an adoption
-- counts only with an independent record of it outside the file. No such record exists (searched
-- the message record; the only hit is this agent's own report). So the ingredient row is removed and
-- the row returns to off. Rule 335 itself is independent of that file: its sources are Antodine 20 mg
-- tablets (catalogue row 2274) and Famotin 40 mg tablets (row 1941).
--
-- The 8 borrowed-leaflet rows (58055, 58928, 59097, 79959, 79961, 80029, 82080, 82081) each open with
-- a notice naming a different product and an external source. None is an owner-ordered adoption, so
-- all 8 stay held. Five of them are diclofenac in forms the rule model refuses anyway.

delete from public.product_ingredients
 where product_id = 78937 and origin = 'adopted leaflet composition line';

update public.dose_product_map
   set ingredient_count = 0, is_combo = false, per_amount_text = 'tablet', rule_applies = false,
       form_note = '20 mg: the folder holds only an adopted Olgafam text (EDA-34553) for the Rani-F sachet, no Rani-F leaflet of its own. Held: a document asserting the owner ordered the adoption is not an owner order, and no independent record of the adoption exists. Rule 335 itself rests on Antodine 20 mg (catalogue row 2274) and Famotin 40 mg (row 1941), independent of that file.'
 where product_id = 78937;

update public.dose_product_map
   set form_note = coalesce(nullif(form_note, '') || ' ', '') || 'Held: the leaflet text is borrowed from another product (see its notice) and no owner-ordered adoption is recorded. The form is one the rule model refuses regardless, so it stays off even with an own leaflet.'
 where product_id in (79959, 79961, 80029, 82080, 82081);

update public.dose_product_map
   set form_note = coalesce(nullif(form_note, '') || ' ', '') || 'Held: the leaflet text is borrowed from another product (see its notice) and no owner-ordered adoption is recorded.'
 where product_id in (58055, 58928, 59097);

select product_id, rule_key, rule_applies, ingredient_count, left(form_note, 80) as note from public.dose_product_map where product_id in (78937, 79959, 58055, 59097) order by product_id;
select count(*) as rows_78937 from public.product_ingredients where product_id = 78937;
