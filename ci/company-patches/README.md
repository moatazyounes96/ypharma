# Company column patches

Every patch the catalogue cleanup produced for `company.name_en` / `company.name_ar`, in the order
they were made, plus the script that applies them to a static build:

    python3 apply-company-patches.py <static.db> <this directory>

| file | rows | what it does |
| --- | --- | --- |
| company_fix_all.csv | 663 | patches 1 and 2: recovered, blanked and collapsed company names; carries the original and the post-patch-1 name, so it applies either way |
| company_fix3.csv | 34 | leaflet prose and field labels out of the name column; 15 blanked on purpose |
| company_fix4.csv | 1 | "Toll Test Box" blanked: an EDA regulatory test entry, not a company |
| company_variant_merge.csv | 84 | one spelling per company where the file wrote it several ways |
| company_variant_merge_corrections.csv | 6 | the cleanup agent's ruling on the 8 rows that conflicted; 2 applied, 4 left as the build had them, 1 flagged (17264: English says Johnson & Johnson Consumer, Arabic says Mina Pharm) |
| company_fix5_arabic.csv | 5899 | Arabic company names: 221 copied from another row, 5678 transliterated. The `how` column marks which is which, and a transliteration is not the company's own name |

Every update is guarded by the value the patch says it expects. A row that does not match is reported
and left alone, never forced. The deliberate blanks (patch 3's list, patch 4's row) must stay blank:
they hold no company name, and a later pass must not fill them from a guess.

Applied to the build published as static 2026121603 plus patch 4 and patch 5.
