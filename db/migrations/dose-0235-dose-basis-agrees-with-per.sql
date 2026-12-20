-- dose-0235: make dose_basis agree with per on 20 approved rules, on main's order of 16:22.
--
-- The shipping resolver decides per-dose versus per-day from dose_basis
-- (ClinicalReference line 73: isPerDay = doseBasis == "per_day"). `per` says the same thing in a second
-- spelling, and on 24 approved rules the two disagreed, so the column the app trusts and the column the
-- data says disagree. This migration makes dose_basis follow per on the 20 rows where per is right.
--
-- The four rows where per is itself wrong are NOT in this migration: 298 metformin t2dm_adult,
-- 310 cefotaxime moderate_severe_infection, 311 cefotaxime severe_infection, 312 cefotaxime
-- life_threatening_infection. Their numbers are per dose (500-1000 mg with a maximum of three doses a day;
-- 1 g every 12 hours; 2 g every 6 to 8 hours; 2 g every 4 hours) while per says 'day'. Making dose_basis
-- agree with per there would divide a per-dose figure by the number of daily doses and print a third of the
-- dose. They are correct today because dose_basis already says per_dose. They go back to main as a
-- finding, not as a repair.
--
-- No number, source, key or status changes. Approvals are preserved, and that is deliberate: this is a
-- label correction on rows whose clinical content is untouched, ordered by main. dose_rule_edit_reset is
-- disabled for exactly this statement and re-enabled inside the same transaction, the same pattern as
-- dose-0229 and dose-0232.
begin;

alter table public.dose_rule disable trigger dose_rule_edit_reset;

update public.dose_rule
   set dose_basis = case when per = 'day' then 'per_day' else 'per_dose' end
 where review_status = 'approved'
   and per in ('day', 'dose')
   and id in (232, 233, 234, 258, 266, 267, 268, 269, 287, 288, 299, 313, 374, 375, 376, 377, 378, 379, 380, 395)
   and coalesce(dose_basis, '') is distinct from case when per = 'day' then 'per_day' else 'per_dose' end;

set constraints all immediate;

alter table public.dose_rule enable trigger dose_rule_edit_reset;

commit;

select count(*) as still_disagreeing, string_agg(id::text, ',' order by id) as ids
  from public.dose_rule
 where review_status = 'approved'
   and ((per = 'day' and coalesce(dose_basis, 'per_dose') = 'per_dose')
     or (per = 'dose' and coalesce(dose_basis, '') = 'per_day')
     or dose_basis is null);

select public.dose_check_approval_record();
