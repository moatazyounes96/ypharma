# Interaction data, migrations of 2026-12-12: what ran, the rules used, and how to reproduce

Database: Supabase project `gofuuhfdiakhowisrlhi`, schemas `catalog` and `clinical`.
Writer: interaction-coverage task agent, approved by main at 14:44 and 14:49 EET.
All three migrations are additive. No existing row was modified or deleted. Each has its own revert.

## The files

| # | File | What it did | Rows | Revert |
|---|---|---|---:|---|
| 01 | `2026-12-12-01_interaction_identity_map.sql` | 30 rows into `clinical.ingredient_base_map`, carrying pairs across ingredient rows of the same substance | 30 | `..._REVERT.sql`, one delete on `source` |
| 02 | `2026-12-12-02_ddinter_full_graded_load.sql` | DDInter 2.0, all 14 ATC-class files, corrected join, graded severities only | 27,827 | `..._REVERT.sql`, one delete on `source_version` |
| 03 | `2026-12-12-03_ddinter_resolver_fix.sql` | Two resolver defects fixed: pure-salt names, and salt-free names fanned out to their salt rows | 3,523 | `..._REVERT.sql`, one delete on `source_version` |

Effect on the screen: interaction pairs 45,694 to 77,044 (all distinct, no duplicate pairs).
Products that show nothing went 5,883 to 5,318. Silent ingredients 1,978 to 1,856.
Measured through `clinical.effective_ingredient`, which is the path `api.interactions_check` uses.

The three files above are not in this repository. `db/interaction/` holds the original DDInter load
scripts and `db/migrations/` holds the dose series, so 01, 02 and 03 cannot be opened from here. Until
they are committed, this document is the record of what they did, and the reverts it names cannot be run
by anyone reading the repo.

## Rule 1: identity and moieties

An ingredient name is split into base tokens and salt tokens. A salt token list of 70 words
(hydrochloride, sodium, sulfate, besylate, monohydrate, tromethamine, ...) is stripped to get the base;
a 23-entry British-to-US synonym table (paracetamol/acetaminophen, aciclovir/acyclovir,
rifampicin/rifampin, ...) is applied to the base.

- **Same substance, second ingredient row** (`ingredient_base_map`): used only where the substance is
  genuinely the same and DDInter does not carry a separate entry. 30 rows, each with an evidence line
  naming the normalized key, the DDInter entry the base carries, its pair count and the base ATC code.
- **Salt-free dataset name, several catalog salt rows: FAN OUT.** Diclofenac attaches to Diclofenac
  Sodium, Potassium and Epolamine; Ipratropium to both bromide rows. Deliberate: the catalog has no plain
  row, and refusing to map there produces a false negative on a common drug.
- **Salt-to-salt base mapping: REJECTED, 16 candidates.** DDInter carries a separate entry per salt
  (Zinc sulfate, Zinc acetate, Magnesium sulfate, Calcium lactate, Sodium bicarbonate, Potassium
  bicarbonate, Ferrous gluconate, Insulin human (isophane)), each with its own pairs. Mapping one salt
  onto another's row would attach one salt's pairs to a different salt and would be a guessed
  interaction. Those resolve by name in migration 03 instead.

## Rule 2: severity from the DailyMed/Zenodo label set

The label source has no severity column. Severity is derived from `interaction_label`, per source row,
and a pair takes the maximum over its rows. Verbatim rule from the build report of 2026-12-07, which is
the only place it is written down that we can read:

- **contraindicated**: ONLY when the sentence explicitly says the combination is contraindicated AND
  names both ingredients. A bare "(see CONTRAINDICATIONS...)" cross-reference (914 rows) never counts,
  and a sentence about a different combination never counts.
- **major**: `avoid_*` labels, serious-outcome labels (serotonin syndrome, QT prolongation, respiratory
  depression, bleeding risk, GI bleeding, nephrotoxicity, hypotension, hyperkalemia, hypoglycemia,
  seizure risk, CNS depression, bradycardia, arrhythmia), or strong action language (`do not`,
  `should not`, `not recommended`, `avoid`) in a sentence about the pair.
- **minor**: `decrease_*` and `risk_*` labels only.
- **moderate**: everything else.

The 2026-12-07 build reported these counts on its 2,472 pairs: contraindicated 29, major 1,145,
moderate 1,184, minor 114. The label-derived rows in `clinical.interaction_pair` today do not match that
number: `source_version = 'v4'` holds 2,382 pairs, contraindicated 23, major 1,119, moderate 1,132,
minor 108. The rule is the same in both; the pair set is not, and this document does not explain the
difference, so quote the snapshot you measured rather than repeating one of these numbers as if it were
current. The second query under "Reproducing the headline counts" returns the live set.

The build also documents 16 pairs a naive "contains contraindicat" rule would have promoted, and why each
was downgraded to major.

The original is `severity_mapping.md`, in Moataz's own build folder
(`~/workspace/ypharma-db/26.1/continuation/interactions/`). This section is a reading of the build report,
not the original file. Any future label load must use this mapping and no second one: two mappings for the
same source would let the same label rank differently on two rows of the same screen.

## Finding: the label set does not cover the drugs DDInter misses

The 315 silent ingredients that are real drugs absent from DDInter were checked against the raw label file
(`ddi_pubchem_resolved_qc_with_atc.csv`, 155,239 rows, from Zenodo DOI 10.5281/zenodo.24099425, zip SHA-256
`aad57d55c3644c900c5a86db6eedb55c4cbb3bf876cd4d147cf84f082efd7e83`).
Sixteen of twenty sampled target names appear nowhere in the file: ambroxol, molnupiravir,
phloroglucinol, ethamsylate, lornoxicam, malathion, crotamiton, antazoline, cerebrolysin, genistein,
hydrogen peroxide, isoconazole, polycarbophil, estriol, ornithine, cysteine all count 0. Only arginine (32),
menthol (67), tyrosine (40) and uridine (2) appear, and those are amino acids and menthol rather than the
drugs. The label route is closed for the 315; they need per-drug curation, and main decided to leave them
blank rather than load a fifth source to make a number.

One property of that file worth knowing before anyone matches against it: `drug1_standardized_name` is
non-empty on 155,238 of 155,239 rows, but on the first side it often carries a PRODUCT name (Tolinase,
Renese-R, Trovan) wherever the label's ingredient list could not be parsed. Side two on those rows carries
real substances (MICONAZOLE, Corticotropin, Trovafloxacin). Matching on that column without accounting for
the product-name fallback silently under-counts.

## Reproducing the headline counts

```sql
-- products that show nothing on the interaction screen
with paired as (
  select ingredient_a_id id from clinical.interaction_pair where status='ok'
  union select ingredient_b_id from clinical.interaction_pair where status='ok'
), act as (
  select distinct pi.product_id, pi.ingredient_id, clinical.effective_ingredient(pi.ingredient_id) eff
  from catalog.product_ingredient pi where pi.role='active'
)
select count(distinct a.product_id)
from act a
where a.product_id not in (select x.product_id from act x join paired p on p.id=x.eff);
-- 5,318 after migration 03
```

```sql
-- what each DDInter pass contributed
select source_version, severity, count(*) from clinical.interaction_pair group by 1,2 order by 1,2;
```
