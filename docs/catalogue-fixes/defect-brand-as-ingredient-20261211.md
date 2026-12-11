---
id: defect-brand-as-ingredient-20261211
type: defect
severity: data
state: open, not fixed
raised: 2026-12-11, by the owner
---

# A brand name is stored as an active ingredient: Voltaren

`public.product_ingredients` (catalogue project xxqtzwfiegbyzxysgnna) carries rows whose
`ingredient_en` is a trade name rather than a substance. Two products are affected:

| product_id | position | ingredient_en | ingredient_ar | strength | product trade name |
|---|---|---|---|---|---|
| 1088 | 2 | Voltaren | فولتارين | 100 mg | Voltaren |
| 2305 | 2 | Voltaren SR | فولتارين سر | 100 mg | Voltaren ® SR |

The consequence: the product page can print a brand name as the product's active ingredient, and
because interaction pairs are keyed on ingredient rows, a brand name can reach an interaction check.

## The right substance

Diclofenac. The catalogue already has it: 212 `product_ingredients` rows carry an ingredient whose
name contains "diclofenac", so the fix is a re-point of these two rows to the existing substance,
not the creation of a new one. The exact canonical spelling, and whether either product already
carries diclofenac correctly at another position, has to be read from those 212 rows before
anything is changed.

## What was not done

Nothing in the database was changed and no migration was written. This note is the record so the
defect is not lost. The fix needs the owner's decision on the canonical diclofenac spelling.

Found while checking the reminder work. It is unrelated to the 1.0.257 release, and nothing in
that build touches it.
