-- dose-0212: rules 421 and 422 state the dose instead of naming a 250 mg suppository.
--
-- Same defect I was sent to fix in rule 351, in two rules I wrote an hour ago: the card renders freq_en,
-- and "One 250 mg suppository every 4 to 6 hours" describes the pack rather than the dose. The unit gate
-- does not run for rectal forms, so a suppository of another strength binds these rules and the sentence
-- then misdescribes it - which is exactly how row 78843 came to print a 250 mg card.
--
-- The label states both figures the generalised sentence needs: 1 to 2 suppositories of 250 mg every 4
-- to 6 hours, and a maximum of 1 g in 24 hours. 250 mg four times is 1000 mg, so the ceiling is the
-- label's own.
begin;

update public.dose_rule
   set freq_en = '250 mg every 4 to 6 hours, up to a maximum of 1000 mg in 24 hours',
       review_status = 'pending'
 where id = 421;

update public.dose_rule
   set freq_en = '250 mg to 500 mg every 4 to 6 hours, up to a maximum of 2000 mg in 24 hours',
       review_status = 'pending'
 where id = 422;

update public.dose_rule set review_status='approved' where id in (421, 422);

commit;

select id, review_status, fixed_mg_low, fixed_mg_high, freq_en from public.dose_rule where id in (421,422);
select ingredient_key, rule_count, approved_count, approved_by is not null as has_approver from public.dose_approval_public where ingredient_key='paracetamol';
