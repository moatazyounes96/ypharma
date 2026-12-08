# Migration files

Two agents write migrations here, so the numbering is split by owner:

- `dose-NNNN_*.sql` are the dose-data changes written by the dose task agent. They were first
  numbered 0001 to 0007 before this split; the mapping is below.
- plain `NNNN_*.sql` belong to the emulator agent, for schema and security changes.

Old to new, for the files that were renamed:

| Old name | New name |
|---|---|
| 0001_self_moiety_pairs.sql | dose-0001_self_moiety_pairs.sql |
| 0002_dose_baseline.sql | dose-0002_dose_baseline.sql |
| 0003_lock_dose_tables.sql | dose-0003_lock_dose_tables.sql |
| 0004_pregabalin_paediatric_rules_pending.sql | dose-0004_pregabalin_paediatric_rules_pending.sql |
| 0005_rosuvastatin_egyptian_sources.sql | dose-0005_rosuvastatin_egyptian_sources.sql |
| 0006_pregabalin_egyptian_neuropathic_range.sql | dose-0006_pregabalin_egyptian_neuropathic_range.sql |
| 0007_azithromycin_egyptian_sources.sql | dose-0007_azithromycin_egyptian_sources.sql |

Note: the emulator agent also has files numbered 0004 and 0006, which is why the split was made.
