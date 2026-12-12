-- dose-0374c: rule 472 scope.
--
-- Co-trimoxazole is two substances, trimethoprim and sulfamethoxazole, so every product in this family carries two active
-- ingredient rows and the single-ingredient guard refuses them. dose-0374 wrote the new adult rule with scope 'single' by
-- copying the shape of the other families, so all 13 went dark with no_rule_for_this_form. The child rule 208 it replaces is
-- scope 'combination' with required_ingredient_count 2, which is the correct shape for this family. This migration matches it.
begin;
update clinical.dose_rule
   set rule_scope='combination', required_ingredient_count=2, updated_at=now()
 where rule_id=472 and (rule_scope <> 'combination' or required_ingredient_count <> 2);
commit;
select rule_id, rule_scope, required_ingredient_count, release_scope, review_status from clinical.dose_rule where rule_id in (208,472);
