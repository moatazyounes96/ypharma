-- OCR fragments removed from active_ingredient_en, 2026-12-11.
--
-- APPLIED to project xxqtzwfiegbyzxysgnna on 2026-12-11, same guard as the
-- display cleanup: 5 rows, before-value checked inside the transaction, 0
-- read-back mismatches, products 83,404 rows before and after, and no row left
-- matching 'salt amount', 'OCR' or 'cropped'.
--
-- The removed fragment carried no quantity we hold, so the name is left clean
-- with no number invented. The pre-change values are kept in this file and in
-- the 2026-12-11 hourly snapshot, so the original leaflet image can be revisited
-- for these rows:
--   1035   Cephradine L-arginine + Salt amount            -> Cephradine L-arginine
--   1036   Cephradine L-arginine + Salt amount            -> Cephradine L-arginine
--   60428  Dexketoprofen + Salt amount                    -> Dexketoprofen
--   1441   Amoxicillin compacted trihydrate + Amoxicillin + Likely OCR-cropped
--                                                         -> Amoxicillin compacted trihydrate + Amoxicillin
--   1421   Cefotaxime sodium + Reconstitution + Final concentration + Approximately + Likely cropped from
--                                                         -> Cefotaxime sodium + Reconstitution + Final concentration
--
-- Effect on matching: same-ingredient groups grew for 16 rows and shrank for 0;
-- alternatives the app returns went up for 13 rows (1035/1036: 1 -> 4,
-- 1441: 0 -> 3, 60428: 0 -> 6) and down for none.
update products p set active_ingredients_en = v.after
from (values
  (1035, 'Cephradine L-arginine + Salt amount', 'Cephradine L-arginine'),
  (1036, 'Cephradine L-arginine + Salt amount', 'Cephradine L-arginine'),
  (60428, 'Dexketoprofen + Salt amount', 'Dexketoprofen'),
  (1441, 'Amoxicillin compacted trihydrate + Amoxicillin + Likely OCR-cropped', 'Amoxicillin compacted trihydrate + Amoxicillin'),
  (1421, 'Cefotaxime sodium + Reconstitution + Final concentration + Approximately + Likely cropped from', 'Cefotaxime sodium + Reconstitution + Final concentration')
) as v(seq, before, after)
where p.seq = v.seq and p.active_ingredients_en = v.before;
