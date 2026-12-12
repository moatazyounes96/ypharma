-- dose-0374b: rule 472 release scope.
--
-- dose-0374 gave the new adult co-trimoxazole rule release_scope 'immediate' by habit. These 13 products carry no release
-- type in their profile, so the rule matched nothing and all 13 went dark with no_rule_for_this_form. Co-trimoxazole has no
-- prolonged-release oral presentation in this catalogue, so the honest scope is 'any', which is what the child rule it
-- replaces carried. This is a scope correction on a rule written minutes ago, not a change to its clinical content.
begin;
update clinical.dose_rule
   set release_scope='any', updated_at=now()
 where rule_id=472 and release_scope <> 'any';
commit;
select r.rule_id, r.release_scope, r.review_status from clinical.dose_rule r where r.rule_id=472;
