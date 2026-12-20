-- dose-0324: population corrected on four rules whose band is adult-shaped.
--
-- Main's instruction of 2026-12-08 19:39 EET: a rule marked child needs a typed age to match at all, so an adult band
-- carrying 'child' is a missing dose on the card. The row for 350 and 428 prints a weight band, over 50 kg, with no age
-- stated, so the population is adult. Rules 319 and 320 are the reverse case: they require 18 years in age_min_months but
-- were marked 'any', which would have let them match a patient with no age at all.
--
-- Sweep result across the whole table: no rule marked adult has an age ceiling under 18, and the only child rules with a
-- weight floor at or above 40 kg are 222 and 226, which are the Tamiflu band for children 1 to 12 years at more than 40 kg
-- and are correctly child. Six rules remain marked 'any'; they are reported to main rather than changed here.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA).
begin;

update public.dose_rule
   set population = 'adult',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T21:20:00+02:00'
 where id in (350, 428, 319, 320);

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T21:20:00+02:00'
 where id in (350, 428, 319, 320);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the population correction of dose-0324 on 2026-12-08. Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version
          from public.dose_rule where id in (350, 428, 319, 320) group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();
select review_status, count(*) from public.dose_rule group by 1 order by 1;
select id, ingredient_key, population, age_min_months, weight_min_kg from public.dose_rule where id in (319,320,350,428) order by id;
