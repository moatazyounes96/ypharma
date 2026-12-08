# db/migrations

One number, one file. Files named `NNNN_...` are schema and security changes owned by
Instinct. The data agent's own migrations are named `dose-NNNN_...` so the two series
cannot collide.

Applied means it ran against the clinical project (vrbpheasgvcfutedohlo). Where a file was
run from a differently named copy, that name is recorded here, because the database keeps no
record of file names.

| order | file | applied | what it does |
| --- | --- | --- | --- |
| 1 | `0001_self_moiety_pairs.sql` | 2026-12-08 06:29 EET | Rejects nine interaction pairs that are one active moiety under two salt or ester spellings. Ran from the data agent's copy `0001_self_moiety_pairs-e5bcab45.sql`, byte-identical (1,097 bytes). Verified: nine rows at `rejected_self_moiety`, none left at `ok`. |
| 2 | `0002_dose_baseline.sql` | not applied | A baseline snapshot of the dose tables (5,324 rows) as the data agent handed them over. |
| 3 | `0003_lock_dose_tables.sql` | not applied | Revokes write on the dose tables and views from anon, and usage, select and update on the dose and interaction sequences. Waits on the owner's word. |
| 4 | `0004_revoke_anon_approve_function.sql` | 2026-12-08 06:30 EET | Revokes EXECUTE on `dose_approve_ingredient` from public, anon and authenticated, leaving service_role. Ran from `/tmp/m0004.sql`, byte-identical to this file. Verified: acl is `postgres` and `service_role` only. |
| 5 | `0006_two_source_documents.sql` | 2026-12-08 06:34 EET, replaced 06:36 EET | Replaces `dose_rule_require_two_sources` so the gate counts source documents rather than publisher strings. The first version keyed a document on setid or url and was replaced two minutes later by the product-level key now in the file, because it refused Egyptian rows that carry neither. |
| 6 | `0007_insert_trigger.sql` | 2026-12-08 06:39 EET | Adds the insert side of the gate as a deferrable constraint trigger, so a rule cannot arrive already approved; the gate function gained the tg_op branch it needs for that. Proof: an approved insert carrying one source failed with "rule 339 needs two independent source documents, has 1" and rolled back; the same insert with two named documents committed; both scratch rows were deleted and the table is back to 144 rules with none of them scratch. |

| 7 | `0008_product_interactions_for_both_sources.sql` | not applied | Returns label-derived interaction pairs first and DDInter pairs after them, in the same jsonb shape; the only change is the order the pairs are aggregated in. |

`0005` is unused: it was the number proposed for the sequence revokes, which went into 0003
before 0003 ran.
