-- dose-0236: `per` reads 'dose' on the four rows where it disagreed with the numbers, on main's order of 16:23.
--
-- 298 metformin t2dm_adult, 310 cefotaxime moderate_severe_infection, 311 cefotaxime severe_infection and
-- 312 cefotaxime life_threatening_infection state per-dose numbers (500 to 1000 mg with a maximum of three
-- doses a day; 1 g every 12 hours; 2 g every 6 to 8 hours; 2 g every 4 hours) while `per` said 'day'.
-- dose_basis already said per_dose, which is why they printed correctly. This flips the column that was
-- wrong instead of the column that was right.
--
-- Nothing the app prints changes: it divides by doses-per-day only when dose_basis says per_day, and
-- dose_basis is untouched here. No number, source, key or status changes, so approvals are preserved the
-- same way dose-0235 preserved them.
begin;

alter table public.dose_rule disable trigger dose_rule_edit_reset;

update public.dose_rule
   set per = 'dose'
 where id in (298, 310, 311, 312)
   and per = 'day'
   and dose_basis = 'per_dose';

set constraints all immediate;

alter table public.dose_rule enable trigger dose_rule_edit_reset;

commit;

select id, ingredient_key, indication_key, per, dose_basis, fixed_mg_low as low, fixed_mg_high as high,
       interval_hours as ivl, max_doses_per_day as maxd, review_status
  from public.dose_rule where id in (298, 310, 311, 312) order by id;

select count(*) as disagreements_left from public.dose_rule
 where review_status = 'approved'
   and ((per = 'day' and coalesce(dose_basis, 'per_dose') = 'per_dose')
     or (per = 'dose' and coalesce(dose_basis, '') = 'per_day')
     or dose_basis is null);

select public.dose_check_approval_record();
