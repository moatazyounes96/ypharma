-- dose-0085: the excipient rows that were carrying a strength are removed from product_ingredients.
--
-- Approval basis: his WhatsApp message from his verified number +201010012564, 2026-12-08 09:55:32 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E4MkVGQzU1Qzk0RTU0QkJDMTYA ("صلح كله") for the catalogue repair, and the
-- instruction that followed the audit: a row the catalogue itself marks as an excipient is not an active, so no
-- leaflet is needed to remove it; anything added back does need one.
--
-- What was removed, 257 rows on 224 products, every one logged in /downloads/dose-ingredient-row-changes-2026-12-08.csv
-- with its before value, and backed up in /downloads/dose-0085-backup.json:
--   103 rows whose origin already read "excipient — NOT an active ingredient".
--   154 rows whose name is an excipient beyond doubt and which carried a strength figure: lactose monohydrate,
--       lactose, sucrose, propylene glycol, citric acid, methyl and propyl paraben, saccharin sodium, polysorbate,
--       silicon dioxide, cetostearyl and stearyl alcohol, talc, titanium dioxide, magnesium stearate, edetate disodium.
--   2 of those rows sat on the two live oral solutions 68898 Depacofung and 68904 Diflunazole, removed on his decision
--       so the correct paediatric dose stays on and the ingredient list stops claiming a capsule excipient is the
--       second active of an oral solution. Both products stay switched on.
--
-- What was deliberately left, and why:
--   47 rows on live products whose name is an excipient but whose product shows a dose today. These wait for the
--       leaflet, because a wrong delete there changes what a pharmacist reads now.
--   65 rows whose name only looks like an excipient: carboxymethylcellulose sodium and hypromellose are the active in
--       artificial tears, povidone and copovidone can be a truncated povidone-iodine or a co-formulated antiviral,
--       erythromycin stearate, clavulanic acid with microcrystalline cellulose, isosorbide mononitrate with lactose
--       trituration, iron sucrose complexes, succinylated gelatin and hydroxyethyl starch are actives whose names
--       carry an excipient word. None of these is touched on a name match.
--
-- The map's ingredient_count and is_combo were wrong in both directions on the affected products (five declared where
-- ten rows existed, eight declared where two existed), so both are recomputed from the rows that remain.
update public.dose_product_map m set ingredient_count = c.n, is_combo = (c.n > 1)
  from (select product_id, count(*)::int as n from public.product_ingredients group by product_id) c
 where m.product_id = c.product_id
   and (m.ingredient_count is distinct from c.n or m.is_combo is distinct from (c.n > 1));
-- 9 products needed that correction; the rest already agreed with their rows.
--
-- The 257 individual deletions are recorded row by row in the log, not repeated here: each carries its before value
-- and the reason, and each can be restored from /downloads/dose-0085-backup.json.
