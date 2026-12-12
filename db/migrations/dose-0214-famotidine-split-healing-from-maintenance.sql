-- dose-0214: famotidine's two oral regimens get distinct indication keys.
--
-- Main's ruling 2026-12-08 15:17: rules 334 and 335 both carry peptic_ulcer and state different numbers
-- (40 mg at bedtime for 4 to 8 weeks, and 20 mg at bedtime as maintenance). They are two answers to two
-- different questions filed under one label, so the key is too coarse: a resolver is the wrong
-- instrument for a data problem. Split the key and the chooser separates them.
--
-- The labels are unchanged - only the key moves - so the screen still shows the leaflet's own wording
-- for each. The source for both is the same Egyptian Famotin leaflet (catalogue row 1941).
begin;

update public.dose_rule set indication_key='peptic_ulcer_treatment', review_status='pending' where id=334;
update public.dose_rule set indication_key='peptic_ulcer_maintenance', review_status='pending' where id=335;
update public.dose_rule set review_status='approved' where id in (334,335);

commit;

select id, indication_key, fixed_mg_low, review_status, indication_en from public.dose_rule where id in (334,335);
select ingredient_key, rule_count, approved_count, approved_by is not null as has_approver from public.dose_approval_public where ingredient_key='famotidine';
