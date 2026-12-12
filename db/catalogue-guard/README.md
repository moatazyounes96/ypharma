# Catalogue ingredient-name guard

## The defect this exists for
Two classes of row reached `catalog.product_ingredient` whose names cannot be a single substance:
a cosmetics shade list (`L364`, `M01N`, `"216)"`) and a composition sentence
(`"2.5%) 2- Water 3- Cyclopentasiloxane 4- Butylene Glycol ..."`). Both arrived the same way: an
ingest accepted a text cell that is not one substance name and wrote it as an ingredient.

The ingester itself is **not in version control** and may no longer exist, so it cannot be fixed or
tested at source. This guard is therefore the only thing standing between a future ingest and the
same class of defect.

## What it runs
`ingredient-name-guard.sql` flags an ingredient name when any of these is true:

| rule | example |
| --- | --- |
| contains a percentage | `Ethyl Acetate (~5%)` |
| contains a numbered list separator | `2- Water 3- Cyclopentasiloxane` |
| longer than 60 characters | a whole INCI composition sentence |
| matches a shade or shelf-code shape | `L364`, `M01N`, `M02AC55` |

## Why it is a baseline test and not a zero test
Shape rules cannot separate the defect from legitimate names. On 2026-12-12 the guard flags 472 rows:
455 are legitimate long IUPAC names, cosmetic ingredients and `Vitamin B12 ...`-style names, and 17 are
defect names kept only because they are also stopword entries. A regex tuned until it printed exactly
the defect rows would be true of today's data and false of tomorrow's, which is the failure mode this
whole guard exists to prevent.

So the flagged set is committed as `ingredient-name-baseline.csv`, every row carrying its reason, its
class and the date the baseline was taken. `check_ingredient_names.py` fails when the set **grows by
one row**, prints the new row with its name and class, and reports rows that disappear without failing,
because a row disappearing is progress.

The baseline may only shrink deliberately: repair or delete the row, then regenerate the file and say
in the commit message why it shrank. It must never be grown to make a build pass.

## How to run it
```
export CATALOG_URL="postgresql://.../postgres"   # clinical catalogue, schema catalog
python3 db/catalogue-guard/check_ingredient_names.py
```
Exit code 1 means a new name arrived that cannot be a substance. The fix is to find what wrote it,
not to add it to the baseline.

## What was cleaned on 2026-12-12
406 product links detached (167 shade-code, 239 composition-sentence), 235 products recorded in
`catalog.product_composition_note` as composition unknown, 229 defect ingredient rows deleted after
their links were gone, 20 kept because they are stopword entries. Baseline went 671 -> 472.
