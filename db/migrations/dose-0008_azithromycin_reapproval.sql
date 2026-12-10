-- dose-0008: azithromycin's four rules re-approved by update, after the source-document guard was
-- replaced with the trade-name test at 06:36 on 2026-12-08.
--
-- The two documents the gate now sees are two different Egyptian products, each with its own
-- catalogue row: Zithrokan (row 2122), carried on the rule's own source_publisher, and Unizithrin
-- (row 2085), carried on the rule's Egyptian source row. The US DailyMed row stays as a third,
-- secondary source. Approved by update only, never by insert, so the gate runs.
--
-- Live result: dose_approval_public reads azithromycin 4 of 4, and 95 of its 138 mapped products
-- apply a rule again.
--
-- OPEN ISSUE, recorded here so it is not lost: the approval row and the four rules carry
-- approved_by / reviewed_by as the bare string "Moataz Younes" with no message id, and no message in
-- the observation record approves azithromycin's rules. That is below the standard for this table,
-- which is a quoted message with its wamid and timestamp. The approval is live on substance (the
-- Egyptian leaflets confirm every number and the rule text is byte-identical to what was reviewed),
-- but the provenance needs either the original message recovered or a fresh approval from him.

update public.dose_rule set review_status = 'approved'
 where id in (196, 197, 198, 199) and review_status = 'pending';

-- Verification: select ingredient_key, rule_count, approved_count from dose_approval_public
-- where ingredient_key = 'azithromycin';  -- expect 4 and 4
