-- active_ingredient_en word-order rows held back from the 2026-12-11 cleanup.
--
-- NOT APPLIED as of 2026-12-11. These five rows read "valproate Sodium" /
-- "Benzoate sodium"; the cleanup would flip them to "Sodium valproate" /
-- "Sodium benzoate", which reads correctly but changes what the app searches on.
--
-- Why that matters: IngredientKey.lookupTerm takes the first token of the first
-- ingredient part that is not a salt word, and fetches active_ingredient_en
-- ilike '%term%'. On "Sodium valproate" that term is "sodium", and the fetch is
-- capped at 3x24 rows ordered by price, so the real peers fall outside the
-- window. Measured on the live catalogue before the flip:
--   seq 58, 181, 182 (valproate Sodium)        alternatives 23 -> 5
--   seq 1489 (Valproate sodium + Valproic acid) alternatives  7 -> 0
--   seq 225  (Benzoate sodium ...)              term changes, no peers either way
--
-- Apply these only after IngredientKey.lookupTerm stops at a cation (sodium,
-- potassium, calcium, magnesium) and takes the next token instead. The key
-- itself is unaffected: IngredientKey.of sorts the tokens, so both word orders
-- already land in the same group today.
update products p set active_ingredients_en = v.after
from (values
  (58, 'valproate Sodium', 'Sodium valproate'),
  (181, 'valproate Sodium', 'Sodium valproate'),
  (182, 'valproate Sodium', 'Sodium valproate'),
  (225, 'Benzoate sodium + Ipecacuanha tincture + ephedrine HCl + diphenhydramine HCl + Tolu', 'Sodium benzoate + Ipecacuanha tincture + Ephedrine hydrochloride + Diphenhydramine hydrochloride + Tolu'),
  (1489, 'Valproate sodium + Valproic acid', 'Sodium valproate + Valproic acid')
) as v(seq, before, after)
where p.seq = v.seq and p.active_ingredients_en = v.before;
