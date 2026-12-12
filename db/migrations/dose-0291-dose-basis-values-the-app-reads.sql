-- dose-0291: seven rules moved off a dose_basis value the app does not recognise.
--
-- The app reads dose_basis in one place (ClinicalReference.kt): isPerDay = dose_basis == "per_day", and
-- everything else is treated as a per-dose figure. So 'day' and 'dose' were not a second kind of value;
-- they were the per-dose branch, reached by falling through a check that never named them. Seven approved
-- rules sat there:
--
--   386 famotidine  40 mg once a day at bedtime      'day'  -> 'per_day'
--       The leaflet states a daily amount: "the advised dose is 40 mg of famotidine per day at bedtime."
--   390 risperidone 2 mg to start, 4 to 6 mg daily   'day'  -> 'per_day'
--       "Patients should start with 2 mg/day ... Most patients will benefit from daily doses between 4 and 6 mg."
--   391 acyclovir   200 mg five times a day          'dose' -> 'per_dose'
--   392 acyclovir   400 mg twice a day               'dose' -> 'per_dose'
--   393 acyclovir   800 mg five times a day          'dose' -> 'per_dose'
--   394 acyclovir   200 mg five times a day, liquid  'dose' -> 'per_dose'
--       Each of the four states an amount per administration ("200 mg Aciclovir should be taken five times
--       daily ..."), which is what per_dose means and what the app was already doing with them.
--   396 ketoprofen  150 mg long-acting once a day    'dose' -> 'per_dose'
--       "One 150 mg long-acting tablet once a day" is one tablet per administration.
--
-- What this does to the numbers on screen, stated plainly, because two of the seven move and the reason
-- they move is an app defect this migration cannot fix:
--   * 391, 392, 393, 394 and 396 do not move at all. The app already treated them as per-dose, which is
--     what they are; the value now says so instead of falling through.
--   * 386 and 390 move, and the daily total becomes right while the per-dose line becomes wrong. The app
--     starts dosesPerDay at 2 (DoseScreen.kt, mutableStateOf(2)) and only changes it when a "Doses per day"
--     chooser is drawn, and the chooser is drawn only when some rule in the pool has a maximum above 1.
--     These two rules are once-daily, so no chooser is drawn, so the app divides by 2: with 'per_day' the
--     card reads per dose 20 mg and daily 40 mg for famotidine, where the leaflet says 40 mg once a day.
--     Before this migration it read per dose 40 mg and daily 80 mg, which invents a daily total the leaflet
--     never states. Neither line is right until the app passes 1 for a once-daily rule; the daily total
--     being right and the split being wrong is the lesser fault, and it is the one the data can fix.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA), and the sweep was ordered by main on
-- 2026-12-08 18:44:21 EET.
begin;

update public.dose_rule set dose_basis = 'per_day' where id in (386, 390);
update public.dose_rule set dose_basis = 'per_dose' where id in (391, 392, 393, 394, 396);

update public.dose_rule
   set note_en = coalesce(note_en, '') || $n$ Dose basis corrected 2026-12-08 (dose-0291): the app reads only 'per_day' and treats every other value as per-dose, so the previous value fell through that check instead of stating what the document says. The number in the rule is unchanged.$n$,
       note_ar = coalesce(note_ar, '') || $a$ صُحّح أساس الجرعة ٢٠٢٦-١٢-٠٨ (dose-0291): التطبيق يقرأ 'per_day' فقط ويعامل أي قيمة أخرى كجرعة واحدة، فكانت القيمة السابقة تمرّ من هذا الفحص بدل أن تقول ما يقوله المستند. الرقم في القاعدة لم يتغير.$a$
 where id in (386, 390, 391, 392, 393, 394, 396);

update public.dose_rule
   set review_status = 'approved',
       reviewed_by = 'Moataz Younes',
       reviewed_at = '2026-12-08T18:45:00+02:00'
 where id in (386, 390, 391, 392, 393, 394, 396);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
select v.ingredient_key, 'Moataz Younes', '2026-12-08T08:35:48+02:00', v.rules_version,
       $note$Re-approved after the dose_basis correction of 2026-12-08 (dose-0291). Basis: the user's instruction of 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA.$note$
  from (select ingredient_key, max(rules_version) as rules_version from public.dose_rule
         where ingredient_key in ('famotidine','risperidone','acyclovir','ketoprofen') group by ingredient_key) v
on conflict (ingredient_key) do update
   set approved_by = excluded.approved_by, approved_at = excluded.approved_at,
       rules_version = excluded.rules_version, note = excluded.note;

set constraints all immediate;

commit;

select public.dose_check_approval_record();

select id, ingredient_key, dose_basis, per, doses_per_day_max, fixed_mg_low, fixed_mg_high, max_daily_mg, review_status
  from public.dose_rule where id in (386,390,391,392,393,394,396) order by id;

select dose_basis, count(*) from public.dose_rule group by 1 order by 2 desc;

select review_status, count(*) from public.dose_rule group by 1 order by 1;

select ingredient_key, rule_count, approved_count,
       (approved_count > 0 and approved_count >= rule_count and approved_by is not null) as app_would_approve
  from public.dose_approval_public
 where ingredient_key in ('famotidine','risperidone','acyclovir','ketoprofen') order by ingredient_key;
