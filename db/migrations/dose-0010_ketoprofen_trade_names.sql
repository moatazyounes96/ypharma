-- dose-0010: ketoprofen rules 330 to 333 named their sources by form, not by trade name.
--
-- The four rules carried source_publisher null, and their source rows were labelled
-- "Egyptian leaflet - ketoprofen 25 mg tablets (catalogue row N)" and
-- "Egyptian leaflet - ketoprofen 200 mg prolonged-release tablets (catalogue row N)". Two different
-- products stood behind each rule, but the labels were identical, so the two documents could not be
-- told apart and the gate read them as one. The rules were also live and approved with no product
-- named at all, which should never have been written.
--
-- The rows behind the labels, read from names.v1.tsv.gz:
--   rule 330: row 1594 is Ketofan, row 410 is Alcofan.
--   rules 331 to 333: row 1347 is Kupan, row 69 is Ketofan.
-- So each rule has two genuinely different products with their own catalogue rows. Only the labels
-- change here, plus the rule-level publisher, which now names the product whose leaflet states the
-- dose. No dose, quote or status is chosen in this file: the writes below set the publisher only, and
-- the trigger moves each rule to pending, which is where they belong until he approves them.
--
-- Result: ketoprofen is 6 rules and 0 approved, dark, waiting in the approval queue. Rules 248 and 249
-- remain pending as before, 248 blocked by an Egyptian source that disagrees.

update public.dose_rule_source set publisher = 'Egyptian leaflet - Ketofan (catalogue row 1594)'
 where rule_id = 330 and publisher like '%catalogue row 1594%';
update public.dose_rule_source set publisher = 'Egyptian leaflet - Alcofan (catalogue row 410)'
 where rule_id = 330 and publisher like '%catalogue row 410%';
update public.dose_rule_source set publisher = 'Egyptian leaflet - Kupan (catalogue row 1347)'
 where rule_id in (331,332,333) and publisher like '%catalogue row 1347%';
update public.dose_rule_source set publisher = 'Egyptian leaflet - Ketofan (catalogue row 69)'
 where rule_id in (331,332,333) and publisher like '%catalogue row 69%';
update public.dose_rule set source_publisher = 'Egyptian leaflet - Ketofan (catalogue row 1594)'
 where id = 330;
update public.dose_rule set source_publisher = 'Egyptian leaflet - Ketofan (catalogue row 69)'
 where id in (331,332,333);
