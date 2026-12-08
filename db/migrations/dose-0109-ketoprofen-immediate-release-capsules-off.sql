-- dose-0109: switch off the three ketoprofen 100 mg packs that are immediate-release capsules
-- and were being printed the extended-release instruction from rule 332.
--
-- Why: rules 331/332/333 are the prolonged-release ketoprofen rules (100-200 mg once daily,
-- maximum 200 mg/day). Nothing in the rule marks it as extended release and nothing in the
-- product carries a release flag, so the app matches on ingredient + form + strength only.
-- 5239 Jenketoflam 100 mg, 81642 Kupan 100 mg and 81841 Mepacofen 100 mg are plain hard
-- gelatin capsules; their own leaflet text states 100 mg twice daily, maximum 200 mg/day.
-- Owner decision (main, 2026-12-08 12:35:27 EET): a wrong regimen live is worse than nothing
-- printed. 81841 stays off even after its catalogue text is re-checked, until its own leaflet
-- is in hand.
--
-- Backed up before the write: /downloads/dose-0109-backup.json (the three map rows as they were).
-- rule_applies true before: 3439, after: 3436.

update public.dose_product_map
   set rule_applies = false
 where product_id in (5239, 81642, 81841)
   and rule_applies is true;
-- expect: 3 rows
