-- dose-0110: suspend ketoprofen rule 332 (100 mg, prolonged-release instruction) until its
-- second source can be produced.
--
-- Why: rules 331, 332 and 333 all cite the same pair of documents, "Ketofan (row 69) 100 to 200 mg
-- once daily" and "Kupan (row 1347) 200 mg once daily". The Kupan citation cannot be produced:
-- the only Kupan leaflet in the owner's Drive is EDA 21603, Kupan 50 mg hard gelatin capsules,
-- which states "50-100 mg twice daily ... the maximum daily dose is 200mg", and the catalogue
-- leaflet text for Kupan 100 mg and Kupan 200 mg says the same twice-daily thing. A full-text
-- search of the Drive finds no Kupan prolonged-release document. So the once-daily interval and
-- the 100-200 mg range are single-sourced.
--
-- Rule 332 is the one that also prints on the three immediate-release 100 mg capsules switched
-- off in dose-0109 (5239, 81642, 81841), which is how the provenance problem surfaced.
-- Main's instruction, 2026-12-08 12:35:27 EET: "Rule 332: suspend it until its sources are
-- verified. A rule whose second citation cannot be produced fails the two-document invariant."
--
-- The status change goes in the same statement as the edit, so dose_rule_edit_reset leaves
-- rules_version and the ingredient approval row alone. Verified after the write:
-- rules_version 3 unchanged, dose_ingredient_approval still holds the ketoprofen row.
-- Backup of the rule, its two sources and the approval row: /downloads/dose-0110-backup-rule332.json
-- Reversal: update public.dose_rule set review_status = 'approved' where id = 332;

update public.dose_rule
   set review_status = 'pending'
 where id = 332
   and review_status = 'approved';
-- expect: 1 row
