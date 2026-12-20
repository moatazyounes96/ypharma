-- dose-0213: rule 397 states the dose instead of naming a 100 mL vial.
--
-- Main's instruction 2026-12-08 15:15. Rule 397 read "One 100 mL vial ... never more than 4 vials in
-- 24 hours, which is 4000 mg paracetamol with 1200 mg ibuprofen". The infusion form takes no unit gate,
-- so a second presentation of the same two molecules would bind this rule and the sentence would
-- misdescribe its pack. The dose and both ceilings are unchanged and both are the label's own.
--
-- The composition detail that the vial sentence carried - ibuprofen present as ibuprofen sodium
-- dihydrate 384.36 mg - is a pack fact and stays in the source quote, not in the dose sentence.
begin;

update public.dose_rule
   set freq_en = 'Paracetamol 1000 mg with ibuprofen 300 mg as a 15-minute intravenous infusion every 6 hours as needed; never more than 4000 mg paracetamol with 1200 mg ibuprofen in 24 hours',
       review_status = 'pending'
 where id = 397;

update public.dose_rule set review_status='approved' where id=397;

commit;

select id, review_status, fixed_mg_low, freq_en from public.dose_rule where id=397;
select ingredient_key, rule_count, approved_count, approved_by is not null as has_approver from public.dose_approval_public where ingredient_key='ibuprofen_paracetamol';
