-- dose-0052: cotrimoxazole's 19 combination products were the same mapping gap, and the single-document worklist gets a
-- name and a count. No rule written.
--
-- Cotrimoxazole already has an approved combination rule, 208, written for the oral form with no strength ratio, so every
-- refused cotrimoxazole combination product matches it once the flag is on. Nineteen products switched on:
-- 396, 1308, 1465, 1943, 2107, 2576, 2724, 2878, 4263, 5807, 6058, 68506, 68520, 68521, 68525, 78976, 80064, 80118, 80928.
--
-- The single-document worklist, counted from the source table: 18 approved rules rest on fewer than two distinct
-- published documents. These are rules approved earlier on his instruction; none is touched here, and none is switched
-- off. They are named so the list can be worked through rather than staying a footnote:
--   amoxicillin 190, 191, 192
--   amoxicillin + clavulanic acid 193, 194, 195
--   cephalexin 202, 203, 228
--   pregabalin 261, 264, 265
--   gabapentin 245, 246
--   clarithromycin 206
--   metronidazole 207
--   cotrimoxazole 208
--   levofloxacin 254
-- The same list is in /downloads/dose-single-document-worklist-2026-12-08.csv.

update public.dose_product_map set rule_applies = true
where product_id in (396, 1308, 1465, 1943, 2107, 2576, 2724, 2878, 4263, 5807, 6058, 68506, 68520, 68521, 68525, 78976, 80064, 80118, 80928)
  and rule_key = 'cotrimoxazole' and is_combo and rule_applies = false and form_note is null;

-- Verification: products calculating rises by 19.
