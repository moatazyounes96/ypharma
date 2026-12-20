-- dose-0225: one ingredient_label per ingredient_key, so the approval gate cannot read a partial rule count.
--
-- dose_approval_public groups by ingredient_key AND ingredient_label. Two keys had two labels, which split
-- each into two rows with different rule counts, and ClinicalReference.approvalFor reads whichever row the
-- API returns first. Both rows pass the gate today, so nothing is broken, but a gate whose ruleCount depends
-- on row order will fail quietly the first time a pending rule sits under the minority label.
--
--   amoxicillin_clavulanate: "Amoxicillin + Clavulanic acid" 4 rules 4 approved
--                            "Amoxicillin with clavulanic acid" 1 rule 1 approved  <- rule 420, dose-0208
--   paracetamol:             "Paracetamol" 7 rules 7 approved
--                            "Paracetamol (Acetaminophen)" 2 rules 2 approved      <- rules 184 and 329
--
-- The majority label wins in both cases. Rules 184 and 329 keep their US-sourced content; only the display
-- label changes, and every one of the three rules has two or more independent documents, so re-approval
-- passes the two-source gate.
--
-- review_status changes in the same statement as the label, which is the one case where
-- dose_rule_edit_reset returns early: no rules_version bump, no approval row deleted.
begin;

update public.dose_rule set ingredient_label = 'Amoxicillin + Clavulanic acid', review_status = 'pending' where id = 420;
update public.dose_rule set ingredient_label = 'Paracetamol', review_status = 'pending' where id in (184, 329);

update public.dose_rule set review_status = 'approved' where id in (420, 184, 329);

commit;

select ingredient_key, ingredient_label, rule_count, approved_count from public.dose_approval_public
where ingredient_key in ('amoxicillin_clavulanate','paracetamol') order by 1,2;
select count(*) as keys_with_two_labels from (select ingredient_key from public.dose_approval_public group by 1 having count(*) > 1) x;
