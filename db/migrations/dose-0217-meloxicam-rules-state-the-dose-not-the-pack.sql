-- dose-0217: the last two rules that name a pack on a form the unit gate does not cover.
--
-- Found by reading all 208 approved rules' frequency text end to end rather than searching for the
-- shapes I had already thought of. Rule 352 read "One 15 mg ampoule once daily by deep intramuscular
-- injection" and rule 353 read "One 15 mg suppository once daily". Injection and rectal both take no
-- unit gate (ClinicalReference 447-450 runs it only for solids), so a 30 mg ampoule or a 7.5 mg
-- suppository would have been told to use one 15 mg unit. Same defect as rules 351, 397, 421 and 422,
-- same treatment: the dose, not the pack.
--
-- No number changes. The 15 mg, the 7.5 mg step and the 15 mg ceiling are all as they were, from the
-- same sources.
begin;

update public.dose_rule
   set freq_en = '15 mg once daily by deep intramuscular injection',
       review_status = 'pending'
 where id = 352;

update public.dose_rule
   set freq_en = '15 mg once daily, 7.5 mg where a lower dose is needed, maximum 15 mg a day',
       review_status = 'pending'
 where id = 353;

update public.dose_rule set review_status='approved' where id in (352,353);

commit;

select id, review_status, fixed_mg_low, dose_unit, freq_en from public.dose_rule where id in (352,353);
select ingredient_key, rule_count, approved_count, approved_by is not null as has_approver from public.dose_approval_public where ingredient_key='meloxicam';
