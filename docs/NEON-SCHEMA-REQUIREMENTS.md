# Neon schema requirements carried from the December 2026 repairs

One place for schema gaps that each cost a repair or a wrong screen. Every item here is a
structural gap, not a data mistake, and each names the case that produced it.

## 1. The resolved rule id on the product map

`dose_product_map` carries `rule_key` and no rule id, so nothing downstream can say which rule the
app actually used for a product. Every check that wants to compare behaviour has to join on the key
and then reason about *all* rules sharing it, which cannot tell an oral rule from an injection rule
under the same key, or a 40 mg rule from a null-strength one.

Produced by: acceptance check 4, which reports a pass or fail it cannot actually distinguish; and
by the rule-precedence work on 75438 and 82624.

Requirement: `dose_product_map.resolved_rule_id bigint references dose_rule(id)`, written whenever
the map is rebuilt, so a check can assert on the rule the app resolved.

## 2. Per-ingredient strength

A combination product stores one strength string and one unit strength, so the second ingredient's
figure is either lost or mistaken for the first. Two bicarbonate sachets carry 1100 and 1680 in the
strength column, which are the bicarbonate figures, not the active the rule is written for.

Produced by: the omeprazole/bicarbonate sachet rows; the amoxicillin/clavulanate ratio column is the
same problem solved once, for one pair only.

Requirement: a child table, one row per ingredient: `product_ingredient(product_id, ingredient_key,
strength_mg, strength_unit, salt_form, row_no)`. The single strength column on `products` then
becomes display text rather than the matching key.

## 3. A per-product surrogate key

`products.id` is a brand-family key, not a product key: 83,403 rows share 78,064 ids. Id 3859 alone
holds a cream, a 200 mg tablet and a 200 mg/5 mL row stored as Cream; id 1458 holds one pack but its
row number and its id are the same number, which is coincidence rather than a rule.

Produced by: every id-keyed write in the December batches, which is why they are proven by
whole-table counts instead of by returned row counts.

Requirement: an immutable surrogate per row (`products.product_uid`), with `id` kept only as the
brand-family grouping. Every write, every map row and every check keys on the surrogate.

## 4. One copy of the clinical map

Both the catalogue project (`xxqtzwfiegbyzxysgnna`) and the clinical project
(`vrbpheasgvcfutedohlo`) hold a `dose_product_map` and a `dose_product_public` with 4,883 rows, and
they disagree: product 71499 is `ingredient_count` 12 / `is_combo` true in the catalogue copy and 1
/ false in the clinical one. The app reads the clinical copy. `tools/dose_acceptance.py` read the
catalogue copy until it was repointed.

Requirement: one database for the clinical map. Until then, any tool that reads it must name the
project it reads in its own output, so a green result cannot come from the wrong copy.

## 5. Standing rule for the catalogue SQL editor

The Supabase SQL editor truncates a filled statement at roughly 650 characters. A longer statement
arrives cut off and runs malformed, and the error then looks like a syntax problem in a query that
was written correctly. This replaced an earlier note that blamed stale text left in the editor,
which was wrong.

Rule for both sides: keep every statement under about 600 characters, clear the box, read the box
back and compare it with the intended text, then Run, then verify with a separate query.

## 6. A form class that merges two things a user would never confuse

The catalogue's form column carries one value, "Inhalation", for 296 rows, and "Aerosol" for another
48. There is no nebuliser value at all, and the clinical map's `form_class` has the same single
"inhalation" class, so a rule written for a metered-dose inhaler ("2 puffs every 4 to 6 hours")
resolves onto a nebuliser ampoule and would print a puff card next to a nebulised dose. The
unit-strength gate cannot separate them because it only applies to solid forms.

This is the fourth column today that is coarse enough to merge two different things: the active
column (salt beside base, brand beside molecule), the form column on the two Virustat rows, the
strength column carrying a salt or a pellet figure, and now this one. The pattern is the point: a
column coarse enough to merge two things a user would never confuse is a wrong-instruction
generator.

Requirement: distinct form classes for a metered-dose inhaler and a nebuliser solution, in the
product's form column and in the rule's form filter, with the resolver treating them as different.
A new filter value fails closed today (an unknown filter is refused and traced), so the app must
know the new value before any rule uses it.

## 7. Three id spaces, named everywhere

Three identifiers are live at once: `products.id` (the brand-family key, 1 to 65006), `products.row_no`
(the per-pack row, which runs above 65006), and the dose map's `product_id`, which is the row the app
joins on. Lists have been handed between people and agents without saying which space they were in,
and the result was a batch of fifteen ids that matched nothing until they were read as row numbers.

Produced by: row_no 80798, which looked like a missing product id and was really row 80798 under
product 1107 Cefaxone.

Requirement: the dose map keys on the per-product surrogate key; every table that carries a product
reference names which key it is in its own column name; and no list is handed to anyone, human or
agent, without saying which space it is in.

## 8. The dose gate reads the clinical map, not the catalogue form column

`ClinicalReference.doseRulesForProduct` fetches `dose_product_public` and reads `form_class` from
that row; the catalogue's `product_form_route.dosage_form_std_en` is not read anywhere in the dose
path. Every catalogue form repair made on 2026-12-08 was therefore display-only as far as dosing is
concerned, and the counts offered as proof were whole-table counts of the catalogue, not dose-side
counts.

The same separation holds for switching a product off: `products` has no refusal column,
`product_flags` carries only category and name checks, and the switch that darkens a product lives
on the dose side. A catalogue repair cannot darken a product by itself, which is the right
separation and should not be undone by adding a flag to `products`.

Requirement: a catalogue write is reported as display-only unless a count on the dose side says
otherwise, and that count names the gate it came from.

## 9. The form vocabulary needs the two inhalation classes on both sides

The catalogue now carries `Nebuliser solution` (29 rows) and `Metered-dose inhaler` (1 row).
`formAllowed` and the map's `form_class` have a single `inhalation` value, so neither new class has
a counterpart the gate can match. Until the map's vocabulary gains them, those two values are
display text.

Also: the `Aerosol` value now has 48 rows and every one is category `biocides` - insecticides,
repellents and one insecticide paper - so it has no medical users and should leave the rule
vocabulary.

## 10. A brand-family key can hold two rows of one product

`products.id` 1107 holds two Cefaxone 250 mg rows, one intramuscular and one intravenous. Anything
that treats `id` as a product key silently merges them; batch writes must be proved by whole-table
counts rather than by returned row counts.
