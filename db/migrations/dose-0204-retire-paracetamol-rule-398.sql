-- dose-0204: retire paracetamol rule 398.
--
-- 398 duplicated 349 exactly: same form_filter injection, same weight band 33 to 50 kg, same
-- 15 mg/kg every 6 hours, same 3 g daily cap, same indication pain_fever. DoseRule.matches reads
-- neither population nor rule_scope, so the adult/child label on the pair never separated them, and
-- the bands are half-open, so 349 and 398 both cover [33, 50) and nothing else. Every patient
-- between 33 and 50 kg saw the same numbers twice at any age.
--
-- 398 was written earlier today on the instruction that a 33 to 50 kg IV band was missing. The
-- premise was wrong and main has ruled it withdrawn rather than corrected. A rule is withdrawn by
-- deleting it; the paracetamol approval row stays valid because every remaining rule is approved.
begin;
delete from public.dose_rule_source where rule_id = 398;
delete from public.dose_rule where id = 398 and ingredient_key = 'paracetamol';
commit;

select id, form_filter, weight_min_kg, weight_max_kg, left(freq_en,60) as freq
  from public.dose_rule where ingredient_key='paracetamol' and form_filter='injection' order by id;
select ingredient_key, rule_count, approved_count, approved_by is not null as has_approver,
  (approved_count>0 and approved_count>=rule_count and approved_by is not null) as app_would_approve
 from public.dose_approval_public where ingredient_key='paracetamol';
