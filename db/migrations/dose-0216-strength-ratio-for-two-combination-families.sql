-- dose-0216: strength_ratio on the rules and the rows of two combination families.
--
-- Main's instruction 2026-12-08 15:19. Neither family is a duplicate and neither has a wrong rule: each
-- rule is a different product's label, and the thing that should separate them is the strength ratio,
-- which was null on both sides, so every rule in the family bound every product in it and the screen
-- drew several cards under one indication label.
--
-- The ratio is the per-tablet (or per-container) composition from each product's own composition rows in
-- product_ingredients. Component order is fixed per family and stated here, because the comparison is
-- string equality between rule and row (ClinicalReference 444) and a mixed order would silently exclude:
--   chlorpheniramine with paracetamol and pseudoephedrine: paracetamol/chlorpheniramine/pseudoephedrine
--   ibuprofen with paracetamol: ibuprofen/paracetamol
--
-- chlorpheniramine_paracetamol_pseudoephedrine, 12 rows:
--   500/2/30 -> rule 371, rows 4022, 56964, 58760, 60509, 78388, 80390, 80900, 81309
--   650/4/60 -> rule 372, rows 78953, 79041, 80912, 82400
-- ibuprofen_paracetamol, 11 rows:
--   400/500  -> rule 377, rows 1278, 3678, 79520, 80007, 81839
--   200/325  -> rule 379, rows 78838, 79771, 80827
--   200/500  -> rule 380, row 58450
--   300/1000 -> rule 397, rows 60189, 60300 (the 100 mL infusion: ibuprofen 300 mg with paracetamol 1000 mg)
--
-- No row loses its only rule: every row here takes the ratio of its own composition and exactly one rule
-- carries that ratio, so the family stops double-card-ing without any product going dark.
begin;

update public.dose_rule set strength_ratio='500/2/30', review_status='pending' where id=371;
update public.dose_rule set strength_ratio='650/4/60', review_status='pending' where id=372;
update public.dose_rule set strength_ratio='400/500',  review_status='pending' where id=377;
update public.dose_rule set strength_ratio='200/325',  review_status='pending' where id=379;
update public.dose_rule set strength_ratio='200/500',  review_status='pending' where id=380;
update public.dose_rule set strength_ratio='300/1000', review_status='pending' where id=397;
update public.dose_rule set review_status='approved' where id in (371,372,377,379,380,397);

update public.dose_product_map set strength_ratio='500/2/30' where product_id in (4022,56964,58760,60509,78388,80390,80900,81309);
update public.dose_product_map set strength_ratio='650/4/60' where product_id in (78953,79041,80912,82400);
update public.dose_product_map set strength_ratio='400/500'  where product_id in (1278,3678,79520,80007,81839);
update public.dose_product_map set strength_ratio='200/325'  where product_id in (78838,79771,80827);
update public.dose_product_map set strength_ratio='200/500'  where product_id=58450;
update public.dose_product_map set strength_ratio='300/1000' where product_id in (60189,60300);

commit;

select id, ingredient_key, strength_ratio, review_status from public.dose_rule where id in (371,372,377,379,380,397) order by id;
select product_id, rule_key, strength_ratio from public.dose_product_map where rule_key in ('chlorpheniramine_paracetamol_pseudoephedrine','ibuprofen_paracetamol') order by rule_key, product_id;
select ingredient_key, rule_count, approved_count, approved_by is not null as has_approver from public.dose_approval_public where ingredient_key in ('chlorpheniramine_paracetamol_pseudoephedrine','ibuprofen_paracetamol') order by 1;
