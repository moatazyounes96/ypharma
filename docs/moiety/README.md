# Moiety key derivation (pharmadex clinical interactions)

How the interaction checker decides that two ingredient rows are the same substance.

`build_moiety_keys.py` reads every `catalog.ingredient` row and derives a **moiety key**: the
core substance name with its salt / ester / hydrate / solvate / prodrug words stripped, so rows
that are forms of one substance share one key and one set of interaction pairs. The header of the
script documents what it derives, what the guards reject and why the allow-list exists.

Files:
- `build_moiety_keys.py` - the derivation. Writes assign.tsv, held_new.tsv, merges.tsv.
- `merge-block-list.txt` - edit-distance-1 pairs that are different substances. Generated from the script.
- `merge-allow-list.txt` - the allow-list and name synonyms, with reasons. Generated from the script.
- `audit-diff.txt` - every group that changed between the previous applied state and this derivation.
- `spelling-merges.tsv` - the merges applied, with row counts on each side.
- `held-rows.tsv` - rows deliberately left ungrouped, with the reason.
- `groups-20261210.csv` / `groups-held-20261210.csv` - the applied groups as of 2026-12-10.

The guards are hard rejections, never repairs: a row that fails them gets a unique fallback key
(`x:<ingredient id>`) that cannot merge with anything. Groups are then audited, and a group whose
members are not salt / ester / hydrate / prodrug / acid / spelling forms of one substance is held
rather than applied. Splitting only narrows coverage; a wrong merge serves a wrong interaction.

State after the 2026-12-10 rebuild: 12,324 ingredient rows, 549 applied groups covering 1,231
rows, 75 rows held in 28 groups, 45,689 pair mappings.
